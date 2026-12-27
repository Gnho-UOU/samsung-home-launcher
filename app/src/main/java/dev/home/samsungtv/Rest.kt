package dev.home.samsungtv

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.media.MediaDrm
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import java.util.UUID

/**
 * Lets the stick rest while the TV is off. The power button of the remote reaches the TV only, and this TV has no CEC,
 * but the copy protection of the HDMI link (HDCP) ends when the TV goes off and starts again when it comes on.
 */
class RestService : Service() {
    private val thread = HandlerThread("tv").apply { start() }
    private val poll by lazy { Handler(thread.looper) }
    private val main = Handler(Looper.getMainLooper())
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val tv = TvPower()
    private var drm: MediaDrm? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("rest", "TV 전원 감지", NotificationManager.IMPORTANCE_MIN))
        startForeground(1, Notification.Builder(this, "rest").setSmallIcon(R.drawable.ic_home).setContentTitle("TV 전원 감지").build())
        poll.post(::look)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onBind(intent: Intent?) = null

    override fun onDestroy() {
        thread.quit()
        super.onDestroy()
    }

    private fun look() {
        val level = try {
            (drm ?: MediaDrm(WIDEVINE).also { drm = it }).connectedHdcpLevel
        } catch (e: Exception) { // the media service restarted
            drm = null
            MediaDrm.HDCP_LEVEL_UNKNOWN
        }
        when (tv.read(level)) {
            true -> main.post(::rest)
            false -> main.post { RestActivity.shown?.finish() }
            null -> {}
        }
        poll.postDelayed(::look, 2000)
    }

    private fun rest() {
        Log.i("Rest", "TV off")
        @Suppress("DEPRECATION") // the only way for an app to close a running screen saver
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "home:rest").acquire(1000)
        pause()
        startActivities(arrayOf( // home goes in front of the open app, and black in front of home
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(this, RestActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ))
        main.removeCallbacks(silence)
        main.postDelayed(silence, 3000)
    }

    /** Nothing plays while the TV is off. An app cannot end another one on this stick, so whatever still plays is paused again. */
    private val silence = object : Runnable {
        override fun run() {
            if (RestActivity.shown == null) return
            val playing = audio.isMusicActive
            Log.i("Rest", "playing: $playing")
            if (playing) pause()
            main.postDelayed(this, 10_000)
        }
    }

    private fun pause() {
        for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP))
            audio.dispatchMediaKeyEvent(KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PAUSE))
    }

    private companion object {
        val WIDEVINE = UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L)
    }
}

/** Plain black, over the home screen. Closes when the TV comes on, or at any button. */
class RestActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) // no screen saver
        shown = this
    }

    override fun onDestroy() {
        if (shown === this) shown = null
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP) finish()
        return true
    }

    companion object {
        var shown: RestActivity? = null
    }
}
