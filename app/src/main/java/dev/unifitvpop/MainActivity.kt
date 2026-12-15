package dev.unifitvpop

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply { textSize = 20f; setPadding(0, 0, 0, 40) }
        val grant = Button(this).apply {
            text = "Grant overlay permission"
            setOnClickListener { requestOverlay() }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(80, 80, 80, 80)
            addView(status)
            addView(grant)
        })
    }

    override fun onResume() {
        super.onResume()
        startForegroundService(Intent(this, OverlayService::class.java))
        val ip = NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress ?: "<tv-ip>"
        val perm = if (Settings.canDrawOverlays(this)) {
            "Overlay permission: granted"
        } else {
            "Overlay permission: MISSING\nIf the button does nothing, run on your PC:\nadb shell appops set $packageName SYSTEM_ALERT_WINDOW allow"
        }
        status.text = "Listening on http://$ip:${OverlayService.PORT}\nPOST /notify  or  /cancel\n\n$perm"
    }

    private fun requestOverlay() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            // Google TV hides this screen; the adb command shown on screen is the fallback.
            status.append("\n\nThis TV has no overlay settings screen. Use the adb command.")
        }
    }
}
