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
      val fallback =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(fallback) }
    } catch (_: SecurityException) {
      val fallback =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(fallback) }
    }
  }
}
