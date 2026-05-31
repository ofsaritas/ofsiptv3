package com.iptv.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_URL    = "url"
        const val EXTRA_TITLE  = "title"
        const val EXTRA_ISLIVE = "is_live"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        val url   = intent.getStringExtra(EXTRA_URL) ?: ""
        val title = intent.getStringExtra(EXTRA_TITLE) ?: ""

        if (url.isBlank()) {
            Toast.makeText(this, "URL bulunamadı", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        openPlayer(url, title)
        finish()
    }

    private fun openPlayer(url: String, title: String) {
        // 1. VLC ile aç
        if (tryOpen(url, "org.videolan.vlc")) return
        // 2. MX Player ile aç
        if (tryOpen(url, "com.mxtech.videoplayer.ad")) return
        if (tryOpen(url, "com.mxtech.videoplayer.pro")) return
        // 3. Herhangi bir video oynatıcı
        try {
            startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(url), "video/*")
            })
        } catch (e: Exception) {
            Toast.makeText(this, "Oynatıcı bulunamadı. VLC kurun.", Toast.LENGTH_LONG).show()
        }
    }

    private fun tryOpen(url: String, pkg: String): Boolean {
        return try {
            packageManager.getPackageInfo(pkg, 0)
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage(pkg)
            })
            true
        } catch (e: Exception) { false }
    }
}
