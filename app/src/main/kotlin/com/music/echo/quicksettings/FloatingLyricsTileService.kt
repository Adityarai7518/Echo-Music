package echo.music.iad1tya.quicksettings

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import echo.music.iad1tya.R
import echo.music.iad1tya.constants.FloatingLyricsEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsLockedKey
import echo.music.iad1tya.constants.FloatingLyricsManualVisibleKey
import echo.music.iad1tya.floatinglyrics.FloatingLyricsPermission
import echo.music.iad1tya.floatinglyrics.FloatingLyricsPreferences
import echo.music.iad1tya.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Quick Settings tile to toggle Floating Lyrics (or unlock touch pass-through if locked) from
 * anywhere on the phone without opening Echo Music.
 */
class FloatingLyricsTileService : TileService() {

  private var scope: CoroutineScope? = null

  override fun onStartListening() {
    super.onStartListening()
    val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    scope = s
    s.launch { refreshTile() }
  }

  override fun onStopListening() {
    scope?.cancel()
    scope = null
    super.onStopListening()
  }

  override fun onClick() {
    super.onClick()
    val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    s.launch {
      try {
        if (!FloatingLyricsPermission.canDrawOverlays(this@FloatingLyricsTileService)) {
          val intent =
            android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName"),
              )
              .apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi =
              android.app.PendingIntent.getActivity(
                this@FloatingLyricsTileService,
                301,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                  android.app.PendingIntent.FLAG_IMMUTABLE,
              )
            startActivityAndCollapse(pi)
          } else {
            @Suppress("DEPRECATION") startActivityAndCollapse(intent)
          }
          return@launch
        }
        val prefs = dataStore.data.first()
        val enabled = prefs[FloatingLyricsEnabledKey] ?: false
        val locked = prefs[FloatingLyricsLockedKey] ?: false
        when {
          enabled && locked -> {
            FloatingLyricsPreferences.edit(this@FloatingLyricsTileService) {
              it[FloatingLyricsLockedKey] = false
            }
          }
          enabled -> {
            FloatingLyricsPreferences.edit(this@FloatingLyricsTileService) {
              it[FloatingLyricsEnabledKey] = false
            }
          }
          else -> {
            FloatingLyricsPreferences.edit(this@FloatingLyricsTileService) {
              it[FloatingLyricsEnabledKey] = true
              it[FloatingLyricsManualVisibleKey] = true
            }
          }
        }
        refreshTile()
      } finally {
        s.cancel()
      }
    }
  }

  private suspend fun refreshTile() {
    val tile = qsTile ?: return
    val hasPermission = FloatingLyricsPermission.canDrawOverlays(this)
    val prefs = dataStore.data.first()
    val enabled = prefs[FloatingLyricsEnabledKey] ?: false
    val locked = prefs[FloatingLyricsLockedKey] ?: false

    tile.icon = Icon.createWithResource(this, R.drawable.ic_widget_lyrics_pill)
    tile.label = getString(R.string.floating_lyrics)
    tile.state =
      when {
        !hasPermission -> Tile.STATE_INACTIVE
        enabled -> Tile.STATE_ACTIVE
        else -> Tile.STATE_INACTIVE
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.subtitle =
        when {
          !hasPermission -> "Grant overlay"
          enabled && locked -> "Locked (tap to unlock)"
          enabled -> "On"
          else -> "Off"
        }
    }
    tile.updateTile()
  }
}
