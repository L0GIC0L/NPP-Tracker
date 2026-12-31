package io.github.l0gic0l.npptracker.widget

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.testing.unit.hasStartActivityClickAction
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasTextEqualTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.l0gic0l.npptracker.data.AlertStore
import io.github.l0gic0l.npptracker.data.DailyPower
import io.github.l0gic0l.npptracker.data.PowerStatus
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.ui.writeSampleReport
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "xhdpi")
class FleetWidgetTest {
    private val context: Application get() = ApplicationProvider.getApplicationContext()
    private val day = LocalDate.of(2026, 12, 23)

    private fun unit(name: String, power: Int) = ReactorUnit(name, null, listOf(DailyPower(day, power)))

    private val now = FleetNow.of(listOf(unit("A", 100), unit("B", 60), unit("C", 0), unit("D", 100)), setOf("A", "C"))!!

    @Test fun theReportIsSummedUpWithTheStarredThatRunTheLeastFirst() {
        assertEquals(3, now.online)
        assertEquals(4, now.total)
        assertEquals(mapOf(PowerStatus.FULL to 2, PowerStatus.REDUCED to 1, PowerStatus.OFFLINE to 1), now.counts)
        assertEquals(listOf("C", "A"), now.starred.map { it.name })
        assertNull(FleetNow.of(emptyList(), emptySet()))
    }

    @Test fun aStarredUnitOpensFromTheWidget() = runGlanceAppWidgetUnitTest {
        setContext(context)
        setAppWidgetSize(DpSize(300.dp, 120.dp))
        provideComposable { FleetWidgetContent(now) }
        for (text in listOf("3", "of 4 units on", "C", "0%", "A", "100%")) onNode(hasTextEqualTo(text)).assertExists()
        onNode(hasStartActivityClickAction(FleetWidget.open(context, "C"))).assertExists()
        assertFalse(FleetWidget.open(context, "A").filterEquals(FleetWidget.open(context, "C")))
    }

    @Test fun withoutAReportItSaysWhatToDo() = runGlanceAppWidgetUnitTest {
        setContext(context)
        setAppWidgetSize(DpSize(130.dp, 60.dp))
        provideComposable { FleetWidgetContent(null) }
        onNode(hasTextEqualTo("Open the app once to get the report.")).assertExists()
    }

    /** As a launcher would draw it, from the report on the phone. */
    @Test fun theWidgetDrawsTheKeptReport() = runBlocking {
        writeSampleReport(context)
        context.getSharedPreferences(AlertStore.FILE, Context.MODE_PRIVATE).edit().putStringSet(AlertStore.STARRED, setOf("Palisades", "Braidwood 2", "Vogtle 4", "Watts Bar 1")).commit()
        for ((name, size) in mapOf("wide" to DpSize(320.dp, 130.dp), "square" to DpSize(150.dp, 118.dp), "high" to DpSize(170.dp, 240.dp), "tiny" to DpSize(130.dp, 56.dp))) {
            val frame = FrameLayout(context)
            frame.addView(FleetWidget().compose(context, size = size).apply(context, frame))
            val d = context.resources.displayMetrics.density
            val w = (size.width.value * d).toInt(); val h = (size.height.value * d).toInt()
            frame.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            frame.layout(0, 0, w, h)
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { frame.draw(Canvas(it)) }.captureRoboImage("src/test/screenshots/widget-$name.png")
            assertTrue("$name: ${texts(frame)}", texts(frame).any { "87" in it })
        }
    }

    private fun texts(v: View): List<String> = when (v) {
        is TextView -> listOf(v.text.toString())
        is ViewGroup -> (0 until v.childCount).flatMap { texts(v.getChildAt(it)) }
        else -> emptyList()
    }
}
