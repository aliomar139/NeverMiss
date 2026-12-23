package io.github.aliomar139.nevermiss.ui.screens.apps

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.ui.components.copySensitiveText
import io.github.aliomar139.nevermiss.ui.theme.Spacing

internal data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
internal fun AppPolicyEditDialog(
    app: AppGroupItem,
    onDismiss: () -> Unit,
    onSave: (RecordingPolicy, Long) -> Unit
) {
    var selectedPolicy by remember { mutableStateOf(app.policy) }
    var selectedHours by remember { mutableLongStateOf(app.retentionHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Policy: ${app.appName}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    text = "Configure how notifications from this app are recorded and retained:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RecordingPolicy.entries.forEach { policy ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPolicy = policy }
                            .padding(vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPolicy == policy,
                            onClick = { selectedPolicy = policy },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.primary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Column {
                            Text(policy.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = when (policy) {
                                    RecordingPolicy.PERMANENT -> "Keep indefinitely in Room database"
                                    RecordingPolicy.TEMPORARY -> "Automatically clean up after set retention"
                                    RecordingPolicy.IGNORE -> "Do not record notifications from this app"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (selectedPolicy == RecordingPolicy.TEMPORARY) {
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Text("Temporary Retention Duration:", fontWeight = FontWeight.SemiBold, fontSize = MaterialTheme.typography.labelMedium.fontSize, color = MaterialTheme.colorScheme.onSurface)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        listOf(
                            24L to "1 Day",
                            72L to "3 Days",
                            168L to "1 Week",
                            720L to "1 Month"
                        ).forEach { (h, label) ->
                            val isSelected = selectedHours == h
                            OutlinedButton(
                                onClick = { selectedHours = h },
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                ),
                                border = BorderStroke(
                                    Spacing.hairline,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = label,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                    maxLines = 1,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedPolicy, selectedHours) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Save Policy", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
internal fun ChatPolicyEditDialog(
    conv: ConversationGroupItem,
    onDismiss: () -> Unit,
    onSave: (RecordingPolicy, Long) -> Unit
) {
    var selectedPolicy by remember { mutableStateOf(conv.policy) }
    var selectedHours by remember { mutableLongStateOf(conv.retentionHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Retention for ${conv.sourceName ?: conv.conversationName}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    text = if (conv.sourceName == null) {
                        "Choose how NeverMiss keeps messages from this chat."
                    } else {
                        "This applies to the whole source chat, including messages from other senders."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RecordingPolicy.entries.forEach { policy ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPolicy = policy }
                            .padding(vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPolicy == policy,
                            onClick = { selectedPolicy = policy },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.primary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(policy.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                if (selectedPolicy == RecordingPolicy.TEMPORARY) {
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Text("Retention Duration:", fontWeight = FontWeight.SemiBold, fontSize = MaterialTheme.typography.labelMedium.fontSize, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        listOf(
                            24L to "1 Day",
                            72L to "3 Days",
                            168L to "1 Week",
                            720L to "1 Month"
                        ).forEach { (h, label) ->
                            val isSelected = selectedHours == h
                            OutlinedButton(
                                onClick = { selectedHours = h },
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                ),
                                border = BorderStroke(
                                    Spacing.hairline,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = label,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                    maxLines = 1,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedPolicy, selectedHours) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Save Override", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

internal fun copyToClipboard(context: Context, label: String, text: String) {

    copySensitiveText(context, label, text)
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

internal fun formatHours(hours: Long): String {
    return when {
        hours < 24 -> "${hours}h"
        hours % 168L == 0L -> "${hours / 168}w"
        hours % 24L == 0L -> "${hours / 24}d"
        else -> "${hours}h"
    }
}
