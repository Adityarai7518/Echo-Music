package echo.music.iad1tya.floatinglyrics

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object FloatingLyricsPermission {

  fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

  fun openOverlayPermissionSettings(context: Context) {
    val pkgUri = Uri.parse("package:${context.packageName}")
    val overlayIntent =
      Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      context.startActivity(overlayIntent)
    } catch (_: ActivityNotFoundException) {
      openAppInfoSettings(context)
    } catch (_: SecurityException) {
      openAppInfoSettings(context)
    }
  }

  /**
   * Opens Echo Music's App Info screen so Android 13+ sideloaded users can tap
   * `⋮ (top-right) -> Allow restricted settings` when Android shows "App was denied access".
   */
  fun openAppInfoSettings(context: Context) {
    val pkgUri = Uri.parse("package:${context.packageName}")
    val infoIntent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(infoIntent) }
  }
}
