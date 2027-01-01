package io.github.l0gic0l.npptracker.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/**
 * A list that is curated by hand in `app/src/main/assets`. The app also downloads the latest
 * copy of the file from the repository, so edits on GitHub reach installed apps without a new
 * release. Whichever copy was reviewed more recently is used.
 */
class CuratedFile<T>(
    private val context: Context,
    private val name: String,
    private val updated: (T) -> LocalDate,
    private val parse: (String) -> T,
) {
    private val cacheFile = File(context.filesDir, name)

    suspend fun load(): T = withContext(Dispatchers.IO) {
        val bundled = parse(context.assets.open(name).bufferedReader().use { it.readText() })
        newer(bundled, runCatching { parse(cacheFile.readText()) }.getOrNull())
    }

    /** Downloads the latest file. Returns null if it could not be fetched or read. */
    suspend fun download(): T? = withContext(Dispatchers.IO) {
        runCatching {
            val text = httpGet(REMOTE_FOLDER + name)
            parse(text).also { writeAtomically(cacheFile, text) }
        }.getOrNull()
    }

    /** [latest], unless it is missing or was reviewed before [current]. */
    fun newer(current: T, latest: T?): T =
        if (latest != null && !updated(latest).isBefore(updated(current))) latest else current

    private companion object {
        const val REMOTE_FOLDER = "https://raw.githubusercontent.com/L0GIC0L/NPP-Tracker/main/app/src/main/assets/"
    }
}
