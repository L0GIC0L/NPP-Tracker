package io.github.l0gic0l.npptracker.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import io.github.l0gic0l.npptracker.ui.components.formatMonth
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.l0gic0l.npptracker.data.AccentColor
import io.github.l0gic0l.npptracker.data.AlertPrefs
import io.github.l0gic0l.npptracker.data.Corners
import io.github.l0gic0l.npptracker.data.EventReports
import io.github.l0gic0l.npptracker.data.PaletteStyle
import io.github.l0gic0l.npptracker.data.ThemeMode
import io.github.l0gic0l.npptracker.data.UiPrefs
import io.github.l0gic0l.npptracker.data.licenses
import io.github.l0gic0l.npptracker.ui.adaptive.Fold
import java.io.File
import java.time.format.DateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole app on a made-up report. With -Proborazzi.test.record=true it leaves pictures in src/test/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class AppTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var model: NppViewModel

    private fun open(prefs: UiPrefs = UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false), fold: Fold = Fold(), earlier: Int = 0, page: (String) -> String = { "" }) {
        writeSampleReport(compose.activity.application, earlier)
        // A factory of its own: the usual one keeps the Application of the first test for all of them.
        model = ViewModelProvider(compose.activity, viewModelFactory { initializer { NppViewModel(compose.activity.application) } })[NppViewModel::class.java]
        model.events = EventReports(page)
        model.changeLook { prefs }
        compose.setContent { NppApp(model, fold) }
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); model.state.value.units.isNotEmpty() }
        compose.waitForIdle()
    }

    private fun go(tab: String) {
        compose.onAllNodesWithText(tab).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun picture(name: String) = captureScreenRoboImage("src/test/screenshots/$name.png")

    private fun tour(name: String, prefs: UiPrefs) {
        open(prefs)
        picture("$name-units")
        go("Overview")
        picture("$name-overview")
        go("Restarts")
        picture("$name-restarts")
        go("Settings")
        picture("$name-settings")
        go("Look")
        picture("$name-look")
    }

    @Test fun light() = tour("light", UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false))

    @Test fun dark() = tour("dark", UiPrefs(theme = ThemeMode.DARK, dynamicColor = false))

    @Test fun another() = tour("another", UiPrefs(theme = ThemeMode.DARK, dynamicColor = false, pureBlack = true, accent = AccentColor.RED, palette = PaletteStyle.PLAYFUL, corners = Corners.SHARP))

    @Test
    fun aUnitOpensFromTheOverview() {
        open()
        go("Overview")
        val name = model.state.value.units.first { it.power == 0 }.name
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(name))
        compose.onAllNodesWithText(name).onFirst().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Power history").assertExists()
        picture("light-unit")
    }

    @Test
    fun anOfflineUnitSaysWhatItsPlantReported() {
        val sample = javaClass.getResource("/events-2026-12-29.html")!!.readText()
        // The report of Hope Creek, moved to the first unit that is off in the made-up days.
        var moved = ""
        open(page = { moved })
        val units = model.state.value.units.filter { it.power == 0 && !it.streakCoversHistory }
        val told = units.first()
        val silent = units.last()
        val since = told.history[told.history.size - told.streakDays].date
        val number = told.name.takeLastWhile { it.isDigit() }.ifEmpty { "1" }
        moved = sample.replace("Hope Creek<br", told.name.trimEnd { it.isDigit() || it == ' ' } + "<br").replace("12/28/2026", since.format(DateTimeFormatter.ofPattern("MM/dd/yyyy"))).replace("<td>1</td>", "<td>$number</td>")
        fun show(name: String) {
            compose.runOnUiThread { model.showUnit(name) }
            compose.waitForIdle()
            compose.waitUntil(10_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("Why it is offline").fetchSemanticsNodes().isNotEmpty() }
        }
        show(told.name)
        compose.waitUntil(10_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("PLANT SHUTDOWN", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        picture("light-reason")
        compose.onNodeWithText("Read the report").performScrollTo().assertIsDisplayed()
        show(silent.name)
        compose.waitUntil(10_000) { shadowOf(Looper.getMainLooper()).idle(); compose.onAllNodesWithText("No event report around", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        picture("light-reason-none")
    }

    @Test
    fun aStateOnTheMapShowsItsUnits() {
        open()
        go("Overview")
        val illinois = model.state.value.units.filter { it.reactor?.state == "IL" }
        val page = compose.onAllNodes(hasScrollAction()).onFirst()
        page.performScrollToNode(hasText("By state"))
        page.performTouchInput { swipeUp(startY = height * 0.9f, endY = height * 0.2f, durationMillis = 1_000) }
        compose.waitForIdle()
        compose.onNodeWithText("Tap a state to see its units.").assertExists()
        compose.onNode(hasContentDescription("Illinois, ${illinois.size} units", substring = true)).performClick()
        compose.waitForIdle()
        picture("light-map")
        compose.onNodeWithText("Illinois · IL").assertExists()
        compose.onAllNodesWithText(illinois.first().name).onFirst().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Power history").assertExists()
    }

    @Test
    fun rankingsListRunsFullPowerAndOperators() {
        open()
        go("Overview")
        val page = compose.onAllNodes(hasScrollAction()).onFirst()
        page.performScrollToNode(hasText("Longest runs"))
        page.performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.5f, durationMillis = 1_000) }
        compose.waitForIdle()
        go("Full power")
        compose.onAllNodesWithText("days at full power", substring = true).onFirst().assertExists()
        go("Operators")
        compose.onNodeWithText("Constellation Energy Generation", substring = true).assertExists()
        picture("light-rankings")
    }

    @Test
    fun twoUnitsShareAChart() {
        open()
        val (first, second) = model.state.value.units.filter { it.power == 0 }.map { it.name }
        model.showUnit(first)
        compose.waitForIdle()
        compose.onNodeWithText("Compare with another unit").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Search units").performTextInput(second)
        compose.waitForIdle()
        picture("light-compare-pick")
        compose.onAllNodesWithText(second).fetchSemanticsNodes().size.let { compose.onAllNodesWithText(second)[it - 1].performClick() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Compared with $second", substring = true).assertExists()
        compose.onNodeWithText("Stop comparing").performScrollTo()
        picture("light-compare")
        go("Stop comparing")
        compose.onNodeWithText("Compare with another unit").assertExists()
    }

    @Test
    fun aDayInTheCalendarListsItsUnits() {
        open()
        go("Overview")
        val page = compose.onAllNodes(hasScrollAction()).onFirst()
        page.performScrollToNode(hasText("Units offline each day"))
        page.performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.4f, durationMillis = 1_000) }
        compose.waitForIdle()
        val last = model.state.value.reportDate!!
        val month = compose.onNode(hasContentDescription(last.formatMonth() + ",", substring = true))
        val label = 60 * compose.density.density
        month.performTouchInput { click(Offset(label + (width - label) * (last.dayOfMonth - 0.5f) / 31, height / 2f)) }
        compose.waitForIdle()
        val off = model.state.value.units.count { it.power == 0 }
        compose.onNodeWithText("$off units offline on ", substring = true).assertExists()
        picture("light-outages")
    }

    @Test
    fun licensesListTheNextToEnd() {
        open()
        go("Overview")
        val page = compose.onAllNodes(hasScrollAction()).onFirst()
        page.performScrollToNode(hasText("Licenses"))
        page.performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.58f, durationMillis = 1_000) }
        compose.waitForIdle()
        val first = licenses(model.state.value.units).first()
        compose.onAllNodesWithText(first.unit.name).onFirst().assertExists()
        picture("light-licenses")
    }

    @Test
    fun theChartAndItsDaysCanBeShared() {
        open()
        val name = "Arkansas Nuclear 1"
        model.showUnit(name)
        compose.waitForIdle()
        fun shared(choice: String): Pair<Intent, File> {
            compose.onNodeWithText("Share").performScrollTo().performClick()
            compose.waitForIdle()
            compose.onNodeWithText(choice).performClick()
            var chooser: Intent? = null
            compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); chooser = shadowOf(compose.activity).nextStartedActivity ?: chooser; chooser != null }
            return chooser!!.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!! to File(compose.activity.cacheDir, "shared").listFiles()!!.single()
        }
        val (csv, table) = shared("Days as a CSV file")
        assertEquals("text/csv", csv.type)
        assertEquals(366, table.readLines().size)
        assertEquals("Date,$name (%)", table.readLines().first())
        picture("light-share")
        // Nothing is drawn in a test by itself, and picture() does nothing where none are recorded.
        compose.runOnUiThread { compose.activity.window.decorView.run { draw(Canvas(Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888))) } }
        val (png, file) = shared("Chart as a picture")
        assertEquals("image/png", png.type)
        file.copyTo(File("src/test/screenshots/light-shared.png"), overwrite = true)
        assertTrue(BitmapFactory.decodeFile(file.path).width > 500)
    }

    @Test
    fun aLongListShowsAllOfItOnceAsked() {
        open()
        go("Overview")
        val offline = model.state.value.units.filter { it.power == 0 }.sortedByDescending { it.streakDays }
        val page = compose.onAllNodes(hasScrollAction()).onFirst()
        page.performScrollToNode(hasText("Show all ${offline.size}"))
        compose.onAllNodesWithText(offline.last().name).assertCountEquals(0)
        go("Show all ${offline.size}")
        page.performScrollToNode(hasText(offline.last().name))
        compose.onAllNodesWithText(offline.last().name).onFirst().assertExists()
        // The overview keeps its place while another screen is shown.
        go("Restarts")
        go("Overview")
        compose.onAllNodesWithText(offline.last().name).onFirst().assertExists()
    }

    @Test
    fun newReactorsFollowTheRestarts() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false))
        go("Restarts")
        val page = compose.onAllNodes(hasScrollAction()).onFirst()
        page.performScrollToNode(hasText("Pioneer Units 1 and 2"))
        compose.onNodeWithText("Limited work authorization under review").assertExists()
        compose.onAllNodesWithText("Show timeline").onFirst().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hide timeline").assertExists()
        picture("light-new-reactors")
        page.performScrollToNode(hasText("Construction permit issued Sep 28, 2026"))
        compose.waitForIdle()
        picture("light-new-permits")
    }

    @Test
    fun withReducedMotionEverythingIsThereAtOnce() {
        compose.mainClock.autoAdvance = false
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Arkansas Nuclear 1").assertIsDisplayed()
    }

    @Test
    fun settingsChangeTheLookAndAreKept() {
        open()
        go("Settings")
        go("Look")
        compose.onNodeWithText("Dark").performScrollTo().performClick()
        compose.onNodeWithText("Sharp").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(ThemeMode.DARK, model.look.value.theme)
        assertEquals(Corners.SHARP, model.look.value.corners)
        // As after the app was closed.
        assertEquals(model.look.value, NppViewModel(compose.activity.application).look.value)
    }

    @Test
    fun accentsWaitForDynamicColorToGoOff() {
        open(UiPrefs(theme = ThemeMode.LIGHT))
        go("Settings")
        go("Look")
        compose.onNodeWithContentDescription("Teal").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Dynamic color").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Teal").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccentColor.TEAL, model.look.value.accent)
    }

    @Test
    fun theSearchFindsASettingAndChangesIt() {
        open()
        go("Settings")
        go("Search settings")
        compose.onNode(hasSetTextAction()).performTextInput("reduce mot")
        compose.onNodeWithText("Reduce motion").performClick()
        compose.waitForIdle()
        assertTrue(model.look.value.reduceMotion)
        picture("light-search")
    }

    @Test
    fun resetAsksFirst() {
        open()
        model.toggleStar(model.state.value.units.first().name)
        go("Settings")
        go("About and reset")
        go("Reset settings")
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        assertEquals(UiPrefs(), model.look.value)
        assertEquals(1, model.state.value.starred.size)
    }

    @Test
    fun backGoesThroughSettingsToTheUnits() {
        open()
        go("Settings")
        go("Motion")
        picture("light-motion")
        fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }.also { compose.waitForIdle() }
        back()
        compose.onNodeWithText("Search settings").assertIsDisplayed()
        back()
        compose.onNodeWithText("Search units, states, operators").assertIsDisplayed()
    }

    @Test
    fun alertsAreSwitchedOnAndKept() {
        // On a phone it starts by itself.
        if (!WorkManager.isInitialized()) WorkManager.initialize(compose.activity.application, Configuration.Builder().build())
        open()
        model.toggleStar(model.state.value.units.first().name)
        go("Settings")
        go("Alerts")
        compose.onNodeWithText("1 starred unit").assertIsDisplayed()
        go("Daily alerts")
        go("Every unit")
        assertEquals(AlertPrefs(on = true, everyUnit = true), model.alerts.value)
        assertEquals(model.alerts.value, NppViewModel(compose.activity.application).alerts.value)
        picture("light-alerts")
    }

    @Test
    fun aNotificationOpensItsUnit() {
        open()
        go("Settings")
        model.showUnit("Arkansas Nuclear 1")
        compose.waitForIdle()
        compose.onNodeWithText("Power history").assertExists()
        assertEquals(null, model.asked.value)
    }

    @Test
    fun moreThanAYearCanBeChosenOnceItIsKept() {
        open(earlier = 200)
        go("Overview")
        go("All")
        picture("light-all-days")
        assertEquals(565, model.state.value.units.first().history.size)
    }

    @Test
    fun theAboutDialogOpensFromSettings() {
        open()
        go("Settings")
        go("About and reset")
        compose.onAllNodesWithText("About NPP Tracker").onFirst().performClick()
        compose.onNodeWithText("NRC report").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w841dp-h701dp-xhdpi")
    fun cardsKeepClearOfAHingeInTheMiddle() {
        // 841 dp at two pixels each, with a hinge of 20 pixels.
        val hinge = Rect(831f, 0f, 851f, 1402f)
        open(fold = Fold(book = true, hinge = hinge))
        go("Overview")
        val left = compose.onNodeWithText("Fleet status").fetchSemanticsNode().boundsInWindow
        val right = compose.onAllNodesWithText("Offline ·", substring = true).fetchSemanticsNodes().map { it.boundsInWindow }.maxBy { it.left } // the other one is in the legend
        assertTrue("$left", left.right <= hinge.left)
        assertTrue("$right", right.left >= hinge.right)
        picture("book-overview")
        go("Settings")
        go("Look")
        picture("book-look")
    }

    @Test
    @Config(qualifiers = "w701dp-h841dp-xhdpi")
    fun settingsKeepClearOfAHingeAcross() {
        val hinge = Rect(0f, 831f, 1402f, 851f)
        open(fold = Fold(tabletop = true, hinge = hinge))
        go("Settings")
        go("Look")
        val rows = compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().maxOf { it.boundsInWindow.top }
        assertTrue("$rows", rows >= hinge.bottom)
        picture("tabletop-look")
    }
}
