package com.weekstep

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.glance.appwidget.updateAll
import com.weekstep.ui.WeekStepApp
import com.weekstep.ui.WeekStepViewModel
import com.weekstep.widget.WeekStepWidget

class MainActivity : ComponentActivity() {
    companion object { const val ADD_ACTIVITY = "com.weekstep.ADD_ACTIVITY" }
    private val addRequest = mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        addRequest.intValue = savedInstanceState?.getInt("addRequest") ?: if (intent.action == ADD_ACTIVITY) 1 else 0
        val container = (application as WeekStepApplication).container
        val model = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WeekStepViewModel(container) { WeekStepWidget().updateAll(applicationContext) } as T
        })[WeekStepViewModel::class.java]
        setContent {
            // Localized configuration contexts cannot expose the Activity to permission launchers.
            // Supply its registry explicitly, above the localized UI, including after recreation.
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides this@MainActivity) {
                WeekStepApp(model, addRequest.intValue)
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The shortcut is an event. Keep the original launch intent so recreation
        // cannot replay an already handled shortcut as a fresh launch request.
        if (intent.action == ADD_ACTIVITY) addRequest.intValue++
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putInt("addRequest", addRequest.intValue); super.onSaveInstanceState(outState) }
}
