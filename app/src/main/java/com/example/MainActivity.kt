package com.example

import android.content.Intent
import android.os.Bundle
import android.os.StrictMode
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.navigation.CleanerAppRoot
import com.example.navigation.CleanerRoutes
import com.example.service.QuickCleanTileService
import com.example.ui.state.CleanerViewModel
import com.example.ui.theme.AiCleanerTheme
import com.example.widget.StorageAppWidgetProvider

class MainActivity : ComponentActivity() {

    private var launchScanImmediatelyState by mutableStateOf(false)
    private var initialRouteState by mutableStateOf<String?>(null)
    private var sharedLinkTextState by mutableStateOf<String?>(null)
    private var launchEventIdState by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // PART 7.2: StrictMode in debug builds to surface accidental main-thread I/O early
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectCustomSlowCalls()
                    .penaltyLog()
                    .build()
            )
        }

        enableEdgeToEdge()
        consumeLaunchIntent(intent)

        setContent {
            val viewModel: CleanerViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(prefs.flagSecureEnabled) {
                if (prefs.flagSecureEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            AiCleanerTheme(
                themeMode = prefs.themeMode,
                reducedTransparency = prefs.reducedTransparency,
                reducedMotion = prefs.reducedMotion,
                performanceMode = prefs.performanceMode,
                highContrast = prefs.highContrast
            ) {
                CleanerAppRoot(
                    viewModel = viewModel,
                    launchScanImmediately = launchScanImmediatelyState,
                    initialRoute = initialRouteState,
                    sharedLinkText = sharedLinkTextState,
                    launchEventId = launchEventIdState
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchIntent(intent)
    }

    private fun consumeLaunchIntent(incoming: Intent?) {
        if (incoming == null) return

        val shouldScan =
            incoming.getBooleanExtra(StorageAppWidgetProvider.EXTRA_START_SCAN, false) ||
                incoming.getBooleanExtra(QuickCleanTileService.EXTRA_TRIGGER_SCAN, false)
        if (shouldScan) {
            launchScanImmediatelyState = true
        }

        if (incoming.action == Intent.ACTION_SEND && incoming.type?.startsWith("text/") == true) {
            val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)
                ?.trim()
                ?.take(MAX_SHARED_TEXT_CHARS)
            if (!sharedText.isNullOrBlank()) {
                sharedLinkTextState = sharedText
                initialRouteState = null
                launchEventIdState += 1
                return
            }
        }

        val rawRoute = incoming.getStringExtra(EXTRA_SHORTCUT_ROUTE)
            ?: incoming.getStringExtra(LEGACY_EXTRA_SHORTCUT_ROUTE)
        val allowedRoute = CleanerRoutes.resolveAllowedExternalRoute(rawRoute)
        if (allowedRoute != null) {
            initialRouteState = allowedRoute
            sharedLinkTextState = null
            launchEventIdState += 1
        }
    }

    companion object {
        const val EXTRA_SHORTCUT_ROUTE = "com.aicleaner.shan.EXTRA_SHORTCUT_ROUTE"
        private const val LEGACY_EXTRA_SHORTCUT_ROUTE = "com.aistudio.aicleaner.EXTRA_SHORTCUT_ROUTE"
        private const val MAX_SHARED_TEXT_CHARS = 4096
    }
}
