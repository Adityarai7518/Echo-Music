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
import echo.music.iad1tya.constants.FloatingLyricsGlassShimmerKey
import echo.music.iad1tya.constants.FloatingLyricsGlassTintStrengthKey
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
import echo.music.iad1tya.constants.FloatingLyricsTextAlignKey
import echo.music.iad1tya.constants.FloatingLyricsTextShadowKey
import echo.music.iad1tya.constants.FloatingLyricsTextSizeSpKey
import echo.music.iad1tya.constants.FloatingLyricsVisibilityModeKey
import echo.music.iad1tya.constants.FloatingLyricsWidthPercentKey
import echo.music.iad1tya.constants.FloatingLyricsWordKaraokeKey
import echo.music.iad1tya.constants.LiquidGlassBlurRadiusKey
import echo.music.iad1tya.constants.LiquidGlassChromaticAberrationKey
import echo.music.iad1tya.constants.LiquidGlassDepthEffectKey
import echo.music.iad1tya.constants.LiquidGlassSurfaceOpacityKey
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
      bgOpacity = (prefs[FloatingLyricsBgOpacityKey] ?: default.bgOpacity).coerceIn(0f, 1f),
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
      glassBlurRadiusDp =
        (prefs[FloatingLyricsGlassBlurRadiusKey] ?: default.glassBlurRadiusDp).coerceIn(0f, 36f),
      glassTintStrength =
        (prefs[FloatingLyricsGlassTintStrengthKey] ?: default.glassTintStrength).coerceIn(0f, 1f),
      glassHighlightIntensity =
        (prefs[FloatingLyricsGlassHighlightKey] ?: default.glassHighlightIntensity).coerceIn(0f, 1f),
      glassChromaticAberration =
        prefs[FloatingLyricsGlassChromaticKey] ?: default.glassChromaticAberration,
      glassDepthEffect = prefs[FloatingLyricsGlassDepthKey] ?: default.glassDepthEffect,
      glassShimmer = prefs[FloatingLyricsGlassShimmerKey] ?: default.glassShimmer,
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
      prefs[FloatingLyricsGlassBlurRadiusKey] = d.glassBlurRadiusDp
      prefs[FloatingLyricsGlassTintStrengthKey] = d.glassTintStrength
      prefs[FloatingLyricsGlassHighlightKey] = d.glassHighlightIntensity
      prefs[FloatingLyricsGlassChromaticKey] = d.glassChromaticAberration
      prefs[FloatingLyricsGlassDepthKey] = d.glassDepthEffect
      prefs[FloatingLyricsGlassShimmerKey] = d.glassShimmer
    }
  }

  suspend fun syncWithEchoLiquidGlass(context: Context) {
    edit(context) { prefs ->
      prefs[FloatingLyricsLiquidGlassEnabledKey] = true
      prefs[FloatingLyricsGlassBlurRadiusKey] =
        ((prefs[LiquidGlassBlurRadiusKey] ?: 8f) * 2f).coerceIn(4f, 36f)
      prefs[FloatingLyricsBgOpacityKey] =
        (prefs[LiquidGlassSurfaceOpacityKey] ?: 0.4f).coerceIn(0.18f, 0.9f)
      prefs[FloatingLyricsGlassChromaticKey] = prefs[LiquidGlassChromaticAberrationKey] ?: true
      prefs[FloatingLyricsGlassDepthKey] = prefs[LiquidGlassDepthEffectKey] ?: true
    }
  }
}
