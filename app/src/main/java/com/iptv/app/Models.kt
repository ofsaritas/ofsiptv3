package com.iptv.app

data class AppConfig(
    val serverUrl: String,
    val username: String,
    val password: String
) {
    fun liveStreamUrl(streamId: Int) = "$serverUrl/live/$username/$password/$streamId.m3u8"
    fun vodStreamUrl(streamId: Int, ext: String) = "$serverUrl/movie/$username/$password/$streamId.$ext"
    fun episodeStreamUrl(id: String, ext: String) = "$serverUrl/series/$username/$password/$id.$ext"
    fun apiUrl(action: String, extra: String = "") =
        "$serverUrl/player_api.php?username=$username&password=$password&action=$action$extra"
}

data class Category(val categoryId: String, val categoryName: String, var channelCount: Int = 0)

data class Channel(
    val streamId: Int,
    val name: String,
    val streamIcon: String,
    val categoryId: String,
    val categoryName: String = "",
    var epgNow: String = ""
)

data class VodStream(
    val streamId: Int,
    val name: String,
    val streamIcon: String,
    val categoryId: String,
    val categoryName: String = "",
    val containerExtension: String = "mp4",
    val rating: String = ""
)

data class SeriesItem(
    val seriesId: Int,
    val name: String,
    val cover: String,
    val categoryId: String,
    val categoryName: String = "",
    val rating: String = ""
)

data class Season(val seasonNumber: String, val name: String)

data class Episode(
    val id: String,
    val title: String,
    val episodeNum: String,
    val containerExtension: String,
    val season: String
)
