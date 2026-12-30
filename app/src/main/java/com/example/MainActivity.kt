package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BankayOsViewModel
import com.example.ui.BankayOsRoot
import com.example.ui.model.BankayAppId
import com.example.ui.theme.BankayOsTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BankayOsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        handleLaunchIntent(intent)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            BankayOsTheme(accent = state.settings.hudAccent) {
                BankayOsRoot(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHomeLauncherStatus()
        viewModel.refreshInstalledApps()
    }

    override fun onPause() {
        viewModel.pauseVoiceForBackground()
        super.onPause()
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_OPEN_MODULE)
        if (target != null) {
            val appId = runCatching { BankayAppId.valueOf(target) }.getOrNull()
            if (appId != null) {
                viewModel.openApp(appId)
            }
            intent.removeExtra(EXTRA_OPEN_MODULE)
        }
        if (intent?.getBooleanExtra(EXTRA_AUTO_START_LIVE, false) == true) {
            val hasAudio = androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (hasAudio) {
                viewModel.startLiveVoiceIfIdle()
            }
            intent.removeExtra(EXTRA_AUTO_START_LIVE)
        }
    }

    companion object {
        const val EXTRA_OPEN_MODULE = "com.example.extra.OPEN_MODULE"
        const val EXTRA_AUTO_START_LIVE = "com.example.extra.AUTO_START_LIVE"
    }
}
