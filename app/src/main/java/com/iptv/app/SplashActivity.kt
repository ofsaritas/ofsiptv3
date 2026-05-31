package com.iptv.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cfg = Prefs.loadConfig(this)
        if (cfg != null) {
            startActivity(Intent(this, MainActivity::class.java).apply {
                putExtra("url", cfg.serverUrl)
                putExtra("user", cfg.username)
                putExtra("pass", cfg.password)
            })
        } else {
            startActivity(Intent(this, LoginActivity::class.java))
        }
        finish()
    }
}
