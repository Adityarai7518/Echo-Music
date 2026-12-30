package echo.music.iad1tya.lyrics.floating

import echo.music.iad1tya.lyrics.LyricsEntry
import echo.music.iad1tya.lyrics.LyricsUtils
import echo.music.iad1tya.lyrics.WordTimestamp
import echo.music.iad1tya.lyrics.shadowing.ShadowingConfig
import echo.music.iad1tya.lyrics.shadowing.ShadowingPhase
import echo.music.iad1tya.lyrics.shadowing.ShadowingState
import kotlin.math.abs

/**
 * Pure Kotlin resolver governing Floating Lyrics content, visibility, karaoke highlight math,
 * and edge-snapping so all overlay logic stays deterministic and unit-testable.
 */
object FloatingLyricsResolver {

  private val INSTRUMENTAL_MARKERS =
    setOf("♪", "♫", "🎵", "🎶", "instrumental", "[instrumental]", "(instrumental)", "...", "—")

  fun isInstrumentalLine(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return true
    val lower = trimmed.lowercase()
    return lower in INSTRUMENTAL_MARKERS ||
      trimmed.all { it == '♪' || it == '♫' || it == '•' || it == '.' || it.isWhitespace() }
  }

  /**
   * Matches Echo Music's `lyricsOffset` convention: audio position `pos` aligns with lyric time
   * `pos + lyricsOffsetMs` (equivalently audio position == `entry.time - lyricsOffsetMs`).
   */
  fun resolveNormalLyrics(
    entries: List<LyricsEntry>,
    positionMs: Long,
    lyricsOffsetMs: Long,
    secondaryMode: FloatingLyricsSecondaryMode,
    showTitleFallback: Boolean,
    trackTitle: String,
    trackArtist: String,
    translationByIndex: List<String?> = emptyList(),
    romanizationByIndex: List<String?> = emptyList(),
  ): FloatingLyricsContent {
    val cleanTitle = trackTitle.trim()
    val cleanArtist = trackArtist.trim()
    val fallbackPrimary = if (showTitleFallback) cleanTitle.ifEmpty { "Echo Music" } else ""
    val fallbackSecondary = if (showTitleFallback && cleanArtist.isNotEmpty()) cleanArtist else null

    if (entries.isEmpty()) {
      return FloatingLyricsContent(
        primaryText = fallbackPrimary,
        secondaryText = fallbackSecondary,
        isInstrumental = false,
        hasLyrics = false,
      )
    }

    val isSynced = entries.any { it.time > 0L }
    if (!isSynced) {
      val firstLine = entries.firstOrNull { it.text.isNotBlank() }?.text?.trim().orEmpty()
      val secondLine =
        entries
          .mapNotNull { it.text.trim().takeIf(String::isNotEmpty) }
          .drop(1)
          .firstOrNull()
      val primary = firstLine.ifEmpty { fallbackPrimary }
      val secondary =
        when (secondaryMode) {
          FloatingLyricsSecondaryMode.NONE -> null
          FloatingLyricsSecondaryMode.TRANSLATION ->
            translationByIndex.firstOrNull { !it.isNullOrBlank() }?.trim()
          FloatingLyricsSecondaryMode.ROMANIZATION ->
            romanizationByIndex.firstOrNull { !it.isNullOrBlank() }?.trim()
          FloatingLyricsSecondaryMode.NEXT_LINE -> secondLine
          FloatingLyricsSecondaryMode.AUTO ->
            translationByIndex.firstOrNull { !it.isNullOrBlank() }?.trim()
              ?: romanizationByIndex.firstOrNull { !it.isNullOrBlank() }?.trim()
              ?: secondLine
        }
      return FloatingLyricsContent(
        primaryText = primary,
        secondaryText = secondary,
        badgeText = "LYRICS",
        hasLyrics = firstLine.isNotEmpty(),
      )
    }

    val adjustedPosition = (positionMs + lyricsOffsetMs).coerceAtLeast(0L)
    val index = LyricsUtils.findCurrentLineIndex(entries, adjustedPosition)
    if (index < 0) {
      val upcoming = entries.firstOrNull { it.text.isNotBlank() }?.text?.trim()
      return FloatingLyricsContent(
        primaryText = fallbackPrimary.ifEmpty { upcoming.orEmpty() },
        secondaryText =
          when {
            !showTitleFallback -> null
            upcoming != null && secondaryMode != FloatingLyricsSecondaryMode.NONE -> upcoming
            else -> fallbackSecondary
          },
        isInstrumental = true,
        hasLyrics = true,
      )
    }

    val current = entries[index]
    val currentText = current.text.trim()
    val instrumental = isInstrumentalLine(currentText)
    val nextEntry =
      ((index + 1) until entries.size)
        .asSequence()
        .map { entries[it] }
        .firstOrNull { !isInstrumentalLine(it.text) }

    val translation =
      current.translatedTextFlow.value?.trim()?.takeIf(String::isNotEmpty)
        ?: translationByIndex.getOrNull(index)?.trim()?.takeIf(String::isNotEmpty)
    val romanization =
      current.romanizedTextFlow.value?.trim()?.takeIf(String::isNotEmpty)
        ?: romanizationByIndex.getOrNull(index)?.trim()?.takeIf(String::isNotEmpty)
    val nextText = nextEntry?.text?.trim()?.takeIf(String::isNotEmpty)

    val secondary =
      when (secondaryMode) {
        FloatingLyricsSecondaryMode.NONE -> null
        FloatingLyricsSecondaryMode.TRANSLATION -> translation
        FloatingLyricsSecondaryMode.ROMANIZATION -> romanization
        FloatingLyricsSecondaryMode.NEXT_LINE -> nextText
        FloatingLyricsSecondaryMode.AUTO -> translation ?: romanization ?: nextText
      }

    val primary =
      when {
        instrumental && currentText.isNotEmpty() -> currentText
        instrumental && showTitleFallback -> cleanTitle.ifEmpty { "♪" }
        currentText.isNotEmpty() -> currentText
        else -> fallbackPrimary
      }

    return FloatingLyricsContent(
      primaryText = primary,
      secondaryText = secondary?.takeUnless { it.equals(primary, ignoreCase = true) },
      words = current.words,
      karaokePositionSec = adjustedPosition / 1000.0,
      isInstrumental = instrumental,
      hasLyrics = true,
    )
  }

  fun resolveShadowing(
    state: ShadowingState,
    shadowingConfig: ShadowingConfig,
    floatingConfig: FloatingLyricsConfig,
    trackTitle: String,
  ): FloatingLyricsContent {
    val sentence = state.currentSentence
    if (sentence == null) {
      return FloatingLyricsContent(
        primaryText = if (floatingConfig.showTitleFallback) trackTitle.ifEmpty { "Shadowing" } else "",
        secondaryText = "Preparing shadowing sentence…",
        badgeText = if (floatingConfig.showShadowingPhase) "SHADOWING" else null,
        isShadowing = true,
        hasLyrics = false,
      )
    }

    val badge =
      if (!floatingConfig.showShadowingPhase) {
        null
      } else {
        when (state.phase) {
          ShadowingPhase.LISTEN -> "LISTEN ${formatSpeedBadge(shadowingConfig.listenSpeed)}"
          ShadowingPhase.UNDERSTAND ->
            if (state.isWaitingForExplanation) "LOADING MEANING…" else "MEANING"
          ShadowingPhase.SPEAK -> {
            val secs = ((state.speakPauseRemainingMs + 999L) / 1000L).coerceAtLeast(1L)
            "SPEAK · ${secs}s"
          }
          ShadowingPhase.REPLAY_SLOW -> "SLOW ${formatSpeedBadge(shadowingConfig.slowReplaySpeed)}"
          ShadowingPhase.REPLAY_NORMAL -> "REPLAY ${formatSpeedBadge(shadowingConfig.normalReplaySpeed)}"
          ShadowingPhase.COMPLETED -> "DONE"
          ShadowingPhase.IDLE -> "SHADOWING"
        }
      }

    val explanation = sentence.explanation
    val nextSentenceText =
      state.sentences.getOrNull(state.currentIndex + 1)?.sungText?.trim()?.takeIf(String::isNotEmpty)

    val secondary =
      when {
        floatingConfig.secondaryMode == FloatingLyricsSecondaryMode.NONE -> null
        state.isWaitingForExplanation && floatingConfig.showShadowingMeaning ->
          "Fetching plain-English meaning…"
        floatingConfig.showShadowingMeaning && !explanation?.meaning.isNullOrBlank() -> {
          val meaning = explanation.meaning.trim()
          if (state.phase == ShadowingPhase.REPLAY_SLOW && !explanation.listeningTip.isNullOrBlank()) {
            explanation.listeningTip.orEmpty().trim()
          } else {
            meaning
          }
        }
        floatingConfig.showShadowingMeaning && !explanation?.listeningTip.isNullOrBlank() ->
          explanation.listeningTip.orEmpty().trim()
        state.phase == ShadowingPhase.SPEAK ->
          "Repeat aloud: ${sentence.spokenText}"
        sentence.isPlayOnly -> "Play-only line"
        floatingConfig.secondaryMode == FloatingLyricsSecondaryMode.NEXT_LINE ||
          floatingConfig.secondaryMode == FloatingLyricsSecondaryMode.AUTO -> nextSentenceText
        else -> null
      }

    val progress =
      when (state.phase) {
        ShadowingPhase.LISTEN,
        ShadowingPhase.REPLAY_SLOW,
        ShadowingPhase.REPLAY_NORMAL -> state.clipProgress.coerceIn(0f, 1f)
        ShadowingPhase.SPEAK -> {
          val total = shadowingConfig.speakPauseMs.coerceAtLeast(1L)
          (1f - (state.speakPauseRemainingMs.toFloat() / total.toFloat())).coerceIn(0f, 1f)
        }
        else -> null
      }

    return FloatingLyricsContent(
      primaryText = sentence.sungText.trim(),
      secondaryText = secondary,
      badgeText = badge,
      progressFraction = progress,
      isShadowing = true,
      hasLyrics = true,
    )
  }

  /**
   * Single deterministic visibility policy matching all user-selectable modes and auto-hide rules.
   */
  fun shouldBeVisible(
    config: FloatingLyricsConfig,
    hasOverlayPermission: Boolean,
    isAppInForeground: Boolean,
    isPlaying: Boolean,
    isShadowingActive: Boolean,
    pausedElapsedMs: Long,
    isLandscape: Boolean,
    hasLyrics: Boolean,
    isInstrumental: Boolean,
  ): Boolean {
    if (!config.enabled || !hasOverlayPermission) return false
    if (config.hideInLandscape && isLandscape) return false

    val modeAllows =
      when (config.visibilityMode) {
        FloatingLyricsVisibilityMode.AUTO_WHEN_MINIMIZED -> !isAppInForeground
        FloatingLyricsVisibilityMode.ALWAYS_WHEN_PLAYING -> true
        FloatingLyricsVisibilityMode.MANUAL_ONLY -> config.manualVisible
      }
    if (!modeAllows) return false

    if (config.visibilityMode != FloatingLyricsVisibilityMode.MANUAL_ONLY && !config.manualVisible) {
      return false
    }

    val effectivelyActive = isPlaying || isShadowingActive
    if (!effectivelyActive && config.autoHideWhenPaused) {
      val delayMs = config.pausedHideDelaySec.coerceIn(0, 60) * 1000L
      if (pausedElapsedMs >= delayMs) return false
    }

    if (config.hideWhenNoLyrics && !hasLyrics) return false
    if (config.hideDuringInstrumental && hasLyrics && isInstrumental && !isShadowingActive) {
      return false
    }

    return true
  }

  /**
   * Computes character ranges inside [fullText] corresponding to [words] at [positionSec] for
   * lightweight word-by-word karaoke highlighting.
   */
  fun computeWordKaraoke(
    fullText: String,
    words: List<WordTimestamp>?,
    positionSec: Double,
  ): WordKaraokeSpan? {
    if (fullText.isEmpty() || words.isNullOrEmpty()) return null
    var cursor = 0
    var highlighted = 0
    for (word in words) {
      val token = word.text.trim()
      if (token.isEmpty()) continue
      val idx = fullText.indexOf(token, startIndex = cursor, ignoreCase = true)
      if (idx < 0) continue
      val wordEnd = idx + token.length
      cursor = wordEnd
      when {
        positionSec >= word.endTime -> {
          highlighted = wordEnd
        }
        positionSec >= word.startTime -> {
          val duration = (word.endTime - word.startTime).coerceAtLeast(0.05)
          val fraction = ((positionSec - word.startTime) / duration).toFloat().coerceIn(0f, 1f)
          return WordKaraokeSpan(
            highlightedCharCount = highlighted,
            activeWordStart = idx,
            activeWordEnd = wordEnd,
            activeWordFraction = fraction,
          )
        }
        else -> {
          return WordKaraokeSpan(
            highlightedCharCount = highlighted,
            activeWordStart = idx,
            activeWordEnd = wordEnd,
            activeWordFraction = 0f,
          )
        }
      }
    }
    return WordKaraokeSpan(
      highlightedCharCount = fullText.length,
      activeWordStart = fullText.length,
      activeWordEnd = fullText.length,
      activeWordFraction = 1f,
    )
  }

  fun snapXToEdge(
    currentX: Int,
    overlayWidthPx: Int,
    screenWidthPx: Int,
    marginPx: Int,
  ): Int {
    val maxLeft = (screenWidthPx - overlayWidthPx - marginPx).coerceAtLeast(marginPx)
    val center = currentX + overlayWidthPx / 2
    val distLeft = abs(center - marginPx)
    val distCenter = abs(center - screenWidthPx / 2)
    val distRight = abs(center - (screenWidthPx - marginPx))
    return when {
      distCenter < distLeft && distCenter < distRight ->
        ((screenWidthPx - overlayWidthPx) / 2).coerceIn(marginPx, maxLeft)
      center < screenWidthPx / 2 -> marginPx
      else -> maxLeft
    }
  }

  private fun formatSpeedBadge(speed: Float): String {
    val rounded = kotlin.math.round(speed * 100f) / 100f
    return if (rounded == rounded.toInt().toFloat()) "${rounded.toInt()}x" else "${rounded}x"
  }
}
