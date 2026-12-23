package io.github.aliomar139.nevermiss.ui.screens.health

import io.github.aliomar139.nevermiss.ui.theme.Spacing

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aliomar139.nevermiss.domain.model.CaptureGap
import io.github.aliomar139.nevermiss.domain.model.RecorderHealth
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.theme.AlertRed
import io.github.aliomar139.nevermiss.ui.theme.AlertRedContainer
import io.github.aliomar139.nevermiss.ui.theme.BrandAccent
import io.github.aliomar139.nevermiss.ui.theme.BrandAccentContainer
import io.github.aliomar139.nevermiss.ui.theme.NeutralBorder
import io.github.aliomar139.nevermiss.ui.theme.NeutralSurfaceVariant
import io.github.aliomar139.nevermiss.ui.theme.NeutralTextPrimary
import io.github.aliomar139.nevermiss.ui.theme.NeutralTextSecondary
import io.github.aliomar139.nevermiss.ui.theme.NeutralTextTertiary
import io.github.aliomar139.nevermiss.ui.theme.OnAlertRedContainer
import io.github.aliomar139.nevermiss.ui.theme.OnBrandAccentContainer
import io.github.aliomar139.nevermiss.ui.theme.OnSuccessGreenContainer
import io.github.aliomar139.nevermiss.ui.theme.OnWarningAmberContainer
import io.github.aliomar139.nevermiss.ui.theme.SuccessGreen
import io.github.aliomar139.nevermiss.ui.theme.SuccessGreenContainer
import io.github.aliomar139.nevermiss.ui.theme.WarningAmber
import io.github.aliomar139.nevermiss.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val health by viewModel.healthState.collectAsStateWithLifecycle()
    val allGaps by viewModel.allGaps.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(Spacing.lg)
            .testTag("health_screen"),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        item("status_title") {
            Text("Recorder status", style = MaterialTheme.typography.headlineLarge)
        }
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recorder_health_card"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),

            ) {
                Column(
                    modifier = Modifier.padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    // Header Row: SYSTEM HEALTH + READY Pill Badge + Refresh button
                    // Wraps instead of squeezing the button out at large text sizes.
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.align(Alignment.CenterVertically)) {
                            Text(
                                text = "Notification listener",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = NeutralTextSecondary,
                                letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val isReady = health.isReady
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isReady) SuccessGreenContainer else AlertRedContainer)
                                    .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                            ) {
                                Text(
                                    text = if (isReady) "Connected" else "Check setup",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isReady) SuccessGreen else AlertRed,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                )
                            }

                            Spacer(modifier = Modifier.width(Spacing.sm))

                            OutlinedButton(
                                onClick = { viewModel.refreshPermissionStates() },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("refresh_health_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = BrandAccent, modifier = Modifier.size(Spacing.md))
                                Spacer(modifier = Modifier.width(Spacing.xs))
                                Text("Check", fontSize = MaterialTheme.typography.labelSmall.fontSize, color = BrandAccent)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        // Metric 1: Recorder
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.large)
                                .background(NeutralSurfaceVariant)
                                .padding(Spacing.md)
                                .testTag("health_indicator_recorder")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(
                                    text = "Recorder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralTextSecondary,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(Spacing.sm)
                                            .clip(CircleShape)
                                            .background(if (health.isConnected) SuccessGreen else AlertRed)
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.sm))
                                    Text(
                                        text = if (health.isConnected) "Connected" else "Offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Metric 2: Battery
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.large)
                                .background(NeutralSurfaceVariant)
                                .padding(Spacing.md)
                                .testTag("health_indicator_battery")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(
                                    text = "Battery",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralTextSecondary,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (health.isBatteryOptimizationExempt) Icons.Default.Check else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (health.isBatteryOptimizationExempt) SuccessGreen else WarningAmber,
                                        modifier = Modifier.size(Spacing.md)
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.xs))
                                    Text(
                                        text = if (health.isBatteryOptimizationExempt) "Exempt" else "Optimized",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (health.isBatteryOptimizationExempt) SuccessGreen else WarningAmber
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        // Metric 3: Last Activity
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.large)
                                .background(NeutralSurfaceVariant)
                                .padding(Spacing.md)
                                .testTag("health_indicator_last_notif")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(
                                    text = "Last saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralTextSecondary,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                )
                                Text(
                                    text = formatRelativeTime(health.lastNotificationTime),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Metric 4: Capture Gaps
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.large)
                                .background(NeutralSurfaceVariant)
                                .padding(Spacing.md)
                                .testTag("health_indicator_gaps")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(
                                    text = "Gaps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralTextSecondary,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize
                                )
                                Text(
                                    text = "${health.possibleGapsCount} found",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (health.possibleGapsCount == 0) SuccessGreen else AlertRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action Repair Shortcuts if not ready
        if (!health.hasNotificationAccess || !health.isBatteryOptimizationExempt) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = WarningAmberContainer.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(Spacing.hairline, WarningAmber.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text(
                                text = "Recording may be interrupted",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnWarningAmberContainer
                            )
                        }

                        if (!health.hasNotificationAccess) {
                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandAccent)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(Spacing.lg))
                                Spacer(modifier = Modifier.width(Spacing.sm))
                                Text("Grant notification access")
                            }
                        }

                        if (!health.isBatteryOptimizationExempt) {
                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    runCatching { context.startActivity(intent) }
                                        .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                            ) {
                                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(Spacing.lg))
                                Spacer(modifier = Modifier.width(Spacing.sm))
                                Text("Battery settings", color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Efficiency & Architecture Overview Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),

            ) {
                Column(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = "How recording works",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "NeverMiss saves each notification as Android delivers it. Nothing leaves this phone: " +
                                "the app has no internet permission. If Android stops the recorder, the time it was " +
                                "off is listed under recording gaps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeutralTextSecondary,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                    )
                }
            }
        }

        // Verification / Testing & Maintenance Actions Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),

            ) {
                Column(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Text(
                        text = "Maintenance",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {

                        OutlinedButton(
                            onClick = {
                                viewModel.cleanExpiredNow { count ->
                                    Toast.makeText(context, "Cleaned $count expired records", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clean_expired_now_button")
                        ) {
                            Icon(Icons.Default.AutoDelete, contentDescription = null, tint = NeutralTextSecondary, modifier = Modifier.size(Spacing.lg))
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text("Remove expired records", fontSize = MaterialTheme.typography.labelMedium.fontSize, color = NeutralTextSecondary)
                        }
                    }
                }
            }
        }

        // Possible Capture Gaps Audit Log
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recording gaps (${allGaps.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (allGaps.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.clearCaptureGaps() },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("clear_gaps_button")
                    ) {
                        Text("Clear gaps", fontSize = MaterialTheme.typography.labelSmall.fontSize, color = BrandAccent)
                    }
                }
            }
        }

        if (allGaps.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No gaps found. Android can still hide or drop some notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(allGaps, key = { it.id }) { gap ->
                GapAuditCard(gap = gap)
            }
        }
    }
}

@Composable
private fun GapAuditCard(gap: CaptureGap) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val disStr = remember(gap.disconnectedAt) { dateFormat.format(Date(gap.disconnectedAt)) }
    val recStr = remember(gap.reconnectedAt) { dateFormat.format(Date(gap.reconnectedAt)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = gap.reason,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AlertRed
                )
                Text(
                    text = formatDuration(gap.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeutralTextTertiary
                )
            }
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = "From: $disStr\nTo:   $recStr",
                style = MaterialTheme.typography.bodySmall,
                color = NeutralTextSecondary,
                fontSize = MaterialTheme.typography.labelSmall.fontSize
            )
        }
    }
}

private fun formatRelativeTime(timestamp: Long?): String {
    if (timestamp == null || timestamp <= 0) return "Never"
    val diff = System.currentTimeMillis() - timestamp
    if (diff < 60000L) return "Just now"
    val mins = diff / 60000L
    if (mins < 60) return "$mins min ago"
    val hours = mins / 60
    if (hours < 24) return "$hours h ago"
    val days = hours / 24
    return "$days d ago"
}

internal fun formatDuration(durationMs: Long): String {
    val seconds = durationMs / 1000
    return when {
        seconds < 60 -> "$seconds s"
        seconds < 3600 -> "${seconds / 60} min"
        seconds < 86_400 -> "${seconds / 3600} h ${seconds % 3600 / 60} min"
        else -> "${seconds / 86_400} d ${seconds % 86_400 / 3600} h"
    }
}
