package dev.unifitvpop

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.webkit.WebView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ServiceCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.PlayerView
import fi.iki.elonen.NanoHTTPD
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

class OverlayService : Service() {
    companion object {
        const val PORT = 7979 // same port as PiPup so existing automations keep working
        private const val TAG = "UnifiTvPop"
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var server: NanoHTTPD? = null
    private var current: View? = null
    private var player: ExoPlayer? = null
    private var web: WebView? = null
    private val dismiss = Runnable { removeOverlay() }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("svc", "UniFi TV Pop service", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "svc")
            .setContentTitle("UniFi TV Pop listening on port $PORT")
            .setSmallIcon(R.drawable.icon)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, 1, n, type)
        try {
            server = NotifyServer(PORT, { json -> main.post { safeShow(json) } }, { main.post { removeOverlay() } })
                .also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
        } catch (e: java.io.IOException) {
            // usually PiPup still running on the same port
            Log.e(TAG, "Port $PORT is in use by another app", e)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onBind(intent: Intent?) = null

    override fun onDestroy() {
        server?.stop()
        removeOverlay()
        super.onDestroy()
    }

    private fun safeShow(json: JSONObject) {
        // a bad request must never take the whole service down
        try {
            show(json)
        } catch (e: Exception) {
            Log.e(TAG, "Could not show notification", e)
            removeOverlay()
        }
    }

    // Field names and defaults follow PiPup's /notify API.
    private fun show(j: JSONObject) {
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission not granted; ignoring notification")
            return
        }
        removeOverlay()
        val dp = resources.displayMetrics.density
        val pad = (16 * dp).toInt()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(color(j.optString("backgroundColor"), "#CC000000"))
                cornerRadius = 12 * dp
            }
        }
        j.optString("title").takeIf { it.isNotEmpty() }?.let {
            box.addView(label(it, color(j.optString("titleColor"), "#FFFFFF"), j.optDouble("titleSize", 20.0)))
        }
        j.optString("message").takeIf { it.isNotEmpty() }?.let {
            box.addView(label(it, color(j.optString("messageColor"), "#FFFFFF"), j.optDouble("messageSize", 14.0)))
        }
        val media = j.optJSONObject("media")
        media?.optJSONObject("video")?.let { v ->
            v.optString("uri").takeIf { it.isNotEmpty() }?.let { box.addView(video(it, (v.optInt("width", 480) * dp).toInt())) }
        }
        media?.optJSONObject("image")?.let { v ->
            v.optString("uri").takeIf { it.isNotEmpty() }?.let { box.addView(image(it, (v.optInt("width", 480) * dp).toInt())) }
        }
        media?.optJSONObject("web")?.let { v ->
            v.optString("uri").takeIf { it.isNotEmpty() }?.let {
                box.addView(webView(it, (v.optInt("width", 640) * dp).toInt(), (v.optInt("height", 480) * dp).toInt()))
            }
        }

        val position = j.optInt("position", 0)
        val lp = WindowManager.LayoutParams(
            WRAP_CONTENT, WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // not FLAG_NOT_TOUCHABLE: Android 12+ forces such overlays to 80% opacity; TVs have no touch anyway
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = gravityFor(position)
            if (position != POSITION_CENTER) {
                x = (24 * dp).toInt()
                y = (24 * dp).toInt()
            }
        }
        wm.addView(box, lp)
        current = box
        main.postDelayed(dismiss, j.optInt("duration", 5) * 1000L)
    }

    private fun video(uri: String, width: Int): View {
        val url = UnifiUrl.fix(uri)
        val p = ExoPlayer.Builder(this)
            // small buffers: this is a live camera, we want low latency not smoothness
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(500, 2000, 250, 500).build())
            .build()
        val item = MediaItem.fromUri(url)
        if (url.startsWith("rtsp", ignoreCase = true)) {
            // RTP over UDP is often dropped by firewalls between VLANs; interleaved TCP uses the one RTSP connection.
            p.setMediaSource(RtspMediaSource.Factory().setForceUseRtpTcp(true).createMediaSource(item))
        } else {
            p.setMediaItem(item) // HLS (e.g. Home Assistant camera proxy), DASH or plain files
        }
        p.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback failed for $url", error)
            }
        })
        // No camera audio over the TV. Disabling the track (not just volume 0) also skips UniFi's Opus RTP track,
        // which Media3's RtpOpusReader rejects with "ID Header missing".
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build()
        p.playWhenReady = true
        p.prepare()
        player = p
        return PlayerView(this).apply {
            useController = false
            this.player = p
            layoutParams = LinearLayout.LayoutParams(width, width * 9 / 16)
        }
    }

    private fun image(uri: String, width: Int): View {
        val iv = ImageView(this).apply {
            adjustViewBounds = true
            layoutParams = LinearLayout.LayoutParams(width, WRAP_CONTENT)
        }
        thread {
            try {
                val bmp = URL(uri).openStream().use { BitmapFactory.decodeStream(it) }
                main.post { iv.setImageBitmap(bmp) }
            } catch (e: Exception) {
                Log.e(TAG, "Image load failed for $uri", e)
            }
        }
        return iv
    }

    private fun webView(uri: String, width: Int, height: Int): View {
        val w = WebView(this).apply {
            settings.javaScriptEnabled = true
            layoutParams = LinearLayout.LayoutParams(width, height)
            loadUrl(uri)
        }
        web = w
        return w
    }

    private fun label(s: String, c: Int, size: Double) = TextView(this).apply {
        text = s
        setTextColor(c)
        textSize = size.toFloat()
    }

    private fun color(s: String, fallback: String) = try {
        Color.parseColor(s)
    } catch (e: Exception) {
        // parseColor throws IllegalArgumentException for bad colors and StringIndexOutOfBounds for ""
        Color.parseColor(fallback)
    }

    private fun removeOverlay() {
        main.removeCallbacks(dismiss)
        player?.release()
        player = null
        web?.destroy()
        web = null
        current?.let {
            try {
                wm.removeView(it)
            } catch (e: IllegalArgumentException) {
                // already detached
            }
        }
        current = null
    }
}

const val POSITION_CENTER = 4

/** PiPup positions: 0 top-right (default), 1 top-left, 2 bottom-right, 3 bottom-left, 4 center. */
fun gravityFor(position: Int): Int = when (position) {
    1 -> Gravity.TOP or Gravity.START
    2 -> Gravity.BOTTOM or Gravity.END
    3 -> Gravity.BOTTOM or Gravity.START
    POSITION_CENTER -> Gravity.CENTER
    else -> Gravity.TOP or Gravity.END
}
