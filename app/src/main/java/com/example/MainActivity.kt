package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.navigation.SwaraAppRoot
import com.example.security.configureAppCheck
import com.example.ui.theme.SwaraTheme
import com.example.viewmodel.SwaraViewModel

class MainActivity : FragmentActivity() {

    private val swaraViewModel: SwaraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> swaraViewModel.onAppForegrounded()
                    Lifecycle.Event.ON_STOP -> swaraViewModel.onAppBackgrounded()
                    else -> Unit
                }
            }
        )

        setContent {
            SwaraTheme {
                SwaraAppRoot(viewModel = swaraViewModel)
            }
        }
    }
}
