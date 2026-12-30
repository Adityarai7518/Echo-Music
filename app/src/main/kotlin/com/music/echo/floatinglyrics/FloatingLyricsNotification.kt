package echo.music.iad1tya.floatinglyrics

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import echo.music.iad1tya.MainActivity
import echo.music.iad1tya.R
import echo.music.iad1tya.constants.FloatingLyricsEnabledKey
import echo.music.iad1tya.constants.FloatingLyricsLockedKey
import echo.music.iad1tya.constants.FloatingLyricsManualVisibleKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Silent ongoing control notification for Floating Lyrics. Crucially provides an always-reachable
 * Unlock action whenever touch pass-through lock (`FLAG_NOT_TOUCHABLE`) is enabled.
 */
object FloatingLyricsNotification {
  const val CHANNEL_ID = "floating_lyrics_channel"
  const val NOTIFICATION_ID = 9412

  const val ACTION_TOGGLE_LOCK = "echo.music.iad1tya.floatinglyrics.TOGGLE_LOCK"
  const val ACTION_TOGGLE_VISIBLE = "echo.music.iad1tya.floatinglyrics.TOGGLE_VISIBLE"
  const val ACTION_DISABLE = "echo.music.iad1tya.floatinglyrics.DISABLE"

  private fun ensureChannel(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    if (nm.getNotificationChannel(CHANNEL_ID) == null) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.floating_lyrics_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = context.getString(R.string.floating_lyrics_channel_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
          }
      nm.createNotificationChannel(channel)
    }
  }

  private fun canPost(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

  fun showOrUpdate(
    context: Context,
    locked: Boolean,
    visible: Boolean,
    trackTitle: String,
    isShadowing: Boolean,
  ) {
    if (!canPost(context)) return
    ensureChannel(context)
    val nm = context.getSystemService(NotificationManager::class.java) ?: return

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        context,
        101,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    fun actionPi(action: String, reqCode: Int): PendingIntent =
      PendingIntent.getBroadcast(
        context,
        reqCode,
        Intent(context, FloatingLyricsActionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val statusText =
      buildString {
        if (isShadowing) append("Shadowing • ")
        when {
          !visible -> append("Hidden")
          locked -> append("Touch pass-through locked")
          else -> append("Showing on screen")
        }
        if (trackTitle.isNotBlank()) {
          append(" • ")
          append(trackTitle)
        }
      }

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_widget_lyrics_pill)
        .setContentTitle(context.getString(R.string.floating_lyrics))
        .setContentText(statusText)
        .setContentIntent(openPendingIntent)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .addAction(
          if (locked) R.drawable.lock_open else R.drawable.lock,
          if (locked) "Unlock" else "Lock",
          actionPi(ACTION_TOGGLE_LOCK, 201),
        )
        .addAction(
          if (visible) R.drawable.visibility_off else R.drawable.visibility,
          if (visible) "Hide" else "Show",
          actionPi(ACTION_TOGGLE_VISIBLE, 202),
        )
        .addAction(R.drawable.close, "Off", actionPi(ACTION_DISABLE, 203))
        .build()

    runCatching { nm.notify(NOTIFICATION_ID, notification) }
  }

  fun cancel(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    runCatching { nm.cancel(NOTIFICATION_ID) }
  }
}

class FloatingLyricsActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val appCtx = context.applicationContext
    val action = intent.action ?: return

    // Fast path: apply synchronously inside FloatingLyricsManager for instant <1ms response
    if (FloatingLyricsManager.handleNotificationAction(appCtx, action)) {
      return
    }

    // Fallback when MusicService is not attached yet: atomic DataStore edit without stale .first()
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        FloatingLyricsPreferences.edit(appCtx) { prefs ->
          when (action) {
            FloatingLyricsNotification.ACTION_TOGGLE_LOCK -> {
              prefs[FloatingLyricsLockedKey] = !(prefs[FloatingLyricsLockedKey] ?: false)
            }
            FloatingLyricsNotification.ACTION_TOGGLE_VISIBLE -> {
              prefs[FloatingLyricsManualVisibleKey] = !(prefs[FloatingLyricsManualVisibleKey] ?: true)
            }
            FloatingLyricsNotification.ACTION_DISABLE -> {
              prefs[FloatingLyricsEnabledKey] = false
            }
          }
        }
        if (action == FloatingLyricsNotification.ACTION_DISABLE) {
          FloatingLyricsNotification.cancel(appCtx)
        }
      } finally {
        pending.finish()
      }
    }
  }
}
