package com.customkeyboard.app.media

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.customkeyboard.app.core.GiphyApi
import com.customkeyboard.app.core.MediaError
import com.customkeyboard.app.core.MediaKind
import com.customkeyboard.app.core.MediaResult
import org.json.JSONException
import java.io.IOException
import java.util.concurrent.Executor

class GiphyClient(private val executor: Executor) {
    private val main = Handler(Looper.getMainLooper())

    /** Fetches trending items (null/blank [query]) or search results; [onResult] runs on the main thread. */
    fun fetch(kind: MediaKind, query: String?, apiKey: String, onResult: (MediaResult) -> Unit) {
        if (apiKey.isBlank()) {
            onResult(MediaResult.Failure(MediaError.NO_KEY))
            return
        }
        executor.execute {
            val result = try {
                val body = Http.get(GiphyApi.requestUrl(kind, query, apiKey), MAX_JSON_BYTES)
                MediaResult.Success(GiphyApi.parse(String(body, Charsets.UTF_8)))
            } catch (e: Http.HttpStatusException) {
                MediaResult.Failure(GiphyApi.errorForStatus(e.code) ?: MediaError.BAD_RESPONSE)
            } catch (e: JSONException) {
                Log.w(TAG, "GIPHY returned malformed JSON")
                MediaResult.Failure(MediaError.BAD_RESPONSE)
            } catch (e: IOException) {
                // The request URL holds the API key, so only the exception type is logged.
                Log.w(TAG, "GIPHY request failed: ${e.javaClass.simpleName}")
                MediaResult.Failure(MediaError.NETWORK)
            }
            main.post { onResult(result) }
        }
    }

    private companion object {
        const val TAG = "GiphyClient"
        const val MAX_JSON_BYTES = 2 * 1024 * 1024
    }
}
