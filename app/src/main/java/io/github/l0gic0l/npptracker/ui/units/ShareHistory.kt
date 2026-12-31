package io.github.l0gic0l.npptracker.ui.units

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.DailyPower
import java.io.File
import java.time.LocalDate

/** The days of [name] as a table, with a second column for the unit it is compared with. */
internal fun historyCsv(name: String, days: List<DailyPower>, otherName: String? = null, other: List<DailyPower> = emptyList()): String {
    fun cell(text: String) = if (text.any { it in ",\"\n" }) "\"" + text.replace("\"", "\"\"") + "\"" else text
    val beside: Map<LocalDate, Int> = other.associate { it.date to it.power }
    return buildString {
        append("Date,").append(cell("$name (%)"))
        if (otherName != null) append(',').append(cell("$otherName (%)"))
        append("\r\n")
        for (day in days) {
            append(day.date).append(',').append(day.power)
            if (otherName != null) append(',').append(beside[day.date] ?: "")
            append("\r\n")
        }
    }
}

/** [chart] on [background], with [title] and [line] above it, as a picture that says what it shows once it has left the app. */
internal fun titled(chart: Bitmap, title: String, line: String, background: Int, ink: Int, density: Float): Bitmap {
    val edge = 20 * density
    val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 22 * density; typeface = Typeface.DEFAULT_BOLD }
    val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 13 * density }
    val width = chart.width + 2 * edge
    for (paint in listOf(big to title, small to line)) paint.first.textSize *= minOf(1f, (width - 2 * edge) / paint.first.measureText(paint.second).coerceAtLeast(1f))
    val top = 76 * density
    val picture = Bitmap.createBitmap(width.toInt(), (top + chart.height + edge).toInt(), Bitmap.Config.ARGB_8888)
    Canvas(picture).apply {
        drawColor(background)
        drawText(title, edge, 38 * density, big)
        drawText(line, edge, 60 * density, small)
        drawBitmap(chart, edge, top, null)
    }
    return picture
}

/** Hands a file to another app. It lies in the cache, and only the last one is kept. */
internal fun share(context: Context, fileName: String, type: String, write: (File) -> Unit) {
    val folder = File(context.cacheDir, "shared").apply { deleteRecursively(); mkdirs() }
    val file = File(folder, fileName).also(write)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.shared", file)
    val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(fileName, uri)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share)))
}

internal fun fileName(name: String, days: List<DailyPower>, ending: String): String =
    name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') + "-" + days.last().date + "." + ending
