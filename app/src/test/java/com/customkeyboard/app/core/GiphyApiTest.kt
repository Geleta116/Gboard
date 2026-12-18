package com.customkeyboard.app.core

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GiphyApiTest {
    private fun item(id: String, previewUrl: String, sendUrl: String) = """
        {"id":"$id","title":"Cat GIF","images":{
          "fixed_width_downsampled":{"url":"$previewUrl","width":"200","height":"150"},
          "downsized":{"url":"$sendUrl"}}}
    """

    @Test
    fun `builds trending and search urls with encoded query`() {
        assertEquals(
            "https://api.giphy.com/v1/gifs/trending?api_key=KEY&limit=36&rating=pg-13",
            GiphyApi.requestUrl(MediaKind.GIF, null, "KEY"),
        )
        val search = GiphyApi.requestUrl(MediaKind.STICKER, "  thank you & bye ", "KEY")
        assertTrue(search.startsWith("https://api.giphy.com/v1/stickers/search?"))
        assertTrue(search.endsWith("&q=thank+you+%26+bye"))
        assertEquals(GiphyApi.requestUrl(MediaKind.GIF, "  ", "KEY"), GiphyApi.requestUrl(MediaKind.GIF, null, "KEY"))
    }

    @Test
    fun `parses valid items and drops untrusted ones`() {
        val json = """{"data":[
            ${item("abc123", "https://media1.giphy.com/a.gif", "https://media2.giphy.com/b.gif")},
            ${item("bad", "http://media1.giphy.com/a.gif", "https://media2.giphy.com/b.gif")},
            ${item("evil", "https://evil.example.com/a.gif", "https://media2.giphy.com/b.gif")},
            ${item("../x", "https://media1.giphy.com/a.gif", "https://media2.giphy.com/b.gif")},
            {"id":"noimages"}
        ]}"""
        val items = GiphyApi.parse(json)
        assertEquals(listOf("abc123"), items.map { it.id })
        assertEquals(200, items[0].width)
        assertEquals("https://media2.giphy.com/b.gif", items[0].sendUrl)
    }

    @Test
    fun `missing data array gives no items`() {
        assertEquals(emptyList<MediaItem>(), GiphyApi.parse("""{"meta":{}}"""))
    }

    @Test(expected = JSONException::class)
    fun `malformed json throws`() {
        GiphyApi.parse("not json")
    }

    @Test
    fun `maps http status codes to errors`() {
        assertNull(GiphyApi.errorForStatus(200))
        assertEquals(MediaError.INVALID_KEY, GiphyApi.errorForStatus(401))
        assertEquals(MediaError.INVALID_KEY, GiphyApi.errorForStatus(403))
        assertEquals(MediaError.RATE_LIMITED, GiphyApi.errorForStatus(429))
        assertEquals(MediaError.BAD_RESPONSE, GiphyApi.errorForStatus(500))
    }

    @Test
    fun `validates key format and media hosts`() {
        assertTrue(GiphyApi.isValidKey("abcDEF1234567890abcDEF1234567890"))
        assertFalse(GiphyApi.isValidKey("short"))
        assertFalse(GiphyApi.isValidKey("has spaces in the key 12345"))
        assertTrue(GiphyApi.isTrustedMediaUrl("https://i.giphy.com/x.gif"))
        assertFalse(GiphyApi.isTrustedMediaUrl("https://giphy.com.evil.net/x.gif"))
        assertFalse(GiphyApi.isTrustedMediaUrl("not a url"))
    }
}
