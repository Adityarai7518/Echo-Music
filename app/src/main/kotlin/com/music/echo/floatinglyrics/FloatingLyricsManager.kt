package echo.music.iad1tya.floatinglyrics

import android.animation.ValueAnimator
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import echo.music.iad1tya.MainActivity
import echo.music.iad1tya.constants.DataSaverEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsAnchorPresetKey
import echo.music.iad1tya.constants.FloatingLyricsAutoFetchKey
import echo.music.iad1tya.constants.FloatingLyricsEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsLockedKey
import echo.music.iad1tya.constants.FloatingLyricsManualVisibleKey
import echo.music.iad1tya.constants.FloatingLyricsPosXKey
import echo.music.iad1tya.constants.FloatingLyricsPosYKey
import echo.music.iad1tya.constants.LyricsRomanizeBelarusianKey
import echo.music.iad1tya.constants.LyricsRomanizeBulgarianKey
import echo.music.iad1tya.constants.LyricsRomanizeChineseKey
import echo.music.iad1tya.constants.LyricsRomanizeCyrillicByLineKey
import echo.music.iad1tya.constants.LyricsRomanizeHindiKey
import echo.music.iad1tya.constants.LyricsRomanizeJapaneseKey
import echo.music.iad1tya.constants.LyricsRomanizeKoreanKey
import echo.music.iad1tya.constants.LyricsRomanizeKyrgyzKey
import echo.music.iad1tya.constants.LyricsRomanizeMacedonianKey
import echo.music.iad1tya.constants.LyricsRomanizePunjabiKey
import echo.music.iad1tya.constants.LyricsRomanizeRussianKey
import echo.music.iad1tya.constants.LyricsRomanizeSerbianKey
import echo.music.iad1tya.constants.LyricsRomanizeUkrainianKey
import echo.music.iad1tya.db.MusicDatabase
import echo.music.iad1tya.db.entities.LyricsEntity
import echo.music.iad1tya.lyrics.LyricsEntry
import echo.music.iad1tya.lyrics.LyricsHelper
import echo.music.iad1tya.lyrics.LyricsUtils
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAnchorPreset
import echo.music.iad1tya.lyrics.floating.FloatingLyricsColorMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsConfig
import echo.music.iad1tya.lyrics.floating.FloatingLyricsContent
import echo.music.iad1tya.lyrics.floating.FloatingLyricsDragPhysics
import echo.music.iad1tya.lyrics.floating.FloatingLyricsRenderState
import echo.music.iad1tya.lyrics.floating.FloatingLyricsResolver
import echo.music.iad1tya.lyrics.floating.FloatingLyricsSecondaryMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsStyle
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.shadowing.ShadowingSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Single process-level owner for the always-on-top Floating Lyrics overlay.
 * Attached to [echo.music.iad1tya.playback.MusicService] so lyrics continue updating reliably
 * when Echo Music is minimized over other apps.
 */
object FloatingLyricsManager {

  private const val TAG = "FloatingLyricsManager"

  private val mainHandler = Handler(Looper.getMainLooper())
  private var scope: CoroutineScope? = null

  private var appContext: Context? = null
  private var windowManager: WindowManager? = null
  private var playerRef: Player? = null
  private var databaseRef: MusicDatabase? = null
  private var lyricsHelperRef: LyricsHelper? = null
  private var dataStoreRef: DataStore<Preferences>? = null

  private var overlayView: FloatingLyricsOverlayView? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var isViewAttached = false
  private var isAppInForeground = true
  private var isLandscape = false
  private var isPlaying = false
  private var forceShowWhilePaused = false
  private var lastPausedElapsedMs: Long? = null

  private var config = FloatingLyricsConfig()
  private var currentMetadata: MediaMetadata? = null
  private var currentLyricsEntity: LyricsEntity? = null
  private var currentEntries: List<LyricsEntry> = emptyList()
  private var currentLyricsOffsetMs: Long = 0L
  private var currentSongRomanizeEnabled: Boolean = true
  private var currentArtBitmap: Bitmap? = null
  private var paletteBgColor: Int = 0xFF141418.toInt()
  private var paletteAccentColor: Int = 0xFF8AB4F8.toInt()
  private var lastRenderedNotificationKey: String = ""

  private var tickerJob: Job? = null
  private var artworkJob: Job? = null
  private var romanizeJob: Job? = null
  private var snapAnimator: ValueAnimator? = null
  private var currentTickerIntervalMs: Long = 0L

  private val _isOverlayVisible = MutableStateFlow(false)
  val isOverlayVisible: StateFlow<Boolean> = _isOverlayVisible.asStateFlow()

  data class LiveSnapshot(
    val content: FloatingLyricsContent,
    val trackId: String,
    val trackTitle: String,
    val trackArtist: String,
    val isPlaying: Boolean,
    val isShadowing: Boolean,
    val locked: Boolean,
    val visible: Boolean,
    val bgColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val lineCount: Int,
    val bgOpacity: Float,
    val cornerRadiusDp: Float,
    val liquidGlassEnabled: Boolean,
    val glassBlurRadiusDp: Float,
    val glassTintStrength: Float,
    val glassHighlightIntensity: Float,
    val glassChromaticAberration: Boolean,
    val glassDepthEffect: Boolean,
    val glassShimmer: Boolean,
    val dragPhysics: FloatingLyricsDragPhysics,
    val positionMs: Long,
    val updatedAtMs: Long,
  )

  private val _liveSnapshot = MutableStateFlow<LiveSnapshot?>(null)
  val liveSnapshot: StateFlow<LiveSnapshot?> = _liveSnapshot.asStateFlow()

  private val lifecycleObserver =
    object : DefaultLifecycleObserver {
      override fun onStart(owner: LifecycleOwner) {
        isAppInForeground = true
        mainHandler.post { evaluateAndRender() }
      }

      override fun onStop(owner: LifecycleOwner) {
        isAppInForeground = false
        mainHandler.post { evaluateAndRender() }
      }
    }

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(playing: Boolean) {
        if (playing) forceShowWhilePaused = false
        updatePlayingState(playing)
      }

      override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (playWhenReady) {
          lastPausedElapsedMs = null
        }
        mainHandler.post { evaluateAndRender() }
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        // Keep overlay alive across manual skips & auto-next while the next song buffers/fetches
        if (playerRef?.playWhenReady == true) {
          lastPausedElapsedMs = null
        }
        mainHandler.post { evaluateAndRender() }
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        updatePlayingState(playerRef?.isPlaying == true)
      }

      override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
      ) {
        mainHandler.post { evaluateAndRender() }
      }
    }

  private val componentCallbacks =
    object : ComponentCallbacks {
      override fun onConfigurationChanged(newConfig: Configuration) {
        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        mainHandler.post {
          if (isViewAttached) applyWindowParams(updateLayoutOnly = true)
          evaluateAndRender()
        }
      }

      @Deprecated("Deprecated in Java")
      override fun onLowMemory() {}
    }

  fun attach(
    context: Context,
    player: Player,
    database: MusicDatabase,
    lyricsHelper: LyricsHelper,
    dataStore: DataStore<Preferences>,
    currentMediaMetadataFlow: Flow<MediaMetadata?>,
  ) {
    detach()
    val ctx = context.applicationContext
    appContext = ctx
    windowManager = ctx.getSystemService(WindowManager::class.java)
    playerRef = player
    databaseRef = database
    lyricsHelperRef = lyricsHelper
    dataStoreRef = dataStore
    isLandscape = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    isPlaying = player.isPlaying
    lastPausedElapsedMs = if (isPlaying || player.playWhenReady) null else SystemClock.elapsedRealtime()

    val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    scope = managerScope

    mainHandler.post {
      isAppInForeground =
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
      ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver)
    }
    ctx.registerComponentCallbacks(componentCallbacks)
    player.addListener(playerListener)

    // 1. Live config updates from DataStore
    managerScope.launch {
      dataStore.data
        .map { FloatingLyricsPreferences.readConfig(it) }
        .distinctUntilChanged()
        .collectLatest { newConfig ->
          val prevMode = config.secondaryMode
          val prevPosPreset = config.anchorPreset
          val prevWidth = config.widthPercent
          val prevStyle = config.style
          val prevLocked = config.locked
          val prevPosX = config.posX
          val prevPosY = config.posY
          val prevEnabled = config.enabled
          config = newConfig

          if (newConfig.enabled && !prevEnabled) {
            forceShowWhilePaused = false
          }

          if (
            newConfig.secondaryMode != prevMode &&
              (newConfig.secondaryMode == FloatingLyricsSecondaryMode.ROMANIZATION ||
                newConfig.secondaryMode == FloatingLyricsSecondaryMode.AUTO)
          ) {
            triggerLazyRomanization()
          }
          if (
            isViewAttached &&
              (newConfig.anchorPreset != prevPosPreset ||
                newConfig.widthPercent != prevWidth ||
                newConfig.style != prevStyle ||
                newConfig.locked != prevLocked ||
                newConfig.posX != prevPosX ||
                newConfig.posY != prevPosY)
          ) {
            applyWindowParams(updateLayoutOnly = true)
          }
          evaluateAndRender()
        }
    }

    // 2. Current track metadata + artwork + palette + SongEntity offset + LyricsEntity
    managerScope.launch {
      currentMediaMetadataFlow
        .distinctUntilChangedBy { it?.id }
        .collectLatest { metadata ->
          currentMetadata = metadata
          currentEntries = emptyList()
          currentLyricsEntity = null
          currentLyricsOffsetMs = 0L
          if (playerRef?.playWhenReady == true) {
            lastPausedElapsedMs = null
          }
          loadArtworkAndPalette(metadata)
          evaluateAndRender()
        }
    }

    managerScope.launch {
      currentMediaMetadataFlow
        .distinctUntilChangedBy { it?.id }
        .flatMapLatest { metadata ->
          if (metadata == null) flowOf(null) else database.song(metadata.id)
        }
        .collectLatest { song ->
          currentLyricsOffsetMs = song?.song?.lyricsOffset?.toLong() ?: 0L
          currentSongRomanizeEnabled = song?.song?.romanizeLyrics ?: true
          if (currentSongRomanizeEnabled) triggerLazyRomanization()
          evaluateAndRender()
        }
    }

    managerScope.launch {
      currentMediaMetadataFlow
        .distinctUntilChangedBy { it?.id }
        .flatMapLatest { metadata ->
          if (metadata == null) flowOf(null to null)
          else database.lyrics(metadata.id).map { metadata to it }.distinctUntilChanged()
        }
        .collectLatest { (metadata, entity) ->
          if (metadata == null) {
            currentLyricsEntity = null
            currentEntries = emptyList()
            evaluateAndRender()
            return@collectLatest
          }
          currentLyricsEntity = entity
          if (entity == null || entity.lyrics.isBlank() || entity.lyrics == LyricsEntity.LYRICS_NOT_FOUND) {
            currentEntries = emptyList()
            if (entity == null && config.enabled && config.autoFetchLyrics) {
              fetchLyricsIfAllowed(metadata)
            }
          } else {
            val parsed = withContext(Dispatchers.Default) { parseAndApplyTranslations(entity) }
            currentEntries = parsed
            triggerLazyRomanization()
          }
          evaluateAndRender()
        }
    }

    // 3. Re-check auto-fetch when the user turns Floating Lyrics ON mid-song
    managerScope.launch {
      dataStore.data
        .map {
          (it[FloatingLyricsEnabledKey] ?: false) && (it[FloatingLyricsAutoFetchKey] ?: true)
        }
        .distinctUntilChanged()
        .collectLatest { shouldAutoFetch ->
          val meta = currentMetadata ?: return@collectLatest
          if (shouldAutoFetch && currentLyricsEntity == null) {
            fetchLyricsIfAllowed(meta)
          }
        }
    }

    // 4. Live Shadowing updates
    managerScope.launch {
      ShadowingSessionManager.isSessionActive.collectLatest { evaluateAndRender() }
    }
    managerScope.launch {
      ShadowingSessionManager.state.collectLatest {
        if (config.followShadowing && ShadowingSessionManager.isSessionActive.value) {
          evaluateAndRender()
        }
      }
    }
  }

  /**
   * Synchronous fast-path invoked directly by [FloatingLyricsActionReceiver] so notification
   * taps (Show/Hide, Lock/Unlock, Off) respond instantly on the first click without waiting for
   * a DataStore read/write round-trip.
   */
  fun handleNotificationAction(context: Context, action: String): Boolean {
    val s = scope ?: return false
    mainHandler.post {
      val ctx = appContext ?: context.applicationContext
      when (action) {
        FloatingLyricsNotification.ACTION_TOGGLE_LOCK -> {
          val nextLocked = !config.locked
          config = config.copy(locked = nextLocked)
          if (isViewAttached) applyWindowParams(updateLayoutOnly = true)
          lastRenderedNotificationKey = ""
          evaluateAndRender()
          s.launch {
            FloatingLyricsPreferences.edit(ctx) { it[FloatingLyricsLockedKey] = nextLocked }
          }
        }
        FloatingLyricsNotification.ACTION_TOGGLE_VISIBLE -> {
          val currentlyVisible = isViewAttached
          val nextManualVisible = !currentlyVisible
          forceShowWhilePaused = nextManualVisible
          if (nextManualVisible) {
            lastPausedElapsedMs = null
          }
          config = config.copy(manualVisible = nextManualVisible)
          lastRenderedNotificationKey = ""
          evaluateAndRender()
          s.launch {
            FloatingLyricsPreferences.edit(ctx) {
              it[FloatingLyricsManualVisibleKey] = nextManualVisible
            }
          }
        }
        FloatingLyricsNotification.ACTION_DISABLE -> {
          forceShowWhilePaused = false
          config = config.copy(enabled = false)
          lastRenderedNotificationKey = ""
          removeOverlayView()
          FloatingLyricsNotification.cancel(ctx)
          updateTicker(shouldTick = false, fastKaraoke = false, waitForPauseHide = false)
          s.launch {
            FloatingLyricsPreferences.edit(ctx) { it[FloatingLyricsEnabledKey] = false }
          }
        }
      }
    }
    return true
  }

  fun detach() {
    snapAnimator?.cancel()
    snapAnimator = null
    tickerJob?.cancel()
    tickerJob = null
    currentTickerIntervalMs = 0L
    artworkJob?.cancel()
    artworkJob = null
    romanizeJob?.cancel()
    romanizeJob = null
    scope?.cancel()
    scope = null

    playerRef?.removeListener(playerListener)
    playerRef = null
    databaseRef = null
    lyricsHelperRef = null
    dataStoreRef = null

    val ctxToClear = appContext
    val wmToRemove = windowManager
    val viewToRemove = overlayView
    val wasAttached = isViewAttached

    appContext = null
    windowManager = null
    overlayView = null
    layoutParams = null
    isViewAttached = false
    currentArtBitmap = null
    currentMetadata = null
    forceShowWhilePaused = false
    lastRenderedNotificationKey = ""
    _isOverlayVisible.value = false
    _liveSnapshot.value = null

    if (ctxToClear != null) {
      runCatching { ctxToClear.unregisterComponentCallbacks(componentCallbacks) }
      FloatingLyricsNotification.cancel(ctxToClear)
    }

    val cleanupUi = Runnable {
      runCatching { ProcessLifecycleOwner.get().lifecycle.removeObserver(lifecycleObserver) }
      if (wasAttached && wmToRemove != null && viewToRemove != null) {
        runCatching { wmToRemove.removeViewImmediate(viewToRemove) }
          .onFailure { runCatching { wmToRemove.removeView(viewToRemove) } }
      }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) {
      cleanupUi.run()
    } else {
      mainHandler.post(cleanupUi)
    }
  }

  fun resetPosition(context: Context) {
    val yDefault = dpToPx(context, 72)
    config =
      config.copy(
        anchorPreset = FloatingLyricsAnchorPreset.TOP_CENTER,
        posX = 0,
        posY = yDefault,
      )
    if (isViewAttached) applyWindowParams(updateLayoutOnly = true)
    scope?.launch {
      FloatingLyricsPreferences.edit(context) { prefs ->
        prefs[FloatingLyricsAnchorPresetKey] = FloatingLyricsAnchorPreset.TOP_CENTER.name
        prefs[FloatingLyricsPosXKey] = 0
        prefs[FloatingLyricsPosYKey] = yDefault
      }
    }
  }

  private fun updatePlayingState(playing: Boolean) {
    val changed = isPlaying != playing
    isPlaying = playing
    val bufferingToPlay = playerRef?.let { it.playWhenReady && it.playbackState == Player.STATE_BUFFERING } == true
    lastPausedElapsedMs =
      if (playing || bufferingToPlay) null else (lastPausedElapsedMs ?: SystemClock.elapsedRealtime())
    if (changed || bufferingToPlay) {
      mainHandler.post { evaluateAndRender() }
    }
  }

  private suspend fun fetchLyricsIfAllowed(metadata: MediaMetadata) {
    val ds = dataStoreRef ?: return
    val helper = lyricsHelperRef ?: return
    val db = databaseRef ?: return
    val prefs = ds.data.first()
    if (prefs[DataSaverEnabledKey] == true) return
    if (db.lyrics(metadata.id).first() != null) return
    try {
      val result = withContext(Dispatchers.IO) { helper.getLyrics(metadata) }
      db.query {
        upsert(
          LyricsEntity(
            id = metadata.id,
            lyrics = result.lyrics.orEmpty(),
            provider = result.providerName,
          ),
        )
      }
    } catch (e: Exception) {
      Timber.tag(TAG).d(e, "Auto-fetch lyrics failed for ${metadata.id}")
    }
  }

  private fun parseAndApplyTranslations(entity: LyricsEntity): List<LyricsEntry> {
    val entries = LyricsUtils.parseLyrics(entity.lyrics)
    if (!entity.translatedLyrics.isNullOrBlank()) {
      val translatedLines = entity.translatedLyrics.lines()
      val nonEmpty = entries.mapIndexedNotNull { idx, entry -> if (entry.text.isNotBlank()) idx else null }
      nonEmpty.forEachIndexed { tIdx, entryIdx ->
        if (tIdx < translatedLines.size) {
          entries[entryIdx].translatedTextFlow.value = translatedLines[tIdx]
        }
      }
    }
    return entries
  }

  private fun triggerLazyRomanization() {
    romanizeJob?.cancel()
    val ds = dataStoreRef ?: return
    val entries = currentEntries
    if (entries.isEmpty() || !currentSongRomanizeEnabled) return
    if (
      config.secondaryMode != FloatingLyricsSecondaryMode.ROMANIZATION &&
        config.secondaryMode != FloatingLyricsSecondaryMode.AUTO
    ) {
      return
    }
    val s = scope ?: return
    romanizeJob =
      s.launch(Dispatchers.Default) {
        val prefs = ds.data.first()
        val romJa = prefs[LyricsRomanizeJapaneseKey] ?: true
        val romKo = prefs[LyricsRomanizeKoreanKey] ?: true
        val romZh = prefs[LyricsRomanizeChineseKey] ?: true
        val romRu = prefs[LyricsRomanizeRussianKey] ?: true
        val romUk = prefs[LyricsRomanizeUkrainianKey] ?: true
        val romSr = prefs[LyricsRomanizeSerbianKey] ?: true
        val romBg = prefs[LyricsRomanizeBulgarianKey] ?: true
        val romBe = prefs[LyricsRomanizeBelarusianKey] ?: true
        val romKy = prefs[LyricsRomanizeKyrgyzKey] ?: true
        val romMk = prefs[LyricsRomanizeMacedonianKey] ?: true
        val romHi = prefs[LyricsRomanizeHindiKey] ?: true
        val romPa = prefs[LyricsRomanizePunjabiKey] ?: true
        val cyrByLine = prefs[LyricsRomanizeCyrillicByLineKey] ?: false

        var updatedAny = false
        for (entry in entries) {
          if (!isActive) return@launch
          if (!entry.romanizedTextFlow.value.isNullOrBlank()) continue
          val text = entry.text
          val rom: String? =
            when {
              romJa && LyricsUtils.isJapanese(text) -> LyricsUtils.romanizeJapanese(text)
              romKo && LyricsUtils.isKorean(text) -> LyricsUtils.romanizeKorean(text)
              romZh && LyricsUtils.isChinese(text) -> LyricsUtils.romanizeChinese(text)
              romHi && LyricsUtils.isHindi(text) -> LyricsUtils.romanizeHindi(text)
              romPa && LyricsUtils.isPunjabi(text) -> LyricsUtils.romanizePunjabi(text)
              (romRu || romUk || romSr || romBg || romBe || romKy || romMk) -> {
                if (
                  cyrByLine ||
                    LyricsUtils.isRussian(text) ||
                    LyricsUtils.isUkrainian(text) ||
                    LyricsUtils.isSerbian(text) ||
                    LyricsUtils.isBulgarian(text) ||
                    LyricsUtils.isBelarusian(text) ||
                    LyricsUtils.isKyrgyz(text) ||
                    LyricsUtils.isMacedonian(text)
                ) {
                  LyricsUtils.romanizeCyrillic(text)
                } else null
              }
              else -> null
            }
          if (!rom.isNullOrBlank() && !rom.equals(text, ignoreCase = true)) {
            entry.romanizedTextFlow.value = rom
            updatedAny = true
          }
        }
        if (updatedAny) {
          mainHandler.post { evaluateAndRender() }
        }
      }
  }

  private fun loadArtworkAndPalette(metadata: MediaMetadata?) {
    artworkJob?.cancel()
    val ctx = appContext ?: return
    val url = metadata?.thumbnailUrl
    if (url.isNullOrBlank()) {
      currentArtBitmap = null
      paletteBgColor = 0xFF141418.toInt()
      paletteAccentColor = 0xFF8AB4F8.toInt()
      overlayView?.setAlbumArt(null)
      return
    }
    val s = scope ?: return
    artworkJob =
      s.launch(Dispatchers.IO) {
        val bmp =
          runCatching {
            val req =
              ImageRequest.Builder(ctx)
                .data(url)
                .size(256, 256)
                .precision(Precision.EXACT)
                .allowHardware(false)
                .build()
            ctx.imageLoader.execute(req).image?.toBitmap()
          }.getOrNull()
        val palette = bmp?.let { runCatching { Palette.from(it).maximumColorCount(8).generate() }.getOrNull() }
        val dominantDark =
          palette?.getDarkVibrantColor(
            palette.getDarkMutedColor(palette.getDominantColor(0xFF141418.toInt())),
          ) ?: 0xFF141418.toInt()
        val accent =
          palette?.getLightVibrantColor(
            palette.getVibrantColor(palette.getLightMutedColor(0xFF8AB4F8.toInt())),
          ) ?: 0xFF8AB4F8.toInt()
        val safeBg =
          if (ColorUtils.calculateLuminance(dominantDark) > 0.25) {
            ColorUtils.blendARGB(dominantDark, Color.BLACK, 0.52f)
          } else {
            dominantDark
          }
        withContext(Dispatchers.Main.immediate) {
          currentArtBitmap = bmp
          paletteBgColor = safeBg
          paletteAccentColor = accent
          overlayView?.setAlbumArt(bmp)
          evaluateAndRender()
        }
      }
  }

  private fun resolveCurrentContent(): FloatingLyricsContent {
    val meta = currentMetadata
    val title = meta?.title.orEmpty()
    val artist = meta?.artists?.joinToString(", ") { it.name }.orEmpty()
    val shadowingActive =
      config.followShadowing && ShadowingSessionManager.isSessionActive.value

    if (shadowingActive) {
      return FloatingLyricsResolver.resolveShadowing(
        state = ShadowingSessionManager.state.value,
        shadowingConfig = ShadowingSessionManager.config.value,
        floatingConfig = config,
        trackTitle = title,
      )
    }

    val posMs = playerRef?.currentPosition?.coerceAtLeast(0L) ?: 0L
    return FloatingLyricsResolver.resolveNormalLyrics(
      entries = currentEntries,
      positionMs = posMs,
      lyricsOffsetMs = currentLyricsOffsetMs,
      secondaryMode = config.secondaryMode,
      showTitleFallback = config.showTitleFallback,
      trackTitle = title,
      trackArtist = artist,
      lineCount = config.lineCount,
    )
  }

  private fun evaluateAndRender() {
    val ctx = appContext ?: return
    val hasPerm = FloatingLyricsPermission.canDrawOverlays(ctx)

    // Always read live ExoPlayer state so song transitions never leave stale isPlaying = false
    val livePlayer = playerRef
    val livePlaying = livePlayer?.isPlaying == true
    val bufferingToPlay =
      livePlayer != null && livePlayer.playWhenReady && livePlayer.playbackState == Player.STATE_BUFFERING
    if (livePlaying != isPlaying) {
      isPlaying = livePlaying
      if (livePlaying) {
        lastPausedElapsedMs = null
        forceShowWhilePaused = false
      }
    }
    if (bufferingToPlay) {
      lastPausedElapsedMs = null
    }

    val content = resolveCurrentContent()
    val shadowingActive =
      config.followShadowing && ShadowingSessionManager.isSessionActive.value
    val pausedElapsed =
      if (isPlaying || shadowingActive || bufferingToPlay || forceShowWhilePaused) 0L
      else (SystemClock.elapsedRealtime() - (lastPausedElapsedMs ?: SystemClock.elapsedRealtime())).coerceAtLeast(0L)

    val visible =
      FloatingLyricsResolver.shouldBeVisible(
        config = config,
        hasOverlayPermission = hasPerm,
        isAppInForeground = isAppInForeground,
        isPlaying = isPlaying,
        isShadowingActive = shadowingActive,
        pausedElapsedMs = pausedElapsed,
        isLandscape = isLandscape,
        hasLyrics = content.hasLyrics,
        isInstrumental = content.isInstrumental,
        isBufferingToPlay = bufferingToPlay,
        forceShowWhilePaused = forceShowWhilePaused,
      )

    // Keep ongoing silent notification updated when Floating Lyrics is enabled + permitted
    if (config.enabled && config.showNotification && hasPerm) {
      val notifKey = "${config.locked}|$visible|${currentMetadata?.id}|$shadowingActive"
      if (notifKey != lastRenderedNotificationKey) {
        lastRenderedNotificationKey = notifKey
        FloatingLyricsNotification.showOrUpdate(
          context = ctx,
          locked = config.locked,
          visible = visible,
          trackTitle = currentMetadata?.title.orEmpty(),
          isShadowing = shadowingActive,
        )
      }
    } else if (lastRenderedNotificationKey.isNotEmpty()) {
      lastRenderedNotificationKey = ""
      FloatingLyricsNotification.cancel(ctx)
    }

    val (bgColor, textColor, accentColor) = resolveColors()
    val effectivePlaying =
      if (shadowingActive) !ShadowingSessionManager.state.value.isPaused else isPlaying
    _liveSnapshot.value =
      LiveSnapshot(
        content = content,
        trackId = currentMetadata?.id.orEmpty(),
        trackTitle = currentMetadata?.title.orEmpty(),
        trackArtist = currentMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
        isPlaying = effectivePlaying,
        isShadowing = shadowingActive,
        locked = config.locked,
        visible = visible,
        bgColor = bgColor,
        textColor = textColor,
        accentColor = accentColor,
        lineCount = config.lineCount,
        bgOpacity = config.bgOpacity,
        cornerRadiusDp = config.cornerRadiusDp,
        liquidGlassEnabled = config.liquidGlassEnabled,
        glassBlurRadiusDp = config.glassBlurRadiusDp,
        glassTintStrength = config.glassTintStrength,
        glassHighlightIntensity = config.glassHighlightIntensity,
        glassChromaticAberration = config.glassChromaticAberration,
        glassDepthEffect = config.glassDepthEffect,
        glassShimmer = config.glassShimmer,
        dragPhysics = config.dragPhysics,
        positionMs = playerRef?.currentPosition?.coerceAtLeast(0L) ?: 0L,
        updatedAtMs = System.currentTimeMillis(),
      )

    if (!visible) {
      removeOverlayView()
      updateTicker(
        shouldTick = false,
        fastKaraoke = false,
        waitForPauseHide =
          config.enabled &&
            hasPerm &&
            config.autoHideWhenPaused &&
            !isPlaying &&
            !shadowingActive &&
            !bufferingToPlay &&
            pausedElapsed < config.pausedHideDelaySec * 1000L,
      )
      return
    }

    ensureOverlayViewAttached()
    val secondaryColor = ColorUtils.setAlphaComponent(textColor, 204)
    overlayView?.setAlbumArt(currentArtBitmap)
    overlayView?.render(
      FloatingLyricsRenderState(
        content = content,
        trackTitle = currentMetadata?.title.orEmpty(),
        trackArtist = currentMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
        isPlaying = effectivePlaying,
        accentColor = accentColor,
        backgroundColor = bgColor,
        textColor = textColor,
        secondaryTextColor = secondaryColor,
        config = config,
      ),
    )

    val needsFastKaraoke =
      config.wordKaraoke && !shadowingActive && !content.words.isNullOrEmpty() && isPlaying
    val needsPauseTimer =
      config.autoHideWhenPaused && !isPlaying && !shadowingActive && !bufferingToPlay && !forceShowWhilePaused
    updateTicker(
      shouldTick = isPlaying || shadowingActive || bufferingToPlay || needsPauseTimer,
      fastKaraoke = needsFastKaraoke,
      waitForPauseHide = needsPauseTimer,
    )
  }

  private fun seekLyricSentence(delta: Int) {
    if (ShadowingSessionManager.isSessionActive.value) {
      if (delta < 0) ShadowingSessionManager.onVolumeSkipPrevious()
      else ShadowingSessionManager.onVolumeSkipNext()
      return
    }
    val player = playerRef ?: return
    val targetMs =
      FloatingLyricsResolver.findSeekTargetTimeMs(
        entries = currentEntries,
        positionMs = player.currentPosition.coerceAtLeast(0L),
        lyricsOffsetMs = currentLyricsOffsetMs,
        delta = delta,
      )
    if (targetMs != null) {
      player.seekTo(targetMs)
      mainHandler.post { evaluateAndRender() }
    } else {
      // Fallback only when current song has no synced lyrics
      if (delta < 0) player.seekToPrevious() else player.seekToNext()
    }
  }

  private fun resolveColors(): Triple<Int, Int, Int> {
    val (baseBg, baseText, baseAccent) =
      when (config.colorMode) {
        FloatingLyricsColorMode.DARK -> Triple(0xFF121216.toInt(), 0xFFFFFFFF.toInt(), 0xFF8AB4F8.toInt())
        FloatingLyricsColorMode.LIGHT -> Triple(0xFFF6F6F9.toInt(), 0xFF16161C.toInt(), 0xFF1A73E8.toInt())
        FloatingLyricsColorMode.CUSTOM ->
          Triple(config.customBgColor, config.customTextColor, config.customAccentColor)
        FloatingLyricsColorMode.AUTO_ALBUM_ART ->
          Triple(paletteBgColor, 0xFFFFFFFF.toInt(), paletteAccentColor)
      }
    if (!config.syncGlobalLiquidGlass) return Triple(baseBg, baseText, baseAccent)
    val bg = if (config.syncedSurfaceTintColor != 0) config.syncedSurfaceTintColor else baseBg
    val text = if (config.syncedTextColor != 0) config.syncedTextColor else baseText
    return Triple(bg, text, baseAccent)
  }

  private fun ensureOverlayViewAttached() {
    if (isViewAttached) return
    val ctx = appContext ?: return
    val wm = windowManager ?: return

    val view =
      overlayView
        ?: FloatingLyricsOverlayView(
          context = ctx,
          onDragDelta = { dx, dy -> handleDragDelta(dx, dy) },
          onDragEnd = { vx, _ -> handleDragEnd(vx) },
          onPrevClick = { seekLyricSentence(-1) },
          onPlayPauseClick = {
            if (ShadowingSessionManager.isSessionActive.value) {
              ShadowingSessionManager.togglePlayPause()
            } else {
              val p = playerRef ?: return@FloatingLyricsOverlayView
              if (p.isPlaying) {
                forceShowWhilePaused = true
                p.pause()
              } else {
                forceShowWhilePaused = false
                p.play()
              }
            }
          },
          onNextClick = { seekLyricSentence(+1) },
          onLockClick = {
            config = config.copy(locked = true)
            if (isViewAttached) applyWindowParams(updateLayoutOnly = true)
            lastRenderedNotificationKey = ""
            evaluateAndRender()
            scope?.launch {
              FloatingLyricsPreferences.edit(ctx) { it[FloatingLyricsLockedKey] = true }
            }
            Toast.makeText(
                ctx,
                "Touch pass-through locked. Unlock from notification or Quick Settings.",
                Toast.LENGTH_LONG,
              )
              .show()
          },
          onOpenAppClick = {
            val intent =
              Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
              }
            runCatching { ctx.startActivity(intent) }
          },
          onHideClick = {
            forceShowWhilePaused = false
            config = config.copy(manualVisible = false)
            lastRenderedNotificationKey = ""
            evaluateAndRender()
            scope?.launch {
              FloatingLyricsPreferences.edit(ctx) { it[FloatingLyricsManualVisibleKey] = false }
            }
          },
        ).also { overlayView = it }

    val params = buildWindowParams(ctx)
    layoutParams = params
    try {
      wm.addView(view, params)
      isViewAttached = true
      _isOverlayVisible.value = true
    } catch (e: Exception) {
      Timber.tag(TAG).e(e, "Failed to attach Floating Lyrics overlay view")
      isViewAttached = false
      _isOverlayVisible.value = false
    }
  }

  private fun removeOverlayView() {
    snapAnimator?.cancel()
    snapAnimator = null
    if (!isViewAttached) return
    val wm = windowManager
    val view = overlayView
    if (wm != null && view != null) {
      runCatching { wm.removeView(view) }
    }
    isViewAttached = false
    _isOverlayVisible.value = false
  }

  private fun buildWindowParams(ctx: Context): WindowManager.LayoutParams {
    val metrics = ctx.resources.displayMetrics
    val screenW = metrics.widthPixels
    val screenH = metrics.heightPixels
    val marginPx = dpToPx(ctx, 12)
    val effectivePercent =
      if (config.style == FloatingLyricsStyle.CAPSULE) config.widthPercent.coerceAtMost(92)
      else config.widthPercent
    val widthPx = ((screenW * effectivePercent) / 100).coerceIn(dpToPx(ctx, 180), screenW - dpToPx(ctx, 4))

    var flags =
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    if (config.locked) {
      flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
    }

    val (x, y) = resolveAnchorXY(screenW, screenH, widthPx, marginPx, ctx)
    return WindowManager.LayoutParams(
        widthPx,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        flags,
        PixelFormat.TRANSLUCENT,
      )
      .apply {
        gravity = Gravity.TOP or Gravity.START
        this.x = x
        this.y = y
      }
  }

  private fun resolveAnchorXY(
    screenW: Int,
    screenH: Int,
    widthPx: Int,
    marginPx: Int,
    ctx: Context,
  ): Pair<Int, Int> {
    // 44dp clears Nothing Phone (2a) centered punch-hole status bar cleanly in Top Capsule mode
    val topSafeY = dpToPx(ctx, if (config.style == FloatingLyricsStyle.CAPSULE) 44 else 64)
    val bottomSafeY = (screenH - dpToPx(ctx, 150)).coerceAtLeast(topSafeY)
    val raw =
      when (config.anchorPreset) {
        FloatingLyricsAnchorPreset.TOP_CENTER -> ((screenW - widthPx) / 2) to topSafeY
        FloatingLyricsAnchorPreset.TOP_LEFT -> marginPx to topSafeY
        FloatingLyricsAnchorPreset.TOP_RIGHT -> (screenW - widthPx - marginPx) to topSafeY
        FloatingLyricsAnchorPreset.BOTTOM_CENTER -> ((screenW - widthPx) / 2) to bottomSafeY
        FloatingLyricsAnchorPreset.CUSTOM -> config.posX to config.posY
      }
    return if (config.keepInsideScreen) {
      val maxX = (screenW - widthPx).coerceAtLeast(0)
      val maxY = (screenH - dpToPx(ctx, 64)).coerceAtLeast(0)
      raw.first.coerceIn(0, maxX) to raw.second.coerceIn(0, maxY)
    } else raw
  }

  private fun applyWindowParams(updateLayoutOnly: Boolean) {
    val ctx = appContext ?: return
    val wm = windowManager ?: return
    val view = overlayView ?: return
    if (!isViewAttached) return
    val params = buildWindowParams(ctx)
    layoutParams = params
    if (updateLayoutOnly) {
      runCatching { wm.updateViewLayout(view, params) }
    }
  }

  private fun handleDragDelta(dx: Float, dy: Float) {
    snapAnimator?.cancel()
    val ctx = appContext ?: return
    val wm = windowManager ?: return
    val view = overlayView ?: return
    val params = layoutParams ?: return
    val metrics = ctx.resources.displayMetrics
    var nextX = (params.x + dx).toInt()
    var nextY = (params.y + dy).toInt()
    if (config.keepInsideScreen) {
      val maxX = (metrics.widthPixels - view.width.coerceAtLeast(params.width)).coerceAtLeast(0)
      val maxY = (metrics.heightPixels - view.height.coerceAtLeast(dpToPx(ctx, 48))).coerceAtLeast(0)
      nextX = nextX.coerceIn(0, maxX)
      nextY = nextY.coerceIn(0, maxY)
    }
    params.x = nextX
    params.y = nextY
    runCatching { wm.updateViewLayout(view, params) }
  }

  private fun handleDragEnd(velocityX: Float) {
    val ctx = appContext ?: return
    val wm = windowManager ?: return
    val view = overlayView ?: return
    val params = layoutParams ?: return
    val metrics = ctx.resources.displayMetrics
    val startX = params.x
    var targetX = startX
    if (config.snapToEdge) {
      targetX =
        FloatingLyricsResolver.snapXToEdge(
          currentX = startX + (velocityX * 0.08f).toInt(),
          overlayWidthPx = view.width.coerceAtLeast(params.width),
          screenWidthPx = metrics.widthPixels,
          marginPx = dpToPx(ctx, 12),
        )
    }
    val finalY = params.y

    if (targetX != startX) {
      val tension =
        when (config.dragPhysics) {
          FloatingLyricsDragPhysics.BOUNCY_RUBBER -> 2.4f
          FloatingLyricsDragPhysics.FLUID_WATER -> 1.35f
          FloatingLyricsDragPhysics.CRISP -> 0.4f
        }
      snapAnimator?.cancel()
      snapAnimator =
        ValueAnimator.ofInt(startX, targetX).apply {
          duration = if (config.dragPhysics == FloatingLyricsDragPhysics.CRISP) 180L else 380L
          interpolator = OvershootInterpolator(tension)
          addUpdateListener { anim ->
            if (!isViewAttached) return@addUpdateListener
            params.x = anim.animatedValue as Int
            runCatching { wm.updateViewLayout(view, params) }
          }
          start()
        }
    }

    config = config.copy(anchorPreset = FloatingLyricsAnchorPreset.CUSTOM, posX = targetX, posY = finalY)
    scope?.launch {
      FloatingLyricsPreferences.edit(ctx) { prefs ->
        prefs[FloatingLyricsAnchorPresetKey] = FloatingLyricsAnchorPreset.CUSTOM.name
        prefs[FloatingLyricsPosXKey] = targetX
        prefs[FloatingLyricsPosYKey] = finalY
      }
    }
  }

  private fun updateTicker(shouldTick: Boolean, fastKaraoke: Boolean, waitForPauseHide: Boolean) {
    val needed = shouldTick || waitForPauseHide
    if (!needed) {
      tickerJob?.cancel()
      tickerJob = null
      currentTickerIntervalMs = 0L
      return
    }
    val intervalMs = if (fastKaraoke) 80L else 220L
    if (tickerJob?.isActive == true && currentTickerIntervalMs == intervalMs) return
    tickerJob?.cancel()
    currentTickerIntervalMs = intervalMs
    val s = scope ?: return
    tickerJob =
      s.launch {
        while (isActive) {
          delay(intervalMs)
          evaluateAndRender()
        }
      }
  }

  /**
   * Computes a fresh live snapshot on demand for Echo Connect (`/v1/floating-lyrics`) so the
   * Windows 11 desktop companion stays synced even when the phone's own overlay is hidden.
   */
  fun buildFreshSnapshot(): LiveSnapshot? {
    val meta = currentMetadata ?: return _liveSnapshot.value
    val content = resolveCurrentContent()
    val shadowingActive = config.followShadowing && ShadowingSessionManager.isSessionActive.value
    val (bgColor, textColor, accentColor) = resolveColors()
    val effectivePlaying =
      if (shadowingActive) !ShadowingSessionManager.state.value.isPaused
      else (playerRef?.isPlaying == true)
    return LiveSnapshot(
      content = content,
      trackId = meta.id,
      trackTitle = meta.title,
      trackArtist = meta.artists.joinToString(", ") { it.name },
      isPlaying = effectivePlaying,
      isShadowing = shadowingActive,
      locked = config.locked,
      visible = isViewAttached,
      bgColor = bgColor,
      textColor = textColor,
      accentColor = accentColor,
      lineCount = config.lineCount,
      bgOpacity = config.bgOpacity,
      cornerRadiusDp = config.cornerRadiusDp,
      liquidGlassEnabled = config.liquidGlassEnabled,
      glassBlurRadiusDp = config.glassBlurRadiusDp,
      glassTintStrength = config.glassTintStrength,
      glassHighlightIntensity = config.glassHighlightIntensity,
      glassChromaticAberration = config.glassChromaticAberration,
      glassDepthEffect = config.glassDepthEffect,
      glassShimmer = config.glassShimmer,
      dragPhysics = config.dragPhysics,
      positionMs = playerRef?.currentPosition?.coerceAtLeast(0L) ?: 0L,
      updatedAtMs = System.currentTimeMillis(),
    ).also { _liveSnapshot.value = it }
  }

  fun handleRemoteControl(action: String) {
    val ctx = appContext
    when (action) {
      "prev_line" -> seekLyricSentence(-1)
      "next_line" -> seekLyricSentence(+1)
      "play_pause" -> {
        if (ShadowingSessionManager.isSessionActive.value) {
          ShadowingSessionManager.togglePlayPause()
        } else {
          val p = playerRef ?: return
          if (p.isPlaying) p.pause() else p.play()
        }
      }
      "toggle_lock" -> if (ctx != null) handleNotificationAction(ctx, FloatingLyricsNotification.ACTION_TOGGLE_LOCK)
      "toggle_visible" -> if (ctx != null) handleNotificationAction(ctx, FloatingLyricsNotification.ACTION_TOGGLE_VISIBLE)
    }
  }

  private fun dpToPx(context: Context, dp: Int): Int =
    (dp * context.resources.displayMetrics.density).toInt()
}
