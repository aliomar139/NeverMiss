package io.github.aliomar139.nevermiss

import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aliomar139.nevermiss.service.ExpiredHistoryJob
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.navigation.AppNavigation
import io.github.aliomar139.nevermiss.ui.theme.NeverMissTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ExpiredHistoryJob.schedule(this)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val setupCompleted by viewModel.isSetupCompleted.collectAsStateWithLifecycle()
            val theme = themeMode ?: return@setContent
            val setupDone = setupCompleted ?: return@setContent
            NeverMissTheme(themeMode = theme) {
                AppNavigation(
                    viewModel = viewModel,
                    isSetupCompleted = setupDone,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        keepSplashUntilSettingsLoad()
    }

    private fun keepSplashUntilSettingsLoad() {
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (viewModel.themeMode.value == null || viewModel.isSetupCompleted.value == null) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionStates()
    }
}
