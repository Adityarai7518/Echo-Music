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
import echo.music.iad1tya.constants.FloatingLyricsEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsFollowShadowingKey
import echo.music.iad1tya.constants.FloatingLyricsHideInstrumentalKey
import echo.music.iad1tya.constants.FloatingLyricsHideLandscapeKey
import echo.music.iad1tya.constants.FloatingLyricsHideNoLyricsKey
import echo.music.iad1tya.constants.FloatingLyricsKeepInsideScreenKey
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
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAlign
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAnchorPreset
import echo.music.iad1tya.lyrics.floating.FloatingLyricsColorMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsConfig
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
    )
  }

  suspend fun edit(context: Context, transform: (MutablePreferences) -> Unit) {
    context.applicationContext.dataStore.edit(transform)
  }
}
