package com.iptv.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Prefs {
    private const val P = "iptv_prefs"

    fun saveConfig(ctx: Context, cfg: AppConfig) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit()
            .putString("url", cfg.serverUrl)
            .putString("user", cfg.username)
            .putString("pass", cfg.password)
            .apply()
    }

    fun loadConfig(ctx: Context): AppConfig? {
        val p    = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val url  = p.getString("url", null)?.takeIf { it.isNotBlank() } ?: return null
        val user = p.getString("user", null)?.takeIf { it.isNotBlank() } ?: return null
        val pass = p.getString("pass", null)?.takeIf { it.isNotBlank() } ?: return null
        return AppConfig(url, user, pass)
    }

    fun clearConfig(ctx: Context) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun getFavorites(ctx: Context, tab: String): Set<String> {
        return try {
            val arr = JSONArray(ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getString("fav_$tab", "[]"))
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } catch (e: Exception) { emptySet() }
    }

    fun toggleFavorite(ctx: Context, tab: String, id: String) {
        val p   = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val set = getFavorites(ctx, tab).toMutableSet()
        if (set.contains(id)) set.remove(id) else set.add(id)
        p.edit().putString("fav_$tab", JSONArray(set.toList()).toString()).apply()
    }

    fun addRecent(ctx: Context, tab: String, id: String, name: String, img: String, ext: String) {
        val p    = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val list = getRecent(ctx, tab).toMutableList()
        list.removeAll { it.optString("id") == id }
        list.add(0, JSONObject().put("id", id).put("name", name).put("img", img).put("ext", ext).put("tab", tab))
        if (list.size > 30) list.subList(30, list.size).clear()
        p.edit().putString("rec_$tab", JSONArray(list).toString()).apply()
    }

    fun getRecent(ctx: Context, tab: String): List<JSONObject> {
        return try {
            val arr = JSONArray(ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getString("rec_$tab", "[]"))
            (0 until arr.length()).map { arr.getJSONObject(it) }
        } catch (e: Exception) { emptyList() }
    }

    fun getAllRecent(ctx: Context): List<JSONObject> {
        return getRecent(ctx, "live") + getRecent(ctx, "vod") + getRecent(ctx, "series")
    }
}
