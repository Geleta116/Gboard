package com.customkeyboard.app.media

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Serves downloaded GIFs to the app being typed in. Not exported: apps only get access
 * through the one-off read grant attached by InputConnection.commitContent.
 */
class MediaProvider : ContentProvider() {

    override fun onCreate() = true

    override fun getType(uri: Uri): String = MIME_GIF

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw SecurityException("Read-only")
        return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?,
    ): Cursor {
        val file = fileFor(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val row = columns.map {
            when (it) {
                OpenableColumns.DISPLAY_NAME -> file.name
                OpenableColumns.SIZE -> file.length()
                else -> null
            }
        }
        return MatrixCursor(columns).apply { addRow(row) }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) =
        throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) =
        throw UnsupportedOperationException()

    private fun fileFor(uri: Uri): File {
        val name = uri.lastPathSegment
        if (uri.pathSegments.size != 1 || name == null || !NAME_PATTERN.matches(name)) {
            throw FileNotFoundException("Unknown media")
        }
        val file = File(mediaDir(requireNotNull(context)), name)
        if (!file.isFile) throw FileNotFoundException("Unknown media")
        return file
    }

    companion object {
        const val MIME_GIF = "image/gif"
        private val NAME_PATTERN = Regex("^[a-z]+_[A-Za-z0-9]{1,64}\\.gif$")
        private const val MAX_AGE_MS = 24 * 60 * 60 * 1000L

        fun mediaDir(context: Context) = File(context.cacheDir, "media")

        fun uriFor(context: Context, file: File): Uri =
            Uri.Builder().scheme("content").authority("${context.packageName}.media").appendPath(file.name).build()

        /** Writes [bytes] to the media cache; [id] must already be validated (alphanumeric). */
        fun save(context: Context, kind: String, id: String, bytes: ByteArray): File {
            val name = "${kind}_$id.gif"
            require(NAME_PATTERN.matches(name)) { "Invalid media name" }
            val dir = mediaDir(context)
            if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Cannot create media cache")
            val target = File(dir, name)
            val temp = File(dir, "$name.tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(target)) throw IOException("Cannot store media")
            return target
        }

        /** Deletes cached media older than a day. */
        fun pruneOld(context: Context, now: Long) {
            mediaDir(context).listFiles()?.filter { now - it.lastModified() > MAX_AGE_MS }?.forEach { it.delete() }
        }
    }
}
