package com.iptv.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.iptv.app.databinding.ActivityMainBinding
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var cfg: AppConfig
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var tab = 1

    private var allChannels  = listOf<Channel>()
    private var allVod       = listOf<VodStream>()
    private var allSeries    = listOf<SeriesItem>()
    private var liveCats     = listOf<Category>()
    private var vodCats      = listOf<Category>()
    private var seriesCats   = listOf<Category>()
    private val seriesCache  = mutableMapOf<Int, Pair<List<Season>, Map<String, List<Episode>>>>()

    private var activeCat: String? = null
    private var query = ""

    private lateinit var mediaAdapter: MediaAdapter
    private lateinit var catAdapter: CategoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        cfg = AppConfig(
            serverUrl = intent.getStringExtra("url") ?: "",
            username  = intent.getStringExtra("user") ?: "",
            password  = intent.getStringExtra("pass") ?: ""
        )

        setupList()
        setupSearch()
        setupNav()
        b.btnRefresh.setOnClickListener { reload() }
        reload()
    }

    private fun setupList() {
        val span = when {
            resources.configuration.screenWidthDp >= 1200 -> 3
            resources.configuration.screenWidthDp >= 840  -> 2
            else -> 1
        }
        b.rvMain.layoutManager = GridLayoutManager(this, span)
        mediaAdapter = MediaAdapter(emptyList(), mutableSetOf(), ::play, ::fav)
        b.rvMain.adapter = mediaAdapter
        b.rvCategories.layoutManager = LinearLayoutManager(this)
        b.rvRecent.layoutManager     = LinearLayoutManager(this)
        b.rvFavorites.layoutManager  = LinearLayoutManager(this)
    }

    private fun setupSearch() {
        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, c: Int, d: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, c: Int, d: Int) {}
            override fun afterTextChanged(e: Editable?) { query = e?.toString() ?: ""; render() }
        })
    }

    private fun setupNav() {
        b.bottomNav.setOnItemSelectedListener { item ->
            query = ""; b.etSearch.setText(""); activeCat = null
            when (item.itemId) {
                R.id.nav_home     -> showTab(0)
                R.id.nav_live     -> showTab(1)
                R.id.nav_vod      -> showTab(2)
                R.id.nav_series   -> showTab(3)
                R.id.nav_settings -> showTab(4)
            }
            true
        }
        b.bottomNav.selectedItemId = R.id.nav_live
    }

    private fun showTab(t: Int) {
        tab = t; activeCat = null
        b.tvTabTitle.text = mapOf(0 to "🏠 Ana Sayfa", 1 to "📺 Kanallar",
            2 to "🎬 Filmler", 3 to "📺 Diziler", 4 to "⚙️ Ayarlar")[t] ?: "OFS IPTV"
        b.sidebar.visibility  = if (t in 1..3) View.VISIBLE else View.GONE
        b.etSearch.visibility = if (t in 1..3) View.VISIBLE else View.GONE
        when (t) {
            0 -> homeTab(); 4 -> settingsTab()
            else -> { hideSpecial(); buildCats(); render() }
        }
    }

    private fun hideSpecial() {
        b.homeView.visibility     = View.GONE
        b.settingsView.visibility = View.GONE
        b.rvMain.visibility       = View.VISIBLE
        b.emptyView.visibility    = View.GONE
        b.loadingView.visibility  = View.GONE
    }

    private fun homeTab() {
        b.homeView.visibility     = View.VISIBLE
        b.settingsView.visibility = View.GONE
        b.rvMain.visibility       = View.GONE
        b.loadingView.visibility  = View.GONE
        b.emptyView.visibility    = View.GONE
        b.sidebar.visibility      = View.GONE

        b.rvRecent.adapter = MediaAdapter(
            Prefs.getAllRecent(this).map {
                MediaItem(it.optString("id"), it.optString("name"),
                    it.optString("img"), it.optString("tab"), it.optString("ext"))
            }, mutableSetOf(), ::play, ::fav)

        val favIds = Prefs.getFavorites(this, "live") +
                Prefs.getFavorites(this, "vod") + Prefs.getFavorites(this, "series")
        val favs = mutableListOf<MediaItem>()
        allChannels.filter { favIds.contains(it.streamId.toString()) }
            .forEach { favs.add(MediaItem(it.streamId.toString(), it.name, it.streamIcon, "live")) }
        allVod.filter { favIds.contains(it.streamId.toString()) }
            .forEach { favs.add(MediaItem(it.streamId.toString(), it.name, it.streamIcon, "vod", it.containerExtension)) }
        allSeries.filter { favIds.contains(it.seriesId.toString()) }
            .forEach { favs.add(MediaItem(it.seriesId.toString(), it.name, it.cover, "series")) }
        b.rvFavorites.adapter = MediaAdapter(favs, favIds.toMutableSet(), ::play, ::fav)
    }

    private fun settingsTab() {
        b.homeView.visibility     = View.GONE
        b.settingsView.visibility = View.VISIBLE
        b.rvMain.visibility       = View.GONE
        b.loadingView.visibility  = View.GONE
        b.emptyView.visibility    = View.GONE
        b.etSettingsUrl.setText(cfg.serverUrl)
        b.etSettingsUser.setText(cfg.username)
        b.etSettingsPass.setText(cfg.password)

        b.btnSaveSettings.setOnClickListener {
            val url  = b.etSettingsUrl.text.toString().trim().trimEnd('/')
            val user = b.etSettingsUser.text.toString().trim()
            val pass = b.etSettingsPass.text.toString().trim()
            if (url.isEmpty() || user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Tüm alanları doldurun", Toast.LENGTH_SHORT).show(); return@setOnClickListener
            }
            cfg = AppConfig(url, user, pass)
            Prefs.saveConfig(this, cfg); seriesCache.clear(); reload()
            b.bottomNav.selectedItemId = R.id.nav_live
        }

        b.btnLogout.setOnClickListener {
            AlertDialog.Builder(this, R.style.PlayerDialog)
                .setTitle("Çıkış").setMessage("Çıkış yapmak istiyor musunuz?")
                .setPositiveButton("Evet") { _, _ ->
                    Prefs.clearConfig(this)
                    startActivity(Intent(this, LoginActivity::class.java)); finish()
                }.setNegativeButton("İptal", null).show()
        }
    }

    private fun reload() {
        loading(true)
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val lc = XtreamApi.getLiveCategories(cfg)
                    val ch = XtreamApi.getLiveStreams(cfg)
                    val lm = lc.associateBy { it.categoryId }
                    allChannels = ch.map { it.copy(categoryName = lm[it.categoryId]?.categoryName ?: "") }
                    val lcount  = allChannels.groupBy { it.categoryId }.mapValues { it.value.size }
                    liveCats    = listOf(Category("all", "📋 Tümü", allChannels.size)) +
                            lc.map { it.copy(channelCount = lcount[it.categoryId] ?: 0) }

                    try {
                        val vc = XtreamApi.getVodCategories(cfg)
                        val vs = XtreamApi.getVodStreams(cfg)
                        val vm = vc.associateBy { it.categoryId }
                        allVod  = vs.map { it.copy(categoryName = vm[it.categoryId]?.categoryName ?: "") }
                        val vcount = allVod.groupBy { it.categoryId }.mapValues { it.value.size }
                        vodCats = listOf(Category("all", "📋 Tümü", allVod.size)) +
                                vc.map { it.copy(channelCount = vcount[it.categoryId] ?: 0) }
                    } catch (_: Exception) {}

                    try {
                        val sc = XtreamApi.getSeriesCategories(cfg)
                        val ss = XtreamApi.getSeries(cfg)
                        val sm = sc.associateBy { it.categoryId }
                        allSeries  = ss.map { it.copy(categoryName = sm[it.categoryId]?.categoryName ?: "") }
                        val scount = allSeries.groupBy { it.categoryId }.mapValues { it.value.size }
                        seriesCats = listOf(Category("all", "📋 Tümü", allSeries.size)) +
                                sc.map { it.copy(channelCount = scount[it.categoryId] ?: 0) }
                    } catch (_: Exception) {}
                }
                loading(false)
                if (tab in 1..3) { buildCats(); render() } else if (tab == 0) homeTab()
            } catch (e: Exception) {
                loading(false)
                Toast.makeText(this@MainActivity, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildCats() {
        val cats = when (tab) { 1 -> liveCats; 2 -> vodCats; 3 -> seriesCats; else -> emptyList() }
        catAdapter = CategoryAdapter(cats) { cat -> activeCat = cat?.categoryId; render() }
        b.rvCategories.adapter = catAdapter
    }

    private fun render() {
        val q    = query.lowercase()
        val favs = Prefs.getFavorites(this, tabKey())
        val items = when (tab) {
            1 -> {
                var list = allChannels
                if (activeCat != null && activeCat != "all") list = list.filter { it.categoryId == activeCat }
                if (q.isNotEmpty()) list = list.filter { it.name.lowercase().contains(q) || it.categoryName.lowercase().contains(q) }
                list.map { ch ->
                    val sub = if (ch.epgNow.isNotBlank()) "${ch.categoryName} • ${ch.epgNow}" else ch.categoryName
                    MediaItem(ch.streamId.toString(), ch.name, ch.streamIcon, "live", subtitle = sub)
                }
            }
            2 -> {
                var list = allVod
                if (activeCat != null && activeCat != "all") list = list.filter { it.categoryId == activeCat }
                if (q.isNotEmpty()) list = list.filter { it.name.lowercase().contains(q) || it.categoryName.lowercase().contains(q) }
                list.map { MediaItem(it.streamId.toString(), it.name, it.streamIcon, "vod", it.containerExtension,
                    if (it.rating.isNotBlank()) "${it.categoryName} ⭐${it.rating}" else it.categoryName) }
            }
            3 -> {
                var list = allSeries
                if (activeCat != null && activeCat != "all") list = list.filter { it.categoryId == activeCat }
                if (q.isNotEmpty()) list = list.filter { it.name.lowercase().contains(q) || it.categoryName.lowercase().contains(q) }
                list.map { MediaItem(it.seriesId.toString(), it.name, it.cover, "series", subtitle =
                    if (it.rating.isNotBlank()) "${it.categoryName} ⭐${it.rating}" else it.categoryName) }
            }
            else -> emptyList()
        }
        mediaAdapter.update(items, favs.toMutableSet())
        b.emptyView.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        b.rvMain.visibility    = if (items.isEmpty()) View.GONE else View.VISIBLE
        if (tab == 1) loadEpg()
    }

    private fun loadEpg() {
        scope.launch {
            allChannels.filter { it.epgNow.isBlank() }.take(20).forEach { ch ->
                val epg = withContext(Dispatchers.IO) { XtreamApi.getShortEpg(cfg, ch.streamId) }
                if (epg.isNotBlank()) {
                    val idx = allChannels.indexOfFirst { it.streamId == ch.streamId }
                    if (idx >= 0) allChannels = allChannels.toMutableList().also { it[idx] = it[idx].copy(epgNow = epg) }
                    render()
                }
            }
        }
    }

    private fun play(item: MediaItem) {
        Prefs.addRecent(this, item.tab, item.id, item.name, item.imageUrl, item.ext)
        when (item.tab) {
            "series" -> seriesDetail(item)
            else -> {
                val url = when (item.tab) {
                    "live" -> cfg.liveStreamUrl(item.id.toInt())
                    "vod"  -> cfg.vodStreamUrl(item.id.toInt(), item.ext.ifBlank { "mp4" })
                    else   -> ""
                }
                if (url.isNotBlank()) openVlc(url)
            }
        }
    }

    private fun openVlc(url: String) {
        val players = listOf("org.videolan.vlc", "com.mxtech.videoplayer.ad", "com.mxtech.videoplayer.pro")
        for (pkg in players) {
            try {
                packageManager.getPackageInfo(pkg, 0)
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { setPackage(pkg) })
                return
            } catch (_: Exception) {}
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(Uri.parse(url), "video/*") })
        } catch (e: Exception) {
            Toast.makeText(this, "Oynatıcı bulunamadı. VLC kurun.", Toast.LENGTH_LONG).show()
        }
    }

    private fun fav(item: MediaItem, added: Boolean) {
        Prefs.toggleFavorite(this, item.tab, item.id)
        Toast.makeText(this, if (added) "⭐ Favorilere eklendi" else "Favorilerden çıkarıldı", Toast.LENGTH_SHORT).show()
    }

    private fun seriesDetail(item: MediaItem) {
        val sid = item.id.toInt()
        val dlg = AlertDialog.Builder(this, R.style.PlayerDialog)
            .setTitle(item.name).setMessage("Yükleniyor...").setCancelable(true).create()
        dlg.show()
        scope.launch {
            try {
                val info = seriesCache.getOrPut(sid) {
                    withContext(Dispatchers.IO) { XtreamApi.getSeriesInfo(cfg, sid) }
                }
                dlg.dismiss()
                val (seasons, epMap) = info
                if (seasons.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Sezon bulunamadı", Toast.LENGTH_SHORT).show(); return@launch
                }
                AlertDialog.Builder(this@MainActivity, R.style.PlayerDialog)
                    .setTitle("📺 ${item.name}")
                    .setItems(seasons.map { it.name }.toTypedArray()) { _, i ->
                        val s   = seasons[i]
                        val eps = epMap[s.seasonNumber] ?: emptyList()
                        if (eps.isEmpty()) { Toast.makeText(this@MainActivity, "Bölüm yok", Toast.LENGTH_SHORT).show(); return@setItems }
                        AlertDialog.Builder(this@MainActivity, R.style.PlayerDialog)
                            .setTitle("${item.name} — ${s.name}")
                            .setItems(eps.map { "${it.episodeNum}. ${it.title}" }.toTypedArray()) { _, j ->
                                openVlc(cfg.episodeStreamUrl(eps[j].id, eps[j].containerExtension))
                            }
                            .setNegativeButton("Geri", null).show()
                    }
                    .setNegativeButton("İptal", null).show()
            } catch (e: Exception) {
                dlg.dismiss()
                Toast.makeText(this@MainActivity, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && tab != 1) {
            b.bottomNav.selectedItemId = R.id.nav_live; return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun tabKey() = when (tab) { 1 -> "live"; 2 -> "vod"; 3 -> "series"; else -> "live" }

    private fun loading(v: Boolean) {
        b.loadingView.visibility = if (v) View.VISIBLE else View.GONE
        if (v) { b.rvMain.visibility = View.GONE; b.emptyView.visibility = View.GONE; b.homeView.visibility = View.GONE }
    }

    override fun onDestroy() { super.onDestroy(); scope.cancel() }
}
