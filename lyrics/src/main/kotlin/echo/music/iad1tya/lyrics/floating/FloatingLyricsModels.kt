package echo.music.iad1tya.lyrics.floating

import echo.music.iad1tya.lyrics.WordTimestamp

/**
 * Pure Kotlin configuration and state models for Echo Music Floating Lyrics overlay
 * (works for both normal synced/plain lyrics and active Shadowing Practice sessions).
 */
enum class FloatingLyricsStyle(val label: String, val subtitle: String) {
  FLOATING_CARD("Floating Card", "Translucent rounded card with optional album art"),
  CAPSULE("Top Capsule", "Compact Dynamic-Island-style pill near the top"),
  MINIMAL_TEXT("Minimal Text", "Transparent lyrics floating directly over apps"),
}

enum class FloatingLyricsVisibilityMode(val label: String, val subtitle: String) {
  AUTO_WHEN_MINIMIZED(
    "When minimized",
    "Auto-show over other apps and hide while Echo Music is open",
  ),
  ALWAYS_WHEN_PLAYING(
    "Always while playing",
    "Stay visible even inside Echo Music until turned off",
  ),
  MANUAL_ONLY(
    "Manual toggle only",
    "Show or hide only from notification, Quick Settings, or menu",
  ),
}

enum class FloatingLyricsSecondaryMode(val label: String, val subtitle: String) {
  AUTO(
    "Auto (Smart)",
    "Shadowing meaning when active, else translation, romanization, or next line",
  ),
  TRANSLATION("Translation", "Show translated lyric line underneath when available"),
  ROMANIZATION("Romanization", "Show romanized pronunciation underneath when available"),
  NEXT_LINE("Next line", "Preview the upcoming lyric line"),
  NONE("Single line", "Hide the secondary line"),
}

enum class FloatingLyricsColorMode(val label: String) {
  AUTO_ALBUM_ART("Auto (Album Art)"),
  DARK("Dark"),
  LIGHT("Light"),
  CUSTOM("Custom"),
}

enum class FloatingLyricsAlign(val label: String) {
  LEFT("Left"),
  CENTER("Center"),
  RIGHT("Right"),
}

enum class FloatingLyricsAnchorPreset(val label: String) {
  CUSTOM("Custom (Dragged)"),
  TOP_CENTER("Top Center"),
  TOP_LEFT("Top Left"),
  TOP_RIGHT("Top Right"),
  BOTTOM_CENTER("Bottom Center"),
}

enum class FloatingLyricsDragPhysics(val label: String, val subtitle: String) {
  FLUID_WATER("Fluid Water", "Glossy inertia tilt, soft ripple shimmer & liquid settle"),
  BOUNCY_RUBBER("Bouncy Rubber", "Playful squash-stretch and elastic spring rebound"),
  CRISP("Crisp / Minimal", "Direct tracking with minimal bounce"),
}

data class FloatingLyricsConfig(
  val enabled: Boolean = false,
  val style: FloatingLyricsStyle = FloatingLyricsStyle.FLOATING_CARD,
  val visibilityMode: FloatingLyricsVisibilityMode = FloatingLyricsVisibilityMode.AUTO_WHEN_MINIMIZED,
  val followShadowing: Boolean = true,
  val showShadowingMeaning: Boolean = true,
  val showShadowingPhase: Boolean = true,
  val secondaryMode: FloatingLyricsSecondaryMode = FloatingLyricsSecondaryMode.AUTO,
  val lineCount: Int = 2,
  val autoFetchLyrics: Boolean = true,
  val autoHideWhenPaused: Boolean = true,
  val pausedHideDelaySec: Int = 5,
  val hideWhenNoLyrics: Boolean = false,
  val hideDuringInstrumental: Boolean = false,
  val hideInLandscape: Boolean = false,
  val showTitleFallback: Boolean = true,
  val showAlbumArt: Boolean = true,
  val wordKaraoke: Boolean = true,
  val textSizeSp: Float = 15f,
  val widthPercent: Int = 90,
  val bgOpacity: Float = 0.44f,
  val cornerRadiusDp: Float = 22f,
  val textAlign: FloatingLyricsAlign = FloatingLyricsAlign.CENTER,
  val textShadow: Boolean = true,
  val colorMode: FloatingLyricsColorMode = FloatingLyricsColorMode.AUTO_ALBUM_ART,
  val customTextColor: Int = 0xFFFFFFFF.toInt(),
  val customBgColor: Int = 0xFF141418.toInt(),
  val customAccentColor: Int = 0xFF8AB4F8.toInt(),
  val dragPhysics: FloatingLyricsDragPhysics = FloatingLyricsDragPhysics.FLUID_WATER,
  val snapToEdge: Boolean = false,
  val locked: Boolean = false,
  val showControlsOnTap: Boolean = true,
  val keepInsideScreen: Boolean = true,
  val showNotification: Boolean = true,
  val posX: Int = 0,
  val posY: Int = 160,
  val anchorPreset: FloatingLyricsAnchorPreset = FloatingLyricsAnchorPreset.TOP_CENTER,
  val manualVisible: Boolean = true,
  // Liquid Glass optical settings (reuses Echo Music's AGSL refraction & highlight shaders on API 33+)
  val liquidGlassEnabled: Boolean = true,
  val syncGlobalLiquidGlass: Boolean = false,
  val glassVibrancy: Float = 1f,
  val glassBlurRadiusDp: Float = 6f,
  val glassLensHeight: Float = 0.5f,
  val glassLensAmount: Float = 0.5f,
  val glassTintStrength: Float = 0.48f,
  val glassHighlightIntensity: Float = 0.72f,
  val glassChromaticAberration: Boolean = true,
  val glassDepthEffect: Boolean = true,
  val glassShimmer: Boolean = true,
  // Optional overrides populated live when syncGlobalLiquidGlass is enabled (0 = auto)
  val syncedSurfaceTintColor: Int = 0,
  val syncedTextColor: Int = 0,
) {
  companion object {
    fun <E : Enum<E>> parseEnum(raw: String?, entries: List<E>, default: E): E =
      entries.firstOrNull { it.name == raw } ?: default
  }
}

data class FloatingLyricsContent(
  val primaryText: String,
  val secondaryText: String? = null,
  val extraLinesBefore: List<String> = emptyList(),
  val extraLinesAfter: List<String> = emptyList(),
  val badgeText: String? = null,
  val words: List<WordTimestamp>? = null,
  val karaokePositionSec: Double = 0.0,
  val progressFraction: Float? = null,
  val isShadowing: Boolean = false,
  val isInstrumental: Boolean = false,
  val hasLyrics: Boolean = false,
)

data class FloatingLyricsRenderState(
  val content: FloatingLyricsContent,
  val trackTitle: String,
  val trackArtist: String,
  val isPlaying: Boolean,
  val accentColor: Int,
  val backgroundColor: Int,
  val textColor: Int,
  val secondaryTextColor: Int,
  val config: FloatingLyricsConfig,
)

data class WordKaraokeSpan(
  val highlightedCharCount: Int,
  val activeWordStart: Int,
  val activeWordEnd: Int,
  val activeWordFraction: Float,
)
