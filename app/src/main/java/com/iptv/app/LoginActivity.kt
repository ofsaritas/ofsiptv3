package com.iptv.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import com.iptv.app.databinding.ActivityLoginBinding
import kotlinx.coroutines.*

class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        Prefs.loadConfig(this)?.let {
            b.etUrl.setText(it.serverUrl)
            b.etUsername.setText(it.username)
            b.etPassword.setText(it.password)
        }

        b.etPassword.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_DONE) { doLogin(); true } else false
        }
        b.btnConnect.setOnClickListener { doLogin() }
    }

    private fun doLogin() {
        val url  = b.etUrl.text.toString().trim().trimEnd('/')
        val user = b.etUsername.text.toString().trim()
        val pass = b.etPassword.text.toString().trim()

        if (url.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            showError("Tüm alanları doldurun"); return
        }

        loading(true)
        b.tvError.visibility = View.GONE
        val cfg = AppConfig(url, user, pass)

        scope.launch {
            var errMsg = ""
            val ok = withContext(Dispatchers.IO) {
                try { XtreamApi.testConnection(cfg) }
                catch (e: Exception) { errMsg = e.message ?: ""; false }
            }
            loading(false)
            if (ok) {
                Prefs.saveConfig(this@LoginActivity, cfg)
                startActivity(Intent(this@LoginActivity, MainActivity::class.java).apply {
                    putExtra("url", cfg.serverUrl)
                    putExtra("user", cfg.username)
                    putExtra("pass", cfg.password)
                })
                finish()
            } else {
                showError("Bağlantı başarısız${if (errMsg.isNotBlank()) ": $errMsg" else ""}")
            }
        }
    }

    private fun showError(msg: String) {
        b.tvError.text = msg; b.tvError.visibility = View.VISIBLE
    }

    private fun loading(v: Boolean) {
        b.btnConnect.isEnabled = !v
        b.progressBar.visibility = if (v) View.VISIBLE else View.GONE
        b.btnConnect.text = if (v) "Bağlanıyor..." else "Bağlan"
    }

    override fun onDestroy() { super.onDestroy(); scope.cancel() }
}
