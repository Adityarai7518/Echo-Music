package echo.music.iad1tya.floatinglyrics

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import echo.music.iad1tya.constants.FloatingLyricsAnchorPresetKey
import echo.music.iad1tya.constants.FloatingLyricsAutoFetchKey
import echo.music.iad1tya.constants.FloatingLyricsAutoHidePausedKey
import echo.music.iad1tya.constants.FloatingLyricsBgOpacityKey
import echo.music.iad1tya.constants.FloatingLyricsColorModeKey
import echo.music.iad1tya.constants.FloatingLyricsCornerRadiusDpKey
import echo.music.iad1tya.constants.FloatingLyricsCustomAccentColorKey
import echo.music.iad1tya.constants.FloatingLyricsCustomBgColorKey
import echo.music.iad1tya.constants.FloatingLyricsCustomTextColorKey
import echo.music.iad1tya.constants.FloatingLyricsDragPhysicsKey
import echo.music.iad1tya.constants.FloatingLyricsEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsFollowShadowingKey
import echo.music.iad1tya.constants.FloatingLyricsGlassBlurRadiusKey
import echo.music.iad1tya.constants.FloatingLyricsGlassChromaticKey
import echo.music.iad1tya.constants.FloatingLyricsGlassDepthKey
import echo.music.iad1tya.constants.FloatingLyricsGlassHighlightKey
import echo.music.iad1tya.constants.FloatingLyricsGlassLensAmountKey
import echo.music.iad1tya.constants.FloatingLyricsGlassLensHeightKey
import echo.music.iad1tya.constants.FloatingLyricsGlassShimmerKey
import echo.music.iad1tya.constants.FloatingLyricsGlassTintStrengthKey
import echo.music.iad1tya.constants.FloatingLyricsGlassVibrancyKey
import echo.music.iad1tya.constants.FloatingLyricsHideInstrumentalKey
import echo.music.iad1tya.constants.FloatingLyricsHideLandscapeKey
import echo.music.iad1tya.constants.FloatingLyricsHideNoLyricsKey
import echo.music.iad1tya.constants.FloatingLyricsKeepInsideScreenKey
import echo.music.iad1tya.constants.FloatingLyricsLineCountKey
import echo.music.iad1tya.constants.FloatingLyricsLiquidGlassEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsLockedKey
import echo.music.iad1tya.constants.FloatingLyricsManualVisibleKey
import echo.music.iad1tya.constants.FloatingLyricsPausedHideDelaySecKey
import echo.music.iad1tya.constants.FloatingLyricsPosXKey
import echo.music.iad1tya.constants.FloatingLyricsPosYKey
import echo.music.iad1tya.constants.FloatingLyricsSecondaryModeKey
import echo.music.iad1tya.constants.FloatingLyricsShowAlbumArtKey
import echo.music.iad1tya.constants.FloatingLyricsShowControlsOnTapKey
import echo.music.iad1tya.constants.FloatingLyricsShowNotificationKey
import echo.music.iad1tya.constants.FloatingLyricsShowShadowingMeaningKey
import echo.music.iad1tya.constants.FloatingLyricsShowShadowingPhaseKey
import echo.music.iad1tya.constants.FloatingLyricsShowTitleFallbackKey
import echo.music.iad1tya.constants.FloatingLyricsSnapToEdgeKey
import echo.music.iad1tya.constants.FloatingLyricsStyleKey
import echo.music.iad1tya.constants.FloatingLyricsSyncGlobalGlassKey
import echo.music.iad1tya.constants.FloatingLyricsTextAlignKey
import echo.music.iad1tya.constants.FloatingLyricsTextShadowKey
import echo.music.iad1tya.constants.FloatingLyricsTextSizeSpKey
import echo.music.iad1tya.constants.FloatingLyricsVisibilityModeKey
import echo.music.iad1tya.constants.FloatingLyricsWidthPercentKey
import echo.music.iad1tya.constants.FloatingLyricsWordKaraokeKey
import echo.music.iad1tya.constants.LiquidGlassBlurRadiusKey
import echo.music.iad1tya.constants.LiquidGlassChromaticAberrationKey
import echo.music.iad1tya.constants.LiquidGlassDepthEffectKey
import echo.music.iad1tya.constants.LiquidGlassLensAmountKey
import echo.music.iad1tya.constants.LiquidGlassLensHeightKey
import echo.music.iad1tya.constants.LiquidGlassSurfaceOpacityKey
import echo.music.iad1tya.constants.LiquidGlassSurfaceTintColorKey
import echo.music.iad1tya.constants.LiquidGlassTextColorKey
import echo.music.iad1tya.constants.LiquidGlassVibrancyKey
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAlign
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAnchorPreset
import echo.music.iad1tya.lyrics.floating.FloatingLyricsColorMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsConfig
import echo.music.iad1tya.lyrics.floating.FloatingLyricsDragPhysics
import echo.music.iad1tya.lyrics.floating.FloatingLyricsSecondaryMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsStyle
import echo.music.iad1tya.lyrics.floating.FloatingLyricsVisibilityMode
import echo.music.iad1tya.utils.dataStore

object FloatingLyricsPreferences {

  fun readConfig(prefs: Preferences): FloatingLyricsConfig {
    val default = FloatingLyricsConfig()
    val syncGlobal = prefs[FloatingLyricsSyncGlobalGlassKey] ?: default.syncGlobalLiquidGlass

    val effectiveVibrancy =
      if (syncGlobal) (prefs[LiquidGlassVibrancyKey] ?: 1f).coerceIn(0f, 2f)
      else (prefs[FloatingLyricsGlassVibrancyKey] ?: default.glassVibrancy).coerceIn(0f, 2f)
    val effectiveBlur =
      if (syncGlobal) (prefs[LiquidGlassBlurRadiusKey] ?: 8f).coerceIn(0f, 36f)
      else (prefs[FloatingLyricsGlassBlurRadiusKey] ?: default.glassBlurRadiusDp).coerceIn(0f, 36f)
    val effectiveLensHeight =
      if (syncGlobal) (prefs[LiquidGlassLensHeightKey] ?: 0.5f).coerceIn(0f, 1f)
      else (prefs[FloatingLyricsGlassLensHeightKey] ?: default.glassLensHeight).coerceIn(0f, 1f)
    val effectiveLensAmount =
      if (syncGlobal) (prefs[LiquidGlassLensAmountKey] ?: 0.5f).coerceIn(0f, 1f)
      else (prefs[FloatingLyricsGlassLensAmountKey] ?: default.glassLensAmount).coerceIn(0f, 1f)
    val effectiveChromatic =
      if (syncGlobal) (prefs[LiquidGlassChromaticAberrationKey] ?: true)
      else (prefs[FloatingLyricsGlassChromaticKey] ?: default.glassChromaticAberration)
    val effectiveDepth =
      if (syncGlobal) (prefs[LiquidGlassDepthEffectKey] ?: true)
      else (prefs[FloatingLyricsGlassDepthKey] ?: default.glassDepthEffect)
    val effectiveOpacity =
      if (syncGlobal) (prefs[LiquidGlassSurfaceOpacityKey] ?: 0.4f).coerceIn(0f, 1f)
      else (prefs[FloatingLyricsBgOpacityKey] ?: default.bgOpacity).coerceIn(0f, 1f)
    val effectiveTintOverride =
      if (syncGlobal) (prefs[LiquidGlassSurfaceTintColorKey] ?: 0) else 0
    val effectiveTextOverride =
      if (syncGlobal) (prefs[LiquidGlassTextColorKey] ?: 0) else 0

    return FloatingLyricsConfig(
      enabled = prefs[FloatingLyricsEnabledKey] ?: default.enabled,
      style =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsStyleKey],
          FloatingLyricsStyle.entries,
          default.style,
        ),
      visibilityMode =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsVisibilityModeKey],
          FloatingLyricsVisibilityMode.entries,
          default.visibilityMode,
        ),
      followShadowing = prefs[FloatingLyricsFollowShadowingKey] ?: default.followShadowing,
      showShadowingMeaning =
        prefs[FloatingLyricsShowShadowingMeaningKey] ?: default.showShadowingMeaning,
      showShadowingPhase = prefs[FloatingLyricsShowShadowingPhaseKey] ?: default.showShadowingPhase,
      secondaryMode =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsSecondaryModeKey],
          FloatingLyricsSecondaryMode.entries,
          default.secondaryMode,
        ),
      lineCount = (prefs[FloatingLyricsLineCountKey] ?: default.lineCount).coerceIn(1, 5),
      autoFetchLyrics = prefs[FloatingLyricsAutoFetchKey] ?: default.autoFetchLyrics,
      autoHideWhenPaused = prefs[FloatingLyricsAutoHidePausedKey] ?: default.autoHideWhenPaused,
      pausedHideDelaySec =
        (prefs[FloatingLyricsPausedHideDelaySecKey] ?: default.pausedHideDelaySec).coerceIn(0, 60),
      hideWhenNoLyrics = prefs[FloatingLyricsHideNoLyricsKey] ?: default.hideWhenNoLyrics,
      hideDuringInstrumental =
        prefs[FloatingLyricsHideInstrumentalKey] ?: default.hideDuringInstrumental,
      hideInLandscape = prefs[FloatingLyricsHideLandscapeKey] ?: default.hideInLandscape,
      showTitleFallback = prefs[FloatingLyricsShowTitleFallbackKey] ?: default.showTitleFallback,
      showAlbumArt = prefs[FloatingLyricsShowAlbumArtKey] ?: default.showAlbumArt,
      wordKaraoke = prefs[FloatingLyricsWordKaraokeKey] ?: default.wordKaraoke,
      textSizeSp =
        (prefs[FloatingLyricsTextSizeSpKey] ?: default.textSizeSp).coerceIn(11f, 26f),
      widthPercent =
        (prefs[FloatingLyricsWidthPercentKey] ?: default.widthPercent).coerceIn(45, 100),
      bgOpacity = effectiveOpacity,
      cornerRadiusDp =
        (prefs[FloatingLyricsCornerRadiusDpKey] ?: default.cornerRadiusDp).coerceIn(0f, 32f),
      textAlign =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsTextAlignKey],
          FloatingLyricsAlign.entries,
          default.textAlign,
        ),
      textShadow = prefs[FloatingLyricsTextShadowKey] ?: default.textShadow,
      colorMode =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsColorModeKey],
          FloatingLyricsColorMode.entries,
          default.colorMode,
        ),
      customTextColor = prefs[FloatingLyricsCustomTextColorKey] ?: default.customTextColor,
      customBgColor = prefs[FloatingLyricsCustomBgColorKey] ?: default.customBgColor,
      customAccentColor = prefs[FloatingLyricsCustomAccentColorKey] ?: default.customAccentColor,
      dragPhysics =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsDragPhysicsKey],
          FloatingLyricsDragPhysics.entries,
          default.dragPhysics,
        ),
      snapToEdge = prefs[FloatingLyricsSnapToEdgeKey] ?: default.snapToEdge,
      locked = prefs[FloatingLyricsLockedKey] ?: default.locked,
      showControlsOnTap = prefs[FloatingLyricsShowControlsOnTapKey] ?: default.showControlsOnTap,
      keepInsideScreen = prefs[FloatingLyricsKeepInsideScreenKey] ?: default.keepInsideScreen,
      showNotification = prefs[FloatingLyricsShowNotificationKey] ?: default.showNotification,
      posX = prefs[FloatingLyricsPosXKey] ?: default.posX,
      posY = prefs[FloatingLyricsPosYKey] ?: default.posY,
      anchorPreset =
        FloatingLyricsConfig.parseEnum(
          prefs[FloatingLyricsAnchorPresetKey],
          FloatingLyricsAnchorPreset.entries,
          default.anchorPreset,
        ),
      manualVisible = prefs[FloatingLyricsManualVisibleKey] ?: default.manualVisible,
      liquidGlassEnabled =
        prefs[FloatingLyricsLiquidGlassEnabledKey] ?: default.liquidGlassEnabled,
      syncGlobalLiquidGlass = syncGlobal,
      glassVibrancy = effectiveVibrancy,
      glassBlurRadiusDp = effectiveBlur,
      glassLensHeight = effectiveLensHeight,
      glassLensAmount = effectiveLensAmount,
      glassTintStrength =
        (prefs[FloatingLyricsGlassTintStrengthKey] ?: default.glassTintStrength).coerceIn(0f, 1f),
      glassHighlightIntensity =
        (prefs[FloatingLyricsGlassHighlightKey] ?: default.glassHighlightIntensity).coerceIn(0f, 1f),
      glassChromaticAberration = effectiveChromatic,
      glassDepthEffect = effectiveDepth,
      glassShimmer = prefs[FloatingLyricsGlassShimmerKey] ?: default.glassShimmer,
      syncedSurfaceTintColor = effectiveTintOverride,
      syncedTextColor = effectiveTextOverride,
    )
  }

  suspend fun edit(context: Context, transform: (MutablePreferences) -> Unit) {
    context.applicationContext.dataStore.edit(transform)
  }

  suspend fun resetAppearanceAndOverlay(context: Context) {
    val d = FloatingLyricsConfig()
    edit(context) { prefs ->
      prefs[FloatingLyricsStyleKey] = d.style.name
      prefs[FloatingLyricsVisibilityModeKey] = d.visibilityMode.name
      prefs[FloatingLyricsSecondaryModeKey] = d.secondaryMode.name
      prefs[FloatingLyricsLineCountKey] = d.lineCount
      prefs[FloatingLyricsFollowShadowingKey] = d.followShadowing
      prefs[FloatingLyricsShowShadowingMeaningKey] = d.showShadowingMeaning
      prefs[FloatingLyricsShowShadowingPhaseKey] = d.showShadowingPhase
      prefs[FloatingLyricsAutoHidePausedKey] = d.autoHideWhenPaused
      prefs[FloatingLyricsPausedHideDelaySecKey] = d.pausedHideDelaySec
      prefs[FloatingLyricsHideNoLyricsKey] = d.hideWhenNoLyrics
      prefs[FloatingLyricsHideInstrumentalKey] = d.hideDuringInstrumental
      prefs[FloatingLyricsHideLandscapeKey] = d.hideInLandscape
      prefs[FloatingLyricsShowTitleFallbackKey] = d.showTitleFallback
      prefs[FloatingLyricsShowAlbumArtKey] = d.showAlbumArt
      prefs[FloatingLyricsWordKaraokeKey] = d.wordKaraoke
      prefs[FloatingLyricsTextSizeSpKey] = d.textSizeSp
      prefs[FloatingLyricsWidthPercentKey] = d.widthPercent
      prefs[FloatingLyricsBgOpacityKey] = d.bgOpacity
      prefs[FloatingLyricsCornerRadiusDpKey] = d.cornerRadiusDp
      prefs[FloatingLyricsTextAlignKey] = d.textAlign.name
      prefs[FloatingLyricsTextShadowKey] = d.textShadow
      prefs[FloatingLyricsColorModeKey] = d.colorMode.name
      prefs[FloatingLyricsCustomTextColorKey] = d.customTextColor
      prefs[FloatingLyricsCustomBgColorKey] = d.customBgColor
      prefs[FloatingLyricsCustomAccentColorKey] = d.customAccentColor
      prefs[FloatingLyricsDragPhysicsKey] = d.dragPhysics.name
      prefs[FloatingLyricsSnapToEdgeKey] = d.snapToEdge
      prefs[FloatingLyricsLockedKey] = false
      prefs[FloatingLyricsShowControlsOnTapKey] = d.showControlsOnTap
      prefs[FloatingLyricsKeepInsideScreenKey] = d.keepInsideScreen
      prefs[FloatingLyricsShowNotificationKey] = d.showNotification
      prefs[FloatingLyricsAnchorPresetKey] = FloatingLyricsAnchorPreset.TOP_CENTER.name
      prefs[FloatingLyricsPosXKey] = 0
      prefs[FloatingLyricsPosYKey] = (72 * context.resources.displayMetrics.density).toInt()
      prefs[FloatingLyricsManualVisibleKey] = true
      prefs[FloatingLyricsLiquidGlassEnabledKey] = d.liquidGlassEnabled
      prefs[FloatingLyricsSyncGlobalGlassKey] = d.syncGlobalLiquidGlass
      prefs[FloatingLyricsGlassVibrancyKey] = d.glassVibrancy
      prefs[FloatingLyricsGlassBlurRadiusKey] = d.glassBlurRadiusDp
      prefs[FloatingLyricsGlassLensHeightKey] = d.glassLensHeight
      prefs[FloatingLyricsGlassLensAmountKey] = d.glassLensAmount
      prefs[FloatingLyricsGlassTintStrengthKey] = d.glassTintStrength
      prefs[FloatingLyricsGlassHighlightKey] = d.glassHighlightIntensity
      prefs[FloatingLyricsGlassChromaticKey] = d.glassChromaticAberration
      prefs[FloatingLyricsGlassDepthKey] = d.glassDepthEffect
      prefs[FloatingLyricsGlassShimmerKey] = d.glassShimmer
    }
  }

  /**
   * Copies all current global Liquid Glass (Beta) parameters directly into Floating Lyrics
   * (preserving exact values — e.g. blur 0 stays 0) and optionally enables live sync.
   */
  suspend fun syncWithEchoLiquidGlass(context: Context, enableLiveSync: Boolean = true) {
    edit(context) { prefs ->
      prefs[FloatingLyricsLiquidGlassEnabledKey] = true
      prefs[FloatingLyricsSyncGlobalGlassKey] = enableLiveSync
      prefs[FloatingLyricsGlassVibrancyKey] =
        (prefs[LiquidGlassVibrancyKey] ?: 1f).coerceIn(0f, 2f)
      prefs[FloatingLyricsGlassBlurRadiusKey] =
        (prefs[LiquidGlassBlurRadiusKey] ?: 8f).coerceIn(0f, 36f)
      prefs[FloatingLyricsGlassLensHeightKey] =
        (prefs[LiquidGlassLensHeightKey] ?: 0.5f).coerceIn(0f, 1f)
      prefs[FloatingLyricsGlassLensAmountKey] =
        (prefs[LiquidGlassLensAmountKey] ?: 0.5f).coerceIn(0f, 1f)
      prefs[FloatingLyricsBgOpacityKey] =
        (prefs[LiquidGlassSurfaceOpacityKey] ?: 0.4f).coerceIn(0f, 1f)
      prefs[FloatingLyricsGlassChromaticKey] =
        prefs[LiquidGlassChromaticAberrationKey] ?: true
      prefs[FloatingLyricsGlassDepthKey] =
        prefs[LiquidGlassDepthEffectKey] ?: true
    }
  }
}
