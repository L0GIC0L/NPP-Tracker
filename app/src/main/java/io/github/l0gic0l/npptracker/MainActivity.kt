package io.github.l0gic0l.npptracker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import io.github.l0gic0l.npptracker.ui.NppApp
import io.github.l0gic0l.npptracker.ui.NppViewModel
import io.github.l0gic0l.npptracker.ui.motion.AnimationSpeed

class MainActivity : ComponentActivity() {
    private val model: NppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AnimationSpeed.refresh(this)
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { NppApp(model) }
        // Not again when the activity is made anew.
        if (savedInstanceState == null) open(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    /** A notification about one unit opens it. */
    private fun open(intent: Intent) {
        intent.getStringExtra(UNIT)?.let(model::showUnit)
    }

    override fun onStart() {
        super.onStart()
        AnimationSpeed.refresh(this)
    }

    companion object {
        const val UNIT = "unit"
    }
}
