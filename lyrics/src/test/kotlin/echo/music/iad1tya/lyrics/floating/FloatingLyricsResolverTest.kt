package echo.music.iad1tya.lyrics.floating

import echo.music.iad1tya.lyrics.LyricsEntry
import echo.music.iad1tya.lyrics.WordTimestamp
import echo.music.iad1tya.lyrics.shadowing.SentenceExplanation
import echo.music.iad1tya.lyrics.shadowing.ShadowingConfig
import echo.music.iad1tya.lyrics.shadowing.ShadowingLine
import echo.music.iad1tya.lyrics.shadowing.ShadowingPhase
import echo.music.iad1tya.lyrics.shadowing.ShadowingSentence
import echo.music.iad1tya.lyrics.shadowing.ShadowingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingLyricsResolverTest {

  private fun syncedEntries(): List<LyricsEntry> =
    listOf(
      LyricsEntry(1_000L, "Hello darkness", listOf(WordTimestamp("Hello", 1.0, 1.5), WordTimestamp("darkness", 1.5, 2.5))),
      LyricsEntry(5_000L, "my old friend"),
      LyricsEntry(9_000L, "♪"),
      LyricsEntry(13_000L, "I've come to talk"),
    )

  @Test
  fun resolveNormalLyrics_respectsLyricsOffsetConvention() {
    val entries = syncedEntries()
    // At audio pos 4_500ms with +600ms offset -> adjusted = 5_100ms -> matches "my old friend" (5_000ms)
    val content =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = entries,
        positionMs = 4_500L,
        lyricsOffsetMs = 600L,
        secondaryMode = FloatingLyricsSecondaryMode.NEXT_LINE,
        showTitleFallback = true,
        trackTitle = "Sound of Silence",
        trackArtist = "Simon & Garfunkel",
      )
    assertEquals("my old friend", content.primaryText)
    // Skips instrumental "♪" when picking next line
    assertEquals("I've come to talk", content.secondaryText)
    assertTrue(content.hasLyrics)
    assertFalse(content.isInstrumental)
  }

  @Test
  fun resolveNormalLyrics_autoSecondaryPrefersTranslationThenRomanizationThenNext() {
    val entries = syncedEntries()
    entries[0].translatedTextFlow.value = "Hola oscuridad"
    entries[0].romanizedTextFlow.value = "he-llo dark-ness"

    val translated =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = entries,
        positionMs = 1_500L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.AUTO,
        showTitleFallback = true,
        trackTitle = "Title",
        trackArtist = "Artist",
      )
    assertEquals("Hola oscuridad", translated.secondaryText)

    val romanized =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = entries,
        positionMs = 1_500L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.ROMANIZATION,
        showTitleFallback = true,
        trackTitle = "Title",
        trackArtist = "Artist",
      )
    assertEquals("he-llo dark-ness", romanized.secondaryText)

    val none =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = entries,
        positionMs = 1_500L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.NONE,
        showTitleFallback = true,
        trackTitle = "Title",
        trackArtist = "Artist",
      )
    assertNull(none.secondaryText)
  }

  @Test
  fun resolveNormalLyrics_handlesMissingLyricsAndInstrumental() {
    val empty =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = emptyList(),
        positionMs = 0L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.AUTO,
        showTitleFallback = true,
        trackTitle = "Midnight",
        trackArtist = "Echo Artist",
      )
    assertEquals("Midnight", empty.primaryText)
    assertEquals("Echo Artist", empty.secondaryText)
    assertFalse(empty.hasLyrics)

    val inst =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = syncedEntries(),
        positionMs = 9_500L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.AUTO,
        showTitleFallback = true,
        trackTitle = "Midnight",
        trackArtist = "Echo Artist",
      )
    assertTrue(inst.isInstrumental)
    assertTrue(inst.hasLyrics)
  }

  @Test
  fun resolveShadowing_showsPhaseBadgeMeaningAndProgress() {
    val sentence =
      ShadowingSentence(
        id = 0,
        lines = listOf(ShadowingLine("Gonna hit the road", 1_000L, 4_000L)),
        sungText = "Gonna hit the road",
        spokenText = "Going to hit the road",
        replacements = emptyList(),
        startMs = 1_000L,
        endMs = 4_000L,
        explanation =
          SentenceExplanation(
            meaning = "About to leave on a trip.",
            listeningTip = "'Gonna' links fast into 'hit'.",
          ),
      )
    val state =
      ShadowingState(
        sentences = listOf(sentence),
        currentIndex = 0,
        phase = ShadowingPhase.REPLAY_SLOW,
        isRunning = true,
        clipProgress = 0.45f,
      )
    val content =
      FloatingLyricsResolver.resolveShadowing(
        state = state,
        shadowingConfig = ShadowingConfig(slowReplaySpeed = 0.85f),
        floatingConfig = FloatingLyricsConfig(showShadowingMeaning = true, showShadowingPhase = true),
        trackTitle = "Track",
      )
    assertEquals("Gonna hit the road", content.primaryText)
    assertEquals("SLOW 0.85x", content.badgeText)
    assertEquals("'Gonna' links fast into 'hit'.", content.secondaryText)
    assertEquals(0.45f, content.progressFraction!!, 0.001f)
    assertTrue(content.isShadowing)
  }

  @Test
  fun shouldBeVisible_enforcesModesPauseDelayAndFilters() {
    val base = FloatingLyricsConfig(enabled = true, autoHideWhenPaused = true, pausedHideDelaySec = 5)

    // Auto when minimized hides in foreground, shows in background
    assertFalse(
      FloatingLyricsResolver.shouldBeVisible(base, true, isAppInForeground = true, isPlaying = true, false, 0L, false, true, false),
    )
    assertTrue(
      FloatingLyricsResolver.shouldBeVisible(base, true, isAppInForeground = false, isPlaying = true, false, 0L, false, true, false),
    )

    // Always mode shows in foreground
    val always = base.copy(visibilityMode = FloatingLyricsVisibilityMode.ALWAYS_WHEN_PLAYING)
    assertTrue(
      FloatingLyricsResolver.shouldBeVisible(always, true, isAppInForeground = true, isPlaying = true, false, 0L, false, true, false),
    )

    // Pause delay hides only once delay elapses
    assertTrue(
      FloatingLyricsResolver.shouldBeVisible(base, true, false, isPlaying = false, false, pausedElapsedMs = 3_000L, false, true, false),
    )
    assertFalse(
      FloatingLyricsResolver.shouldBeVisible(base, true, false, isPlaying = false, false, pausedElapsedMs = 5_000L, false, true, false),
    )

    // Manual only obeys manualVisible flag
    val manual = base.copy(visibilityMode = FloatingLyricsVisibilityMode.MANUAL_ONLY, manualVisible = false)
    assertFalse(
      FloatingLyricsResolver.shouldBeVisible(manual, true, false, true, false, 0L, false, true, false),
    )
    assertTrue(
      FloatingLyricsResolver.shouldBeVisible(manual.copy(manualVisible = true), true, true, true, false, 0L, false, true, false),
    )

    // Permission required
    assertFalse(
      FloatingLyricsResolver.shouldBeVisible(base, false, false, true, false, 0L, false, true, false),
    )
  }

  @Test
  fun computeWordKaraoke_tracksCompletedAndActiveWords() {
    val words = listOf(WordTimestamp("Hello", 1.0, 2.0), WordTimestamp("world", 2.0, 3.0))
    val mid = FloatingLyricsResolver.computeWordKaraoke("Hello world", words, 2.5)
    assertNotNull(mid)
    assertEquals(5, mid!!.highlightedCharCount)
    assertEquals(6, mid.activeWordStart)
    assertEquals(11, mid.activeWordEnd)
    assertEquals(0.5f, mid.activeWordFraction, 0.01f)
  }

  @Test
  fun snapXToEdge_snapsLeftCenterOrRight() {
    assertEquals(16, FloatingLyricsResolver.snapXToEdge(40, 300, 1080, 16))
    assertEquals(390, FloatingLyricsResolver.snapXToEdge(370, 300, 1080, 16))
    assertEquals(764, FloatingLyricsResolver.snapXToEdge(740, 300, 1080, 16))
  }

  @Test
  fun resolveNormalLyrics_supportsConfigurableLineCount() {
    val entries =
      listOf(
        LyricsEntry(1_000L, "Line one"),
        LyricsEntry(4_000L, "Line two"),
        LyricsEntry(7_000L, "Line three"),
        LyricsEntry(10_000L, "Line four"),
      )
    val one =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = entries,
        positionMs = 4_500L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.NEXT_LINE,
        showTitleFallback = true,
        trackTitle = "T",
        trackArtist = "A",
        lineCount = 1,
      )
    assertEquals("Line two", one.primaryText)
    assertNull(one.secondaryText)
    assertTrue(one.extraLinesBefore.isEmpty())
    assertTrue(one.extraLinesAfter.isEmpty())

    val four =
      FloatingLyricsResolver.resolveNormalLyrics(
        entries = entries,
        positionMs = 4_500L,
        lyricsOffsetMs = 0L,
        secondaryMode = FloatingLyricsSecondaryMode.NEXT_LINE,
        showTitleFallback = true,
        trackTitle = "T",
        trackArtist = "A",
        lineCount = 4,
      )
    assertEquals(listOf("Line one"), four.extraLinesBefore)
    assertEquals("Line two", four.primaryText)
    assertEquals("Line three", four.secondaryText)
    assertEquals(listOf("Line four"), four.extraLinesAfter)
  }

  @Test
  fun findSeekTargetTimeMs_jumpsBetweenSyncedSentencesWithOffset() {
    val entries = syncedEntries()
    // At audio 4_500ms + 600ms offset = 5_100ms ("my old friend" at 5_000ms)
    val prev = FloatingLyricsResolver.findSeekTargetTimeMs(entries, 4_500L, 600L, -1)
    assertEquals(400L, prev) // 1_000ms - 600ms
    val next = FloatingLyricsResolver.findSeekTargetTimeMs(entries, 4_500L, 600L, 1)
    assertEquals(12_400L, next) // skips instrumental "♪" at 9_000ms -> 13_000ms - 600ms
  }

  @Test
  fun shouldBeVisible_staysVisibleDuringSongChangeBufferingAndForceShow() {
    val cfg = FloatingLyricsConfig(enabled = true, autoHideWhenPaused = true, pausedHideDelaySec = 0, hideWhenNoLyrics = true)
    assertTrue(
      FloatingLyricsResolver.shouldBeVisible(
        config = cfg,
        hasOverlayPermission = true,
        isAppInForeground = false,
        isPlaying = false,
        isShadowingActive = false,
        pausedElapsedMs = 99_000L,
        isLandscape = false,
        hasLyrics = false,
        isInstrumental = false,
        isBufferingToPlay = true,
      ),
    )
    assertTrue(
      FloatingLyricsResolver.shouldBeVisible(
        config = cfg.copy(hideWhenNoLyrics = false),
        hasOverlayPermission = true,
        isAppInForeground = false,
        isPlaying = false,
        isShadowingActive = false,
        pausedElapsedMs = 99_000L,
        isLandscape = false,
        hasLyrics = true,
        isInstrumental = false,
        forceShowWhilePaused = true,
      ),
    )
  }
}
