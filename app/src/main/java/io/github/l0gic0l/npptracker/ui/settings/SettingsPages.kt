package io.github.l0gic0l.npptracker.ui.settings

import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.l0gic0l.npptracker.data.AccentColor
import io.github.l0gic0l.npptracker.data.AlertPrefs
import io.github.l0gic0l.npptracker.data.BIG_CHANGE
import io.github.l0gic0l.npptracker.data.Contrast
import io.github.l0gic0l.npptracker.data.Corners
import io.github.l0gic0l.npptracker.data.MotionSpeed
import io.github.l0gic0l.npptracker.data.MotionStyle
import io.github.l0gic0l.npptracker.data.PaletteStyle
import io.github.l0gic0l.npptracker.data.ThemeMode
import io.github.l0gic0l.npptracker.data.UiPrefs

/** One setting. The search looks through [title] and [words]. */
internal class SettingRow(val title: String, val words: String, val content: @Composable () -> Unit)

internal class SettingGroup(val title: String?, val rows: List<SettingRow>)

/**
 * One page of Settings: groups of rows, under a [preview] that shows what they do. [turn] is how far
 * round the color wheel the page's colors are from the theme's own.
 */
internal class SettingPage(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val turn: Float,
    val preview: (@Composable () -> Unit)? = null,
    val groups: List<SettingGroup>,
)

/** What the rows ask of the screen they are on. */
internal class SettingsActions(
    val change: (UiPrefs.() -> UiPrefs) -> Unit = {},
    val alerts: (AlertPrefs.() -> AlertPrefs) -> Unit = {},
    /** Switches alerts on or off, after Android was asked. */
    val allowAlerts: (Boolean) -> Unit = {},
    val reset: () -> Unit = {},
    val about: () -> Unit = {},
)

private class Rows(private val act: SettingsActions) {
    val list = mutableListOf<SettingRow>()

    fun row(title: String, words: String = "", content: @Composable () -> Unit) {
        list += SettingRow(title, words, content)
    }

    fun switch(title: String, subtitle: String?, icon: ImageVector, on: Boolean, set: UiPrefs.(Boolean) -> UiPrefs) =
        row(title, subtitle.orEmpty()) { SwitchRow(title, subtitle, icon, on) { v -> act.change { set(v) } } }

    fun <T> choice(
        title: String, icon: ImageVector, options: List<T>, current: T, label: (T) -> String,
        subtitle: String? = null, icons: List<ImageVector>? = null, set: UiPrefs.(T) -> UiPrefs,
    ) = row(title, subtitle.orEmpty() + " " + options.joinToString(" ", transform = label)) {
        ChoiceRow(title, subtitle, icon, options.map(label), options.indexOf(current), icons) { i -> act.change { set(options[i]) } }
    }

    fun action(title: String, subtitle: String?, icon: ImageVector, onClick: () -> Unit) = row(title, subtitle.orEmpty()) { ActionRow(title, subtitle, icon, onClick) }
}

/** Every page with the current values, built again whenever one of them changes. */
internal fun settingsPages(p: UiPrefs, alerts: AlertPrefs, starred: Int, act: SettingsActions): List<SettingPage> {
    fun group(title: String? = null, build: Rows.() -> Unit) = SettingGroup(title, Rows(act).apply(build).list)
    // Wallpaper colors came with Android 12.
    val hasWallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return listOf(
        SettingPage(
            "look", "Look", "Theme, colors, contrast and corners", Icons.Rounded.Palette, 112f, { LookPreview() },
            listOf(
                group("Color") {
                    choice("Theme", Icons.Rounded.BrightnessMedium, ThemeMode.entries, p.theme, { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                        icons = listOf(Icons.Rounded.BrightnessMedium, Icons.Rounded.LightMode, Icons.Rounded.DarkMode)) { copy(theme = it) }
                    if (hasWallpaper) switch("Dynamic color", "Colors from your wallpaper", Icons.Rounded.Wallpaper, p.dynamicColor) { copy(dynamicColor = it) }
                    row("Accent color", AccentColor.entries.joinToString(" ") { it.label } + " hue") {
                        AccentRow(p.accent, p.customHue, enabled = !(p.dynamicColor && hasWallpaper), onPick = { a -> act.change { copy(accent = a) } }, onHue = { h -> act.change { copy(customHue = h) } })
                    }
                    choice("Palette", Icons.Rounded.ColorLens, PaletteStyle.entries, p.palette, PaletteStyle::label, "How colorful everything is. Full, reduced and offline keep their colors.") { copy(palette = it) }
                    choice("Contrast", Icons.Rounded.Contrast, Contrast.entries, p.contrast, Contrast::label) { copy(contrast = it) }
                    switch("Pure black", "Black background in the dark theme", Icons.Rounded.InvertColors, p.pureBlack) { copy(pureBlack = it) }
                },
                group("Shapes") { choice("Corners", Icons.Rounded.RoundedCorner, Corners.entries, p.corners, Corners::label) { copy(corners = it) } },
            ),
        ),
        SettingPage(
            "motion", "Motion", "Springs, their speed, and less of it all", Icons.Rounded.Animation, 45f, { MotionPreview(p) },
            listOf(
                group {
                    choice("Movement", Icons.Rounded.Gesture, MotionStyle.entries, p.motion, MotionStyle::label, "Springs that overshoot, or glide to a stop") { copy(motion = it) }
                    choice("Speed", Icons.Rounded.Speed, MotionSpeed.entries, p.motionSpeed, MotionSpeed::label) { copy(motionSpeed = it) }
                    switch("Reduce motion", "Turns off everything that moves only for its looks", Icons.Rounded.Animation, p.reduceMotion) { copy(reduceMotion = it) }
                },
            ),
        ),
        SettingPage(
            "alerts", "Alerts", "A notification when a unit goes offline or comes back", Icons.Rounded.Notifications, 160f,
            groups = listOf(
                group {
                    val what = "When a unit goes offline, comes back or changes by $BIG_CHANGE points or more. The app looks for the day's NRC report every few hours."
                    row("Daily alerts", "$what notifications") { SwitchRow("Daily alerts", what, Icons.Rounded.Notifications, alerts.on, onChange = act.allowAlerts) }
                    val scope = if (alerts.everyUnit) "All units in the report" else if (starred == 0) "Star a unit on its page to hear about it" else if (starred == 1) "1 starred unit" else "$starred starred units"
                    row("Units to follow", "starred every unit") {
                        ChoiceRow("Units to follow", scope, Icons.Rounded.Star, listOf("Starred", "Every unit"), if (alerts.everyUnit) 1 else 0) { i -> act.alerts { copy(everyUnit = i == 1) } }
                    }
                },
            ),
        ),
        SettingPage(
            "about", "About and reset", "Where the numbers come from, or start afresh", Icons.Rounded.Info, 20f,
            groups = listOf(
                group {
                    action("About NPP Tracker", "The NRC report, and how to read it", Icons.Rounded.Info, act.about)
                    action("Reset settings", "The look and motion back to their defaults. Your starred units and alerts stay.", Icons.Rounded.SettingsBackupRestore, act.reset)
                },
            ),
        ),
    )
}
