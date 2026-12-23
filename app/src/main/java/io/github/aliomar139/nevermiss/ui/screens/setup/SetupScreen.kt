package io.github.aliomar139.nevermiss.ui.screens.setup

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aliomar139.nevermiss.R
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.components.NeverMissMark
import io.github.aliomar139.nevermiss.ui.theme.Spacing

@Composable
fun SetupScreen(viewModel: MainViewModel, onSetupFinished: () -> Unit) {
    val context = LocalContext.current
    val hasAccess by viewModel.hasNotificationAccess.collectAsStateWithLifecycle()
    val isConnected by viewModel.isServiceConnected.collectAsStateWithLifecycle()
    val isBatteryExempt by viewModel.isBatteryOptimizationExempt.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("setup_screen"),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxl)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                NeverMissMark(Modifier.size(Spacing.emblem))
                Text(stringResource(R.string.app_name), style = type.displaySmall)
                Text(
                    "Keep a history of the notifications Android delivers. Your history stays on this device.",
                    style = type.bodyLarge,
                    color = colors.onSurfaceVariant
                )
            }

            Surface(
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (hasAccess) Icons.Default.CheckCircle else Icons.Default.Notifications, null)
                        Text("Notification access", style = type.titleMedium)
                    }
                    Text(
                        when {
                            hasAccess && isConnected -> "NeverMiss is connected and ready to save new notifications."
                            hasAccess -> "Access is enabled. Waiting for Android to connect the recorder."
                            else -> "Android needs your permission to share notifications with NeverMiss."
                        },
                        style = type.bodyMedium
                    )
                    Button(
                        onClick = {
                            if (hasAccess) {
                                viewModel.completeSetup()
                                onSetupFinished()
                            } else {
                                openSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag(
                            if (hasAccess) "enter_recorder_button" else "grant_notification_access_button"
                        )
                    ) {
                        Text(if (hasAccess) "Open NeverMiss" else "Grant notification access")
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLowest,
                border = BorderStroke(Spacing.hairline, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.BatteryChargingFull, null, tint = colors.primary)
                        Text("Battery settings", style = type.titleMedium)
                    }
                    Text(
                        if (isBatteryExempt) "Android battery optimization is off for NeverMiss."
                        else "If your phone pauses background recording, review battery settings.",
                        style = type.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { openSettings(context, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) },
                        modifier = Modifier.testTag("battery_optimization_button")
                    ) { Text("Review battery settings") }
                }
            }
        }
    }
}

private fun openSettings(context: Context, action: String) {
    runCatching { context.startActivity(Intent(action)) }
        .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
}
