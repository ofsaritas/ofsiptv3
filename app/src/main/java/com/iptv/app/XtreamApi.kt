package com.iptv.app

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object XtreamApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun get(url: String): String {
        val resp = client.newCall(Request.Builder().url(url).build()).execute()
        if (!resp.isSuccessful) throw Exception("HTTP ${resp.code}")
        return resp.body?.string() ?: throw Exception("Boş yanıt")
    }

    fun testConnection(cfg: AppConfig): Boolean {
        return try {
            JSONArray(get(cfg.apiUrl("get_live_categories")))
            true
        } catch (e: Exception) { false }
    }

    fun getLiveCategories(cfg: AppConfig): List<Category> {
        val arr = JSONArray(get(cfg.apiUrl("get_live_categories")))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Category(o.optString("category_id"), o.optString("category_name"))
        }
    }

    fun getLiveStreams(cfg: AppConfig): List<Channel> {
        val arr = JSONArray(get(cfg.apiUrl("get_live_streams")))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Channel(o.optInt("stream_id"), o.optString("name"),
                o.optString("stream_icon"), o.optString("category_id"))
        }
    }

    fun getVodCategories(cfg: AppConfig): List<Category> {
        val arr = JSONArray(get(cfg.apiUrl("get_vod_categories")))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Category(o.optString("category_id"), o.optString("category_name"))
        }
    }

    fun getVodStreams(cfg: AppConfig): List<VodStream> {
        val arr = JSONArray(get(cfg.apiUrl("get_vod_streams")))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            VodStream(o.optInt("stream_id"), o.optString("name"), o.optString("stream_icon"),
                o.optString("category_id"),
                containerExtension = o.optString("container_extension").ifBlank { "mp4" },
                rating = o.optString("rating"))
        }
    }

    fun getSeriesCategories(cfg: AppConfig): List<Category> {
        val arr = JSONArray(get(cfg.apiUrl("get_series_categories")))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Category(o.optString("category_id"), o.optString("category_name"))
        }
    }

    fun getSeries(cfg: AppConfig): List<SeriesItem> {
        val arr = JSONArray(get(cfg.apiUrl("get_series")))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            SeriesItem(o.optInt("series_id"), o.optString("name"), o.optString("cover"),
                o.optString("category_id"), rating = o.optString("rating"))
        }
    }

    fun getSeriesInfo(cfg: AppConfig, seriesId: Int): Pair<List<Season>, Map<String, List<Episode>>> {
        val json = JSONObject(get(cfg.apiUrl("get_series_info", "&series_id=$seriesId")))

        val episodeMap = mutableMapOf<String, List<Episode>>()
        json.optJSONObject("episodes")?.keys()?.forEach { key ->
            val arr = json.optJSONObject("episodes")?.optJSONArray(key) ?: return@forEach
            val eps = (0 until arr.length()).mapNotNull { i ->
                val e = arr.optJSONObject(i) ?: return@mapNotNull null
                Episode(e.optString("id"),
                    e.optString("title").ifBlank { "Bölüm ${e.optString("episode_num")}" },
                    e.optString("episode_num"),
                    e.optString("container_extension").ifBlank { "mp4" }, key)
            }
            if (eps.isNotEmpty()) episodeMap[key] = eps
        }

        val seasons = mutableListOf<Season>()
        val seasonsArr = json.optJSONArray("seasons")
        val seasonsObj = json.optJSONObject("seasons")

        when {
            seasonsArr != null && seasonsArr.length() > 0 -> {
                for (i in 0 until seasonsArr.length()) {
                    val s   = seasonsArr.optJSONObject(i) ?: continue
                    val num = s.optString("season_number").ifBlank { (i + 1).toString() }
                    val key = if (episodeMap.containsKey(num)) num else (i + 1).toString()
                    if (!seasons.any { it.seasonNumber == key })
                        seasons.add(Season(key, s.optString("name").ifBlank { "Sezon $key" }))
                }
            }
            seasonsObj != null -> {
                seasonsObj.keys().forEach { key ->
                    seasons.add(Season(key, seasonsObj.optJSONObject(key)
                        ?.optString("name")?.ifBlank { "Sezon $key" } ?: "Sezon $key"))
                }
            }
        }

        if (seasons.isEmpty()) {
            episodeMap.keys.sortedBy { it.toIntOrNull() ?: 0 }.forEach { key ->
                seasons.add(Season(key, "Sezon $key"))
            }
        }

        seasons.sortBy { it.seasonNumber.toIntOrNull() ?: 0 }
        return Pair(seasons, episodeMap)
    }

    fun getShortEpg(cfg: AppConfig, streamId: Int): String {
        return try {
            val json = JSONObject(get(cfg.apiUrl("get_short_epg", "&stream_id=$streamId&limit=1")))
            val arr  = json.optJSONArray("epg_listings") ?: return ""
            if (arr.length() == 0) return ""
            val title = arr.getJSONObject(0).optString("title")
            String(android.util.Base64.decode(title, android.util.Base64.DEFAULT))
        } catch (e: Exception) { "" }
    }
}
