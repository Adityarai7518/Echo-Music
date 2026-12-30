package echo.music.iad1tya.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WidthNormal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.R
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
import echo.music.iad1tya.floatinglyrics.FloatingLyricsManager
import echo.music.iad1tya.floatinglyrics.FloatingLyricsPermission
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAlign
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAnchorPreset
import echo.music.iad1tya.lyrics.floating.FloatingLyricsColorMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsConfig
import echo.music.iad1tya.lyrics.floating.FloatingLyricsSecondaryMode
import echo.music.iad1tya.lyrics.floating.FloatingLyricsStyle
import echo.music.iad1tya.lyrics.floating.FloatingLyricsVisibilityMode
import echo.music.iad1tya.ui.component.EchoSwitch
import echo.music.iad1tya.ui.component.EnumDialog
import echo.music.iad1tya.ui.component.Material3SettingsGroup
import echo.music.iad1tya.ui.component.Material3SettingsItem
import echo.music.iad1tya.utils.rememberPreference
import kotlin.math.roundToInt

private val TEXT_COLOR_PRESETS =
  listOf(0xFFFFFFFF.toInt(), 0xFFFFF3C4.toInt(), 0xFFA5D8FF.toInt(), 0xFFC3FAE8.toInt(), 0xFF16161C.toInt())

private val BG_COLOR_PRESETS =
  listOf(0xFF141418.toInt(), 0xFF000000.toInt(), 0xFF1A2233.toInt(), 0xFF2B192E.toInt(), 0xFFF6F6F9.toInt())

private val ACCENT_COLOR_PRESETS =
  listOf(0xFF8AB4F8.toInt(), 0xFF4ADE80.toInt(), 0xFFFACC15.toInt(), 0xFFF472B6.toInt(), 0xFFFB923C.toInt())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingLyricsSettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scrollState = rememberScrollState()

  var hasOverlayPermission by remember { mutableStateOf(FloatingLyricsPermission.canDrawOverlays(context)) }
  val isOverlayVisible by FloatingLyricsManager.isOverlayVisible.collectAsState()

  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasOverlayPermission = FloatingLyricsPermission.canDrawOverlays(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  var enabled by rememberPreference(FloatingLyricsEnabledKey, false)
  var styleRaw by rememberPreference(FloatingLyricsStyleKey, FloatingLyricsStyle.FLOATING_CARD.name)
  var visibilityRaw by rememberPreference(FloatingLyricsVisibilityModeKey, FloatingLyricsVisibilityMode.AUTO_WHEN_MINIMIZED.name)
  var followShadowing by rememberPreference(FloatingLyricsFollowShadowingKey, true)
  var showShadowingMeaning by rememberPreference(FloatingLyricsShowShadowingMeaningKey, true)
  var showShadowingPhase by rememberPreference(FloatingLyricsShowShadowingPhaseKey, true)
  var secondaryRaw by rememberPreference(FloatingLyricsSecondaryModeKey, FloatingLyricsSecondaryMode.AUTO.name)
  var autoFetch by rememberPreference(FloatingLyricsAutoFetchKey, true)
  var autoHidePaused by rememberPreference(FloatingLyricsAutoHidePausedKey, true)
  var pausedDelaySec by rememberPreference(FloatingLyricsPausedHideDelaySecKey, 5)
  var hideNoLyrics by rememberPreference(FloatingLyricsHideNoLyricsKey, false)
  var hideInstrumental by rememberPreference(FloatingLyricsHideInstrumentalKey, false)
  var hideLandscape by rememberPreference(FloatingLyricsHideLandscapeKey, false)
  var showTitleFallback by rememberPreference(FloatingLyricsShowTitleFallbackKey, true)
  var showAlbumArt by rememberPreference(FloatingLyricsShowAlbumArtKey, true)
  var wordKaraoke by rememberPreference(FloatingLyricsWordKaraokeKey, true)
  var textSizeSp by rememberPreference(FloatingLyricsTextSizeSpKey, 15f)
  var widthPercent by rememberPreference(FloatingLyricsWidthPercentKey, 90)
  var bgOpacity by rememberPreference(FloatingLyricsBgOpacityKey, 0.82f)
  var cornerRadiusDp by rememberPreference(FloatingLyricsCornerRadiusDpKey, 18f)
  var textAlignRaw by rememberPreference(FloatingLyricsTextAlignKey, FloatingLyricsAlign.CENTER.name)
  var textShadow by rememberPreference(FloatingLyricsTextShadowKey, true)
  var colorModeRaw by rememberPreference(FloatingLyricsColorModeKey, FloatingLyricsColorMode.AUTO_ALBUM_ART.name)
  var customTextColor by rememberPreference(FloatingLyricsCustomTextColorKey, 0xFFFFFFFF.toInt())
  var customBgColor by rememberPreference(FloatingLyricsCustomBgColorKey, 0xFF141418.toInt())
  var customAccentColor by rememberPreference(FloatingLyricsCustomAccentColorKey, 0xFF8AB4F8.toInt())
  var snapToEdge by rememberPreference(FloatingLyricsSnapToEdgeKey, false)
  var locked by rememberPreference(FloatingLyricsLockedKey, false)
  var showControlsOnTap by rememberPreference(FloatingLyricsShowControlsOnTapKey, true)
  var keepInsideScreen by rememberPreference(FloatingLyricsKeepInsideScreenKey, true)
  var showNotification by rememberPreference(FloatingLyricsShowNotificationKey, true)
  var anchorPresetRaw by rememberPreference(FloatingLyricsAnchorPresetKey, FloatingLyricsAnchorPreset.TOP_CENTER.name)
  var manualVisible by rememberPreference(FloatingLyricsManualVisibleKey, true)

  val style = FloatingLyricsConfig.parseEnum(styleRaw, FloatingLyricsStyle.entries, FloatingLyricsStyle.FLOATING_CARD)
  val visibilityMode = FloatingLyricsConfig.parseEnum(visibilityRaw, FloatingLyricsVisibilityMode.entries, FloatingLyricsVisibilityMode.AUTO_WHEN_MINIMIZED)
  val secondaryMode = FloatingLyricsConfig.parseEnum(secondaryRaw, FloatingLyricsSecondaryMode.entries, FloatingLyricsSecondaryMode.AUTO)
  val textAlign = FloatingLyricsConfig.parseEnum(textAlignRaw, FloatingLyricsAlign.entries, FloatingLyricsAlign.CENTER)
  val colorMode = FloatingLyricsConfig.parseEnum(colorModeRaw, FloatingLyricsColorMode.entries, FloatingLyricsColorMode.AUTO_ALBUM_ART)
  val anchorPreset = FloatingLyricsConfig.parseEnum(anchorPresetRaw, FloatingLyricsAnchorPreset.entries, FloatingLyricsAnchorPreset.TOP_CENTER)

  var showStyleDialog by rememberSaveable { mutableStateOf(false) }
  var showVisibilityDialog by rememberSaveable { mutableStateOf(false) }
  var showSecondaryDialog by rememberSaveable { mutableStateOf(false) }
  var showAlignDialog by rememberSaveable { mutableStateOf(false) }
  var showColorModeDialog by rememberSaveable { mutableStateOf(false) }
  var showAnchorDialog by rememberSaveable { mutableStateOf(false) }

  if (showStyleDialog) {
    EnumDialog(
      onDismiss = { showStyleDialog = false },
      onSelect = {
        styleRaw = it.name
        showStyleDialog = false
      },
      title = "Overlay style",
      current = style,
      values = FloatingLyricsStyle.entries,
      valueText = { it.label },
    )
  }

  if (showVisibilityDialog) {
    EnumDialog(
      onDismiss = { showVisibilityDialog = false },
      onSelect = {
        visibilityRaw = it.name
        if (it == FloatingLyricsVisibilityMode.MANUAL_ONLY && !manualVisible) {
          manualVisible = true
        }
        showVisibilityDialog = false
      },
      title = "When to show",
      current = visibilityMode,
      values = FloatingLyricsVisibilityMode.entries,
      valueText = { it.label },
    )
  }

  if (showSecondaryDialog) {
    EnumDialog(
      onDismiss = { showSecondaryDialog = false },
      onSelect = {
        secondaryRaw = it.name
        showSecondaryDialog = false
      },
      title = "Secondary line",
      current = secondaryMode,
      values = FloatingLyricsSecondaryMode.entries,
      valueText = { it.label },
    )
  }

  if (showAlignDialog) {
    EnumDialog(
      onDismiss = { showAlignDialog = false },
      onSelect = {
        textAlignRaw = it.name
        showAlignDialog = false
      },
      title = "Text alignment",
      current = textAlign,
      values = FloatingLyricsAlign.entries,
      valueText = { it.label },
    )
  }

  if (showColorModeDialog) {
    EnumDialog(
      onDismiss = { showColorModeDialog = false },
      onSelect = {
        colorModeRaw = it.name
        showColorModeDialog = false
      },
      title = "Color theme",
      current = colorMode,
      values = FloatingLyricsColorMode.entries,
      valueText = { it.label },
    )
  }

  if (showAnchorDialog) {
    EnumDialog(
      onDismiss = { showAnchorDialog = false },
      onSelect = {
        anchorPresetRaw = it.name
        showAnchorDialog = false
      },
      title = "Position preset",
      current = anchorPreset,
      values = FloatingLyricsAnchorPreset.entries,
      valueText = { it.label },
    )
  }

  Column(
    modifier =
      Modifier.windowInsetsPadding(
          LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        )
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp),
  ) {
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
      ),
    )
    Spacer(Modifier.height(64.dp))

    // Live interactive preview
    FloatingLyricsPreviewCard(
      style = style,
      secondaryMode = secondaryMode,
      followShadowing = followShadowing,
      showShadowingMeaning = showShadowingMeaning,
      showShadowingPhase = showShadowingPhase,
      showAlbumArt = showAlbumArt,
      wordKaraoke = wordKaraoke,
      textSizeSp = textSizeSp,
      bgOpacity = bgOpacity,
      cornerRadiusDp = cornerRadiusDp,
      textAlign = textAlign,
      textShadow = textShadow,
      colorMode = colorMode,
      customTextColor = Color(customTextColor),
      customBgColor = Color(customBgColor),
      customAccentColor = Color(customAccentColor),
    )

    Spacer(Modifier.height(12.dp))

    // Overlay Permission Banner
    if (!hasOverlayPermission) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = stringResource(R.string.floating_lyrics_permission_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.floating_lyrics_permission_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
          )
          Spacer(Modifier.height(10.dp))
          Button(onClick = { FloatingLyricsPermission.openOverlayPermissionSettings(context) }) {
            Text(stringResource(R.string.floating_lyrics_grant_permission))
          }
        }
      }
    }

    // Master switch + quick actions
    Material3SettingsGroup(
      title = "Control",
      items =
        listOf(
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null) },
            title = { Text("Enable Floating Lyrics") },
            description = {
              Text(
                when {
                  !hasOverlayPermission -> "Grant overlay permission above to turn on"
                  enabled && isOverlayVisible -> "Currently visible on screen"
                  enabled -> visibilityMode.label
                  else -> "Off"
                },
              )
            },
            trailingContent = {
              EchoSwitch(
                checked = enabled,
                onCheckedChange = { checked ->
                  if (checked && !hasOverlayPermission) {
                    FloatingLyricsPermission.openOverlayPermissionSettings(context)
                    return@EchoSwitch
                  }
                  enabled = checked
                  if (checked) manualVisible = true
                },
              )
            },
            onClick = {
              val next = !enabled
              if (next && !hasOverlayPermission) {
                FloatingLyricsPermission.openOverlayPermissionSettings(context)
                return@Material3SettingsItem
              }
              enabled = next
              if (next) manualVisible = true
            },
          ),
          Material3SettingsItem(
            customIcon = {
              Icon(
                if (manualVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = null,
              )
            },
            title = { Text(if (manualVisible) "Hide overlay now" else "Show overlay now") },
            description = { Text("Quick manual visibility toggle (same as notification action)") },
            onClick = { manualVisible = !manualVisible },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
            title = { Text("Reset overlay position") },
            description = { Text("Snap back to Top Center default position") },
            onClick = {
              FloatingLyricsManager.resetPosition(context)
              anchorPresetRaw = FloatingLyricsAnchorPreset.TOP_CENTER.name
              Toast.makeText(context, "Overlay position reset", Toast.LENGTH_SHORT).show()
            },
          ),
        ),
    )

    Spacer(Modifier.height(12.dp))

    // Display & Style
    Material3SettingsGroup(
      title = "Display & Style",
      items =
        listOf(
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
            title = { Text("Overlay style") },
            description = { Text("${style.label} — ${style.subtitle}") },
            onClick = { showStyleDialog = true },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.OpenWith, contentDescription = null) },
            title = { Text("Position preset") },
            description = { Text(anchorPreset.label) },
            onClick = { showAnchorDialog = true },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Subtitles, contentDescription = null) },
            title = { Text("Secondary line") },
            description = { Text("${secondaryMode.label} — ${secondaryMode.subtitle}") },
            onClick = { showSecondaryDialog = true },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
            title = { Text("Show album art") },
            description = { Text("Display rounded track artwork beside lyrics (Card & Capsule)") },
            trailingContent = {
              EchoSwitch(checked = showAlbumArt, onCheckedChange = { showAlbumArt = it })
            },
            onClick = { showAlbumArt = !showAlbumArt },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
            title = { Text("Word-by-word karaoke highlight") },
            description = { Text("Progressively accent words when word-synced lyrics are available") },
            trailingContent = {
              EchoSwitch(checked = wordKaraoke, onCheckedChange = { wordKaraoke = it })
            },
            onClick = { wordKaraoke = !wordKaraoke },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Subtitles, contentDescription = null) },
            title = { Text("Show song title when no lyrics") },
            description = { Text("Show track title & artist during intros or when lyrics are unavailable") },
            trailingContent = {
              EchoSwitch(checked = showTitleFallback, onCheckedChange = { showTitleFallback = it })
            },
            onClick = { showTitleFallback = !showTitleFallback },
          ),
        ),
    )

    Spacer(Modifier.height(12.dp))

    // Behavior & Visibility
    Material3SettingsGroup(
      title = "When to Show",
      items =
        listOf(
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
            title = { Text("Visibility behavior") },
            description = { Text("${visibilityMode.label} — ${visibilityMode.subtitle}") },
            onClick = { showVisibilityDialog = true },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
            title = { Text("Auto-hide when paused") },
            description = {
              Text(
                if (autoHidePaused) "Hide after ${pausedDelaySec}s of pause"
                else "Keep visible while paused",
              )
            },
            trailingContent = {
              EchoSwitch(checked = autoHidePaused, onCheckedChange = { autoHidePaused = it })
            },
            onClick = { autoHidePaused = !autoHidePaused },
          ),
          Material3SettingsItem(
            title = { Text("Pause hide delay") },
            description = {
              FloatingIntSlider(
                value = pausedDelaySec,
                range = 0..30,
                suffix = "s",
                enabled = autoHidePaused,
                onCommit = { pausedDelaySec = it },
              )
            },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
            title = { Text("Hide when no lyrics found") },
            trailingContent = {
              EchoSwitch(checked = hideNoLyrics, onCheckedChange = { hideNoLyrics = it })
            },
            onClick = { hideNoLyrics = !hideNoLyrics },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
            title = { Text("Hide during instrumental breaks") },
            trailingContent = {
              EchoSwitch(checked = hideInstrumental, onCheckedChange = { hideInstrumental = it })
            },
            onClick = { hideInstrumental = !hideInstrumental },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.ScreenRotation, contentDescription = null) },
            title = { Text("Hide in landscape mode") },
            description = { Text("Keep full-screen videos & games clear when rotated") },
            trailingContent = {
              EchoSwitch(checked = hideLandscape, onCheckedChange = { hideLandscape = it })
            },
            onClick = { hideLandscape = !hideLandscape },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
            title = { Text("Auto-fetch missing lyrics") },
            description = { Text("Fetch lyrics automatically while Floating Lyrics is on (respects Data Saver)") },
            trailingContent = {
              EchoSwitch(checked = autoFetch, onCheckedChange = { autoFetch = it })
            },
            onClick = { autoFetch = !autoFetch },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
            title = { Text("Ongoing control notification") },
            description = { Text("Quick Lock/Unlock, Show/Hide & Off actions (recommended for unlocking pass-through)") },
            trailingContent = {
              EchoSwitch(checked = showNotification, onCheckedChange = { showNotification = it })
            },
            onClick = { showNotification = !showNotification },
          ),
        ),
    )

    Spacer(Modifier.height(12.dp))

    // Shadowing integration
    Material3SettingsGroup(
      title = "Shadowing Integration",
      items =
        listOf(
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
            title = { Text("Follow active Shadowing session") },
            description = { Text("Display the active sentence instead of normal song timeline while shadowing") },
            trailingContent = {
              EchoSwitch(checked = followShadowing, onCheckedChange = { followShadowing = it })
            },
            onClick = { followShadowing = !followShadowing },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Subtitles, contentDescription = null) },
            title = { Text("Show Shadowing meaning & tip") },
            description = { Text("Show plain-English meaning or listening tip on the secondary line") },
            trailingContent = {
              EchoSwitch(
                checked = showShadowingMeaning,
                onCheckedChange = { showShadowingMeaning = it },
              )
            },
            onClick = { showShadowingMeaning = !showShadowingMeaning },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
            title = { Text("Show Shadowing phase badge") },
            description = { Text("Show compact pill like LISTEN 1x, MEANING, SPEAK, or SLOW 0.85x") },
            trailingContent = {
              EchoSwitch(checked = showShadowingPhase, onCheckedChange = { showShadowingPhase = it })
            },
            onClick = { showShadowingPhase = !showShadowingPhase },
          ),
        ),
    )

    Spacer(Modifier.height(12.dp))

    // Appearance & Layout
    Material3SettingsGroup(
      title = "Appearance & Layout",
      items =
        buildList {
          add(
            Material3SettingsItem(
              customIcon = { Icon(Icons.Rounded.FormatSize, contentDescription = null) },
              title = { Text("Text size") },
              description = {
                FloatingFloatSlider(
                  value = textSizeSp,
                  range = 11f..26f,
                  step = 0.5f,
                  label = { "${((it * 2f).roundToInt() / 2f)} sp" },
                  onCommit = { textSizeSp = it },
                )
              },
            ),
          )
          add(
            Material3SettingsItem(
              customIcon = { Icon(Icons.Rounded.WidthNormal, contentDescription = null) },
              title = { Text("Overlay width") },
              description = {
                FloatingIntSlider(
                  value = widthPercent,
                  range = 45..100,
                  suffix = "%",
                  onCommit = { widthPercent = it },
                )
              },
            ),
          )
          add(
            Material3SettingsItem(
              customIcon = { Icon(Icons.Rounded.Opacity, contentDescription = null) },
              title = { Text("Background opacity") },
              description = {
                FloatingIntSlider(
                  value = (bgOpacity * 100f).roundToInt(),
                  range = 0..100,
                  suffix = "%",
                  onCommit = { bgOpacity = it / 100f },
                )
              },
            ),
          )
          add(
            Material3SettingsItem(
              customIcon = { Icon(Icons.Rounded.RoundedCorner, contentDescription = null) },
              title = { Text("Corner radius") },
              description = {
                FloatingIntSlider(
                  value = cornerRadiusDp.roundToInt(),
                  range = 0..32,
                  suffix = " dp",
                  onCommit = { cornerRadiusDp = it.toFloat() },
                )
              },
            ),
          )
          add(
            Material3SettingsItem(
              customIcon = { Icon(Icons.Rounded.FormatAlignCenter, contentDescription = null) },
              title = { Text("Text alignment") },
              description = { Text(textAlign.label) },
              onClick = { showAlignDialog = true },
            ),
          )
          add(
            Material3SettingsItem(
              title = { Text("Text shadow / outline") },
              description = { Text("Improves legibility on translucent or minimal overlays") },
              trailingContent = {
                EchoSwitch(checked = textShadow, onCheckedChange = { textShadow = it })
              },
              onClick = { textShadow = !textShadow },
            ),
          )
          add(
            Material3SettingsItem(
              customIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
              title = { Text("Color theme") },
              description = { Text(colorMode.label) },
              onClick = { showColorModeDialog = true },
            ),
          )
          if (colorMode == FloatingLyricsColorMode.CUSTOM) {
            add(
              Material3SettingsItem(
                title = { Text("Text color") },
                description = {
                  ColorSwatchRow(
                    colors = TEXT_COLOR_PRESETS,
                    selected = customTextColor,
                    onSelect = { customTextColor = it },
                  )
                },
              ),
            )
            add(
              Material3SettingsItem(
                title = { Text("Background color") },
                description = {
                  ColorSwatchRow(
                    colors = BG_COLOR_PRESETS,
                    selected = customBgColor,
                    onSelect = { customBgColor = it },
                  )
                },
              ),
            )
            add(
              Material3SettingsItem(
                title = { Text("Accent / Karaoke color") },
                description = {
                  ColorSwatchRow(
                    colors = ACCENT_COLOR_PRESETS,
                    selected = customAccentColor,
                    onSelect = { customAccentColor = it },
                  )
                },
              ),
            )
          }
        },
    )

    Spacer(Modifier.height(12.dp))

    // Interaction
    Material3SettingsGroup(
      title = "Interaction",
      items =
        listOf(
          Material3SettingsItem(
            customIcon = {
              Icon(
                if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
              )
            },
            title = { Text("Touch pass-through lock") },
            description = {
              Text(
                if (locked) "Locked — taps pass straight through to apps below. Unlock here, via notification, or Quick Settings tile."
                else "Unlocked — drag to move, tap to show quick controls",
              )
            },
            trailingContent = {
              EchoSwitch(checked = locked, onCheckedChange = { locked = it })
            },
            onClick = { locked = !locked },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null) },
            title = { Text("Compact controls on tap") },
            description = { Text("Show Play/Pause, Prev/Next, Lock, Open App & Hide when tapped") },
            trailingContent = {
              EchoSwitch(checked = showControlsOnTap, onCheckedChange = { showControlsOnTap = it })
            },
            onClick = { showControlsOnTap = !showControlsOnTap },
          ),
          Material3SettingsItem(
            customIcon = { Icon(Icons.Rounded.OpenWith, contentDescription = null) },
            title = { Text("Snap to edge after dragging") },
            description = { Text("Align neatly to the left, center, or right after releasing") },
            trailingContent = {
              EchoSwitch(checked = snapToEdge, onCheckedChange = { snapToEdge = it })
            },
            onClick = { snapToEdge = !snapToEdge },
          ),
          Material3SettingsItem(
            title = { Text("Keep inside screen bounds") },
            description = { Text("Prevent dragging off the visible screen edges") },
            trailingContent = {
              EchoSwitch(checked = keepInsideScreen, onCheckedChange = { keepInsideScreen = it })
            },
            onClick = { keepInsideScreen = !keepInsideScreen },
          ),
        ),
    )

    Spacer(Modifier.height(12.dp))

    // Tip card about Quick Settings tile
    Surface(
      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Rounded.PictureInPictureAlt,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text = "Tip: Add the \"Floating Lyrics\" tile to Android Quick Settings to toggle lyrics or unlock touch pass-through from any app.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }

    Spacer(Modifier.height(28.dp))
  }

  TopAppBar(
    title = { Text(stringResource(R.string.floating_lyrics)) },
    navigationIcon = {
      IconButton(onClick = navController::navigateUp) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
      }
    },
    scrollBehavior = scrollBehavior,
  )
}

@Composable
private fun FloatingLyricsPreviewCard(
  style: FloatingLyricsStyle,
  secondaryMode: FloatingLyricsSecondaryMode,
  followShadowing: Boolean,
  showShadowingMeaning: Boolean,
  showShadowingPhase: Boolean,
  showAlbumArt: Boolean,
  wordKaraoke: Boolean,
  textSizeSp: Float,
  bgOpacity: Float,
  cornerRadiusDp: Float,
  textAlign: FloatingLyricsAlign,
  textShadow: Boolean,
  colorMode: FloatingLyricsColorMode,
  customTextColor: Color,
  customBgColor: Color,
  customAccentColor: Color,
) {
  val isMinimal = style == FloatingLyricsStyle.MINIMAL_TEXT
  val isCapsule = style == FloatingLyricsStyle.CAPSULE

  val baseBg =
    when (colorMode) {
      FloatingLyricsColorMode.LIGHT -> Color(0xFFF6F6F9)
      FloatingLyricsColorMode.DARK -> Color(0xFF121216)
      FloatingLyricsColorMode.CUSTOM -> customBgColor
      FloatingLyricsColorMode.AUTO_ALBUM_ART -> Color(0xFF1E2238)
    }
  val textColor =
    when (colorMode) {
      FloatingLyricsColorMode.LIGHT -> Color(0xFF16161C)
      FloatingLyricsColorMode.CUSTOM -> customTextColor
      else -> Color.White
    }
  val accentColor =
    when (colorMode) {
      FloatingLyricsColorMode.LIGHT -> Color(0xFF1A73E8)
      FloatingLyricsColorMode.CUSTOM -> customAccentColor
      else -> Color(0xFF8AB4F8)
    }

  val shape = RoundedCornerShape(if (isCapsule) 28.dp else cornerRadiusDp.dp)
  val alignment =
    when (textAlign) {
      FloatingLyricsAlign.LEFT -> Alignment.Start
      FloatingLyricsAlign.CENTER -> Alignment.CenterHorizontally
      FloatingLyricsAlign.RIGHT -> Alignment.End
    }
  val composeAlign =
    when (textAlign) {
      FloatingLyricsAlign.LEFT -> TextAlign.Start
      FloatingLyricsAlign.CENTER -> TextAlign.Center
      FloatingLyricsAlign.RIGHT -> TextAlign.End
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFF283048), Color(0xFF47576C), Color(0xFF1F2430)),
          ),
        )
        .padding(horizontal = 16.dp, vertical = 22.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .then(
            if (isMinimal) Modifier
            else
              Modifier.clip(shape)
                .background(baseBg.copy(alpha = bgOpacity))
                .border(1.dp, textColor.copy(alpha = 0.14f), shape)
                .padding(horizontal = if (isCapsule) 14.dp else 12.dp, vertical = if (isCapsule) 8.dp else 10.dp),
          ),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showAlbumArt && !isMinimal) {
          Box(
            modifier =
              Modifier.size(if (isCapsule) 28.dp else 36.dp)
                .clip(if (isCapsule) CircleShape else RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(accentColor, baseBg))),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.GraphicEq,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = alignment) {
          if (followShadowing && showShadowingPhase) {
            Surface(
              color = accentColor.copy(alpha = 0.18f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = "SLOW 0.85x",
                color = accentColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              )
            }
            Spacer(Modifier.height(2.dp))
          }
          val shadow =
            if (textShadow || isMinimal) Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 1.5f), blurRadius = if (isMinimal) 8f else 4f)
            else null
          Text(
            text = if (wordKaraoke) "Hold on to the night" else "Hold on to the night",
            color = if (wordKaraoke) accentColor else textColor,
            fontSize = (if (isCapsule) (textSizeSp - 1.5f).coerceAtLeast(11f) else textSizeSp).sp,
            fontWeight = FontWeight.Bold,
            textAlign = composeAlign,
            maxLines = if (isCapsule) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(shadow = shadow),
          )
          val secondarySample =
            when {
              secondaryMode == FloatingLyricsSecondaryMode.NONE -> null
              followShadowing && showShadowingMeaning -> "Stay hopeful through the hard times"
              secondaryMode == FloatingLyricsSecondaryMode.TRANSLATION -> "Translated line preview"
              secondaryMode == FloatingLyricsSecondaryMode.ROMANIZATION -> "Pronunciation preview"
              else -> "Next synced lyric line preview"
            }
          if (secondarySample != null) {
            Spacer(Modifier.height(2.dp))
            Text(
              text = secondarySample,
              color = textColor.copy(alpha = 0.78f),
              fontSize = (textSizeSp - 2.5f).coerceAtLeast(10f).sp,
              textAlign = composeAlign,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
            )
          }
        }
      }
      if (followShadowing && !isMinimal) {
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = { 0.62f },
          color = accentColor,
          trackColor = textColor.copy(alpha = 0.18f),
          modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
        )
      }
    }
  }
}

@Composable
private fun ColorSwatchRow(
  colors: List<Int>,
  selected: Int,
  onSelect: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    colors.forEach { argb ->
      val isSelected = argb == selected
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(
              width = if (isSelected) 2.5.dp else 1.dp,
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
              shape = CircleShape,
            )
            .clickable { onSelect(argb) },
        contentAlignment = Alignment.Center,
      ) {
        if (isSelected) {
          val iconTint = if (Color(argb).red + Color(argb).green + Color(argb).blue > 1.8f) Color.Black else Color.White
          Icon(Icons.Rounded.Check, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Composable
private fun FloatingFloatSlider(
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  step: Float,
  label: (Float) -> String,
  onCommit: (Float) -> Unit,
) {
  var pos by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Slider(
      value = pos,
      onValueChange = { raw ->
        pos = ((raw / step).roundToInt() * step).coerceIn(range.start, range.endInclusive)
      },
      onValueChangeFinished = { onCommit(pos) },
      valueRange = range,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = label(pos),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.width(52.dp),
    )
  }
}

@Composable
private fun FloatingIntSlider(
  value: Int,
  range: IntRange,
  suffix: String,
  enabled: Boolean = true,
  onCommit: (Int) -> Unit,
) {
  var pos by remember(value) { mutableFloatStateOf(value.coerceIn(range.first, range.last).toFloat()) }
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Slider(
      value = pos,
      onValueChange = { raw -> pos = raw.roundToInt().coerceIn(range.first, range.last).toFloat() },
      onValueChangeFinished = { onCommit(pos.roundToInt()) },
      enabled = enabled,
      valueRange = range.first.toFloat()..range.last.toFloat(),
      modifier = Modifier.weight(1f),
    )
    Text(
      text = "${pos.roundToInt()}$suffix",
      style = MaterialTheme.typography.labelMedium,
      color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(48.dp),
    )
  }
}
