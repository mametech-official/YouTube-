package com.vancedplayer.app.data.remote

import com.vancedplayer.app.data.model.Categories
import com.vancedplayer.app.data.model.ChannelItem
import com.vancedplayer.app.data.model.Video
import com.vancedplayer.app.data.model.VideoComment
import com.vancedplayer.app.data.sample.SampleData
import java.io.IOException
import kotlinx.coroutines.async
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import org.json.JSONObject

class ApiException(
    message: String,
    val code: Int = 0,
    val kind: ApiErrorKind = ApiErrorKind.OTHER,
    val reason: String? = null,
    cause: Throwable? = null
) : IOException(message, cause)

/**
 * YouTube Data API v3 (resmi, HTTPS). Anahtar kullanıcıya aittir; günlük kota sınırı geçerlidir.
 * Ek kütüphane gerekmez (HttpURLConnection + org.json).
 */
object YouTubeApi {
    private const val BASE = "https://www.googleapis.com/youtube/v3/"

    // ---- Saf yardımcılar (birim testli) ----

    private val durationRegex = Regex("^P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?$")

    fun parseDuration(iso: String): Int {
        val m = durationRegex.matchEntire(iso) ?: return 0
        fun g(i: Int) = m.groupValues[i].toIntOrNull() ?: 0
        return g(1) * 86400 + g(2) * 3600 + g(3) * 60 + g(4)
    }

    /** videos.list `status.embeddable` değeri; yalnızca açıkça false ise liste dışı bırakılır (bilinmiyorsa gösterilir). */
    fun isShownInList(embeddable: Boolean?): Boolean = embeddable != false

    fun parseTime(iso: String): Long = try {
        Instant.parse(iso).toEpochMilli()
    } catch (_: java.time.format.DateTimeParseException) {
        0L
    }

    // ---- Genel istekler ----

    suspend fun popular(apiKey: String, categoryId: String?): List<Video> {
        val params = linkedMapOf(
            "part" to "snippet,contentDetails,statistics,status",
            "chart" to "mostPopular",
            "regionCode" to "TR",
            "maxResults" to "25"
        )
        if (categoryId != null) params["videoCategoryId"] = categoryId
        return parseVideos(get("videos", params, apiKey))
    }

    suspend fun searchVideos(apiKey: String, query: String): List<Video> {
        val found = get(
            "search",
            mapOf("part" to "snippet", "type" to "video", "q" to query, "maxResults" to "20"),
            apiKey
        )
        val ids = found.optJSONArray("items")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.getJSONObject(it).optJSONObject("id")?.optString("videoId") }
        }.orEmpty().filter { it.isNotBlank() }
        if (ids.isEmpty()) return emptyList()
        val details = get(
            "videos",
            mapOf("part" to "snippet,contentDetails,statistics,status", "id" to ids.joinToString(",")),
            apiKey
        )
        return parseVideos(details)
    }

    suspend fun searchChannels(apiKey: String, query: String): List<ChannelItem> {
        val found = get(
            "search",
            mapOf("part" to "snippet", "type" to "channel", "q" to query, "maxResults" to "20"),
            apiKey
        )
        val arr = found.optJSONArray("items") ?: return emptyList()
        val base = (0 until arr.length()).mapNotNull { i ->
            val item = arr.getJSONObject(i)
            val id = item.optJSONObject("id")?.optString("channelId").orEmpty()
            val sn = item.optJSONObject("snippet") ?: return@mapNotNull null
            if (id.isBlank()) return@mapNotNull null
            ChannelItem(
                id = id,
                name = sn.optString("title"),
                subscribers = null,
                thumbnailUrl = sn.optJSONObject("thumbnails")?.optJSONObject("default")?.optString("url")
                    ?.takeIf { it.startsWith("http") },
                description = sn.optString("description")
            )
        }
        if (base.isEmpty()) return base
        val stats = try {
            get("channels", mapOf("part" to "statistics", "id" to base.joinToString(",") { it.id }), apiKey)
        } catch (e: IOException) {
            return base
        }
        val subs = HashMap<String, Long>()
        stats.optJSONArray("items")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val st = o.optJSONObject("statistics") ?: continue
                if (st.optBoolean("hiddenSubscriberCount", false)) continue
                st.optString("subscriberCount").toLongOrNull()?.let { subs[o.optString("id")] = it }
            }
        }
        return base.map { it.copy(subscribers = subs[it.id]) }
    }

    // ---- Yorumlar (API anahtarı yeterli) ----

    suspend fun comments(apiKey: String, videoId: String): List<VideoComment> {
        val json = get(
            "commentThreads",
            mapOf(
                "part" to "snippet",
                "videoId" to videoId,
                "maxResults" to "20",
                "order" to "relevance",
                "textFormat" to "plainText"
            ),
            apiKey
        )
        val arr = json.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<VideoComment>()
        for (i in 0 until arr.length()) {
            val sn = arr.getJSONObject(i).optJSONObject("snippet")
                ?.optJSONObject("topLevelComment")?.optJSONObject("snippet") ?: continue
            out.add(
                VideoComment(
                    author = sn.optString("authorDisplayName"),
                    text = sn.optString("textDisplay"),
                    likes = sn.optLong("likeCount"),
                    publishedAt = parseTime(sn.optString("publishedAt"))
                )
            )
        }
        return out
    }

    // ---- Google hesabı (OAuth erişim jetonu ile) ----

    suspend fun myChannel(token: String): ChannelItem? {
        val json = get("channels", mapOf("part" to "snippet,statistics", "mine" to "true"), null, token)
        val o = json.optJSONArray("items")?.optJSONObject(0) ?: return null
        val sn = o.optJSONObject("snippet") ?: return null
        return ChannelItem(
            id = o.optString("id"),
            name = sn.optString("title"),
            subscribers = null,
            thumbnailUrl = sn.optJSONObject("thumbnails")?.optJSONObject("default")?.optString("url"),
            description = sn.optString("description")
        )
    }

    suspend fun mySubscriptions(token: String): List<ChannelItem> {
        val json = get(
            "subscriptions",
            mapOf("part" to "snippet", "mine" to "true", "maxResults" to "50", "order" to "alphabetical"),
            null,
            token
        )
        val arr = json.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<ChannelItem>()
        for (i in 0 until arr.length()) {
            val sn = arr.getJSONObject(i).optJSONObject("snippet") ?: continue
            val id = sn.optJSONObject("resourceId")?.optString("channelId").orEmpty()
            if (id.isBlank()) continue
            out.add(
                ChannelItem(
                    id = id,
                    name = sn.optString("title"),
                    subscribers = null,
                    thumbnailUrl = sn.optJSONObject("thumbnails")?.optJSONObject("default")?.optString("url"),
                    description = sn.optString("description")
                )
            )
        }
        return out
    }

    suspend fun likedVideos(token: String): List<Video> = parseVideos(
        get(
            "videos",
            mapOf("part" to "snippet,contentDetails,statistics,status", "myRating" to "like", "maxResults" to "50"),
            null,
            token
        )
    )

    /** rating: "like" veya "none". */
    suspend fun rate(token: String, videoId: String, rating: String) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val url = BASE + "videos/rate?id=" + URLEncoder.encode(videoId, "UTF-8") +
                "&rating=" + URLEncoder.encode(rating, "UTF-8")
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setFixedLengthStreamingMode(0)
                conn.setRequestProperty("Authorization", "Bearer $token")
                val code = conn.responseCode
                if (code !in 200..299) {
                    val body = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw apiError(code, body)
                }
            } catch (e: ApiException) {
                throw e
            } catch (e: IOException) {
                throw networkError(e)
            } finally {
                conn.disconnect()
            }
        }
    }

    // ---- Kanal ve abonelik akışı ----

    /** Bir kanalın "yüklenenler" listesi kimliği (UC... -> UU...). Kanal kimliği geçersizse null. */
    fun uploadsPlaylistId(channelId: String): String? =
        if (channelId.length > 2 && channelId.startsWith("UC")) "UU" + channelId.substring(2) else null

    suspend fun videosByIds(apiKey: String, ids: List<String>): List<Video> {
        if (ids.isEmpty()) return emptyList()
        val out = ArrayList<Video>()
        for (chunk in ids.distinct().chunked(50)) {
            val json = get(
                "videos",
                mapOf("part" to "snippet,contentDetails,statistics,status", "id" to chunk.joinToString(",")),
                apiKey
            )
            out.addAll(parseVideos(json))
        }
        return out
    }

    suspend fun playlistVideoIds(apiKey: String, playlistId: String, max: Int): List<String> {
        val json = get(
            "playlistItems",
            mapOf("part" to "contentDetails", "playlistId" to playlistId, "maxResults" to max.toString()),
            apiKey
        )
        val arr = json.optJSONArray("items") ?: return emptyList()
        val ids = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val id = arr.getJSONObject(i).optJSONObject("contentDetails")?.optString("videoId").orEmpty()
            if (id.isNotBlank()) ids.add(id)
        }
        return ids
    }

    suspend fun channelUploads(apiKey: String, channelId: String, max: Int = 20): List<Video> {
        val playlist = uploadsPlaylistId(channelId) ?: return emptyList()
        return videosByIds(apiKey, playlistVideoIds(apiKey, playlist, max))
    }

    suspend fun channelInfo(apiKey: String, channelId: String): ChannelItem? {
        val json = get("channels", mapOf("part" to "snippet,statistics", "id" to channelId), apiKey)
        val o = json.optJSONArray("items")?.optJSONObject(0) ?: return null
        val sn = o.optJSONObject("snippet") ?: return null
        val st = o.optJSONObject("statistics")
        val subs = if (st == null || st.optBoolean("hiddenSubscriberCount", false)) {
            null
        } else {
            st.optString("subscriberCount").toLongOrNull()
        }
        val thumbs = sn.optJSONObject("thumbnails")
        val thumb = (thumbs?.optJSONObject("medium") ?: thumbs?.optJSONObject("default"))?.optString("url")
            ?.takeIf { it.startsWith("http") }
        return ChannelItem(
            id = o.optString("id").ifBlank { channelId },
            name = sn.optString("title"),
            subscribers = subs,
            thumbnailUrl = thumb,
            description = sn.optString("description")
        )
    }

    /**
     * Abone olunan kanalların son videoları (en yeni üstte). Kanal başına 1 kota birimi + toplu video ayrıntısı.
     * Bazı kanallar başarısız olursa kalanlarla devam eder; hiçbiri çalışmazsa ilk hata atılır.
     */
    suspend fun subscriptionFeed(
        apiKey: String,
        channelIds: List<String>,
        perChannel: Int = 3,
        maxChannels: Int = 20
    ): List<Video> = kotlinx.coroutines.coroutineScope {
        var firstError: Exception? = null
        val playlists = channelIds.mapNotNull { uploadsPlaylistId(it) }.take(maxChannels)
        val results = playlists.map { pl ->
            async {
                try {
                    playlistVideoIds(apiKey, pl, perChannel)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (firstError == null) firstError = e
                    emptyList<String>()
                }
            }
        }.map { it.await() }
        val ids = results.flatten()
        val error = firstError
        if (ids.isEmpty() && error != null) throw error
        videosByIds(apiKey, ids).sortedByDescending { it.publishedAt }
    }

    /** YouTube hesabında kanala abone olur (OAuth gerekir). Zaten abone ise sessizce geçer. */
    suspend fun subscribe(token: String, channelId: String) {
        val body = JSONObject().put(
            "snippet",
            JSONObject().put(
                "resourceId",
                JSONObject().put("kind", "youtube#channel").put("channelId", channelId)
            )
        ).toString()
        try {
            send("POST", "subscriptions", mapOf("part" to "snippet"), token, body)
        } catch (e: ApiException) {
            if (e.reason == "subscriptionDuplicate" || e.message?.contains("subscriptionDuplicate") == true) return
            throw e
        }
    }

    /** YouTube hesabındaki aboneliği kaldırır (önce abonelik kimliği bulunur). */
    suspend fun unsubscribe(token: String, channelId: String) {
        val json = send(
            "GET",
            "subscriptions",
            mapOf("part" to "id", "mine" to "true", "forChannelId" to channelId),
            token,
            null
        )
        val id = json.optJSONArray("items")?.optJSONObject(0)?.optString("id").orEmpty()
        if (id.isBlank()) return
        send("DELETE", "subscriptions", mapOf("id" to id), token, null)
    }

    // ---- İç ----

    private fun parseVideos(json: JSONObject): List<Video> {
        val arr = json.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<Video>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.optString("id")
            val sn = o.optJSONObject("snippet") ?: continue
            if (id.isBlank()) continue
            // Sahibi gömülü oynatmayı kapattıysa (hata 101/150/152) uygulamada oynamaz; listeden çıkar.
            val status = o.optJSONObject("status")
            val embeddable: Boolean? = if (status != null && status.has("embeddable")) status.optBoolean("embeddable") else null
            if (!isShownInList(embeddable)) continue
            val categoryLabel = Categories.all.firstOrNull { it.apiCategoryId == sn.optString("categoryId") }?.label
                ?: "Genel"
            out.add(
                Video(
                    id = id,
                    title = sn.optString("title"),
                    channelId = sn.optString("channelId").ifBlank { SampleData.channelIdOf(sn.optString("channelTitle")) },
                    channelName = sn.optString("channelTitle"),
                    category = categoryLabel,
                    views = o.optJSONObject("statistics")?.optString("viewCount")?.toLongOrNull() ?: 0L,
                    publishedAt = parseTime(sn.optString("publishedAt")),
                    durationSec = parseDuration(o.optJSONObject("contentDetails")?.optString("duration").orEmpty())
                )
            )
        }
        return out
    }

    private suspend fun send(
        method: String,
        path: String,
        params: Map<String, String>,
        token: String,
        body: String?
    ): JSONObject =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val query = params.entries.joinToString("&") {
                it.key + "=" + URLEncoder.encode(it.value, "UTF-8")
            }
            val conn = URL(BASE + path + "?" + query).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.requestMethod = method
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Accept", "application/json")
                if (body != null) {
                    val bytes = body.toByteArray(Charsets.UTF_8)
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    conn.setFixedLengthStreamingMode(bytes.size)
                    conn.outputStream.use { it.write(bytes) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw apiError(code, text)
                if (text.isBlank()) JSONObject() else JSONObject(text)
            } catch (e: ApiException) {
                throw e
            } catch (e: IOException) {
                throw networkError(e)
            } finally {
                conn.disconnect()
            }
        }

    private suspend fun get(
        path: String,
        params: Map<String, String>,
        apiKey: String?,
        token: String? = null
    ): JSONObject =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val all = if (apiKey != null) params + ("key" to apiKey) else params
            val query = all.entries.joinToString("&") {
                it.key + "=" + URLEncoder.encode(it.value, "UTF-8")
            }
            val conn = URL(BASE + path + "?" + query).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.requestMethod = "GET"
                conn.setRequestProperty("Accept", "application/json")
                if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw apiError(code, body)
                JSONObject(body)
            } catch (e: ApiException) {
                throw e
            } catch (e: IOException) {
                throw networkError(e)
            } finally {
                conn.disconnect()
            }
        }

    private fun networkError(e: IOException): ApiException =
        ApiException(ApiErrors.NETWORK_MESSAGE, 0, ApiErrorKind.NETWORK, null, e)

    private fun apiError(code: Int, body: String): ApiException {
        val error = try {
            JSONObject(body).optJSONObject("error")
        } catch (_: org.json.JSONException) {
            null
        }
        val reason = error?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason")?.takeIf { it.isNotBlank() }
        val message = error?.optString("message")?.takeIf { it.isNotBlank() }
        return ApiException(
            ApiErrors.userMessage(code, reason, message),
            code,
            ApiErrors.classify(code, reason, message),
            reason
        )
    }
}
