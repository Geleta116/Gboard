package com.customkeyboard.app.core

import org.json.JSONObject
import java.net.URI
import java.net.URISyntaxException
import java.net.URLEncoder

enum class MediaKind(val path: String) { GIF("gifs"), STICKER("stickers") }

data class MediaItem(
    val id: String,
    val title: String,
    val previewUrl: String,
    val sendUrl: String,
    val width: Int,
    val height: Int,
)

enum class MediaError { NO_KEY, INVALID_KEY, RATE_LIMITED, NETWORK, BAD_RESPONSE }

sealed interface MediaResult {
    data class Success(val items: List<MediaItem>) : MediaResult
    data class Failure(val error: MediaError) : MediaResult
}

/** GIPHY request building and response parsing. Responses are untrusted and validated here. */
object GiphyApi {
    private const val BASE = "https://api.giphy.com/v1/"
    private const val RATING = "pg-13"
    const val MAX_QUERY_LENGTH = 50
    private val KEY_PATTERN = Regex("^[A-Za-z0-9]{16,64}$")
    private val ID_PATTERN = Regex("^[A-Za-z0-9]{1,64}$")

    fun isValidKey(key: String): Boolean = KEY_PATTERN.matches(key)

    fun requestUrl(kind: MediaKind, query: String?, apiKey: String, limit: Int = 36): String {
        fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
        val q = query?.trim()?.take(MAX_QUERY_LENGTH).orEmpty()
        val common = "api_key=${enc(apiKey)}&limit=$limit&rating=$RATING"
        return if (q.isEmpty()) {
            "$BASE${kind.path}/trending?$common"
        } else {
            "$BASE${kind.path}/search?$common&lang=en&q=${enc(q)}"
        }
    }

    fun errorForStatus(code: Int): MediaError? = when (code) {
        in 200..299 -> null
        401, 403 -> MediaError.INVALID_KEY
        429 -> MediaError.RATE_LIMITED
        else -> MediaError.BAD_RESPONSE
    }

    /** @throws org.json.JSONException if [json] is not a JSON object. */
    fun parse(json: String): List<MediaItem> {
        val data = JSONObject(json).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { i -> data.optJSONObject(i)?.let(::parseItem) }
    }

    private fun parseItem(o: JSONObject): MediaItem? {
        val id = o.optString("id")
        if (!ID_PATTERN.matches(id)) return null
        val images = o.optJSONObject("images") ?: return null
        val preview = images.optJSONObject("fixed_width_downsampled") ?: images.optJSONObject("fixed_width") ?: return null
        val send = images.optJSONObject("downsized") ?: images.optJSONObject("fixed_width") ?: return null
        val previewUrl = preview.optString("url")
        val sendUrl = send.optString("url")
        if (!isTrustedMediaUrl(previewUrl) || !isTrustedMediaUrl(sendUrl)) return null
        return MediaItem(
            id = id,
            title = o.optString("title").take(100),
            previewUrl = previewUrl,
            sendUrl = sendUrl,
            width = preview.optString("width").toIntOrNull() ?: 0,
            height = preview.optString("height").toIntOrNull() ?: 0,
        )
    }

    /** Only HTTPS URLs on giphy.com hosts are downloaded. */
    fun isTrustedMediaUrl(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (e: URISyntaxException) {
            return false
        }
        val host = uri.host ?: return false
        return uri.scheme == "https" && (host == "giphy.com" || host.endsWith(".giphy.com"))
    }
}
