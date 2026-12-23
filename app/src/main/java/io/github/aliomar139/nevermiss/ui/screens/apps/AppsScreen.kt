package io.github.aliomar139.nevermiss.ui.screens.apps

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aliomar139.nevermiss.domain.model.recordedChat
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.theme.Spacing

@Composable
fun AppsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val archive by viewModel.archive.collectAsStateWithLifecycle()
    val allAppPolicies by viewModel.allAppPolicies.collectAsStateWithLifecycle()
    val allChatPolicies by viewModel.allChatPolicies.collectAsStateWithLifecycle()
    val defaultPolicy by viewModel.defaultPolicy.collectAsStateWithLifecycle()
    val defaultRetentionHours by viewModel.defaultRetentionHours.collectAsStateWithLifecycle()
    val favoriteApps by viewModel.favoriteApps.collectAsStateWithLifecycle()
    val chatMarks by viewModel.chatMarks.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterOnlyFavorites by rememberSaveable { mutableStateOf(false) }
    var selectedAppPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedConversationKey by rememberSaveable { mutableStateOf<String?>(null) }

    var appPolicyDialogTarget by remember { mutableStateOf<AppGroupItem?>(null) }
    var chatPolicyDialogTarget by remember { mutableStateOf<ConversationGroupItem?>(null) }

    val chatRecords = remember(archive) {
        archive.mapNotNull { item -> item.recordedChat()?.let { it to item } }.groupBy { it.first.key }
    }
    val conversationGroups = remember(chatRecords, allAppPolicies, allChatPolicies, defaultPolicy, defaultRetentionHours, chatMarks) {
        chatRecords.map { (key, records) ->
            val (chat, item) = records.first()
            val chatPolicy = allChatPolicies.firstOrNull {
                it.packageName == item.packageName && it.conversationId == item.conversationId
            }
            val appPolicy = allAppPolicies.firstOrNull { it.packageName == item.packageName }
            ConversationGroupItem(
                id = key,
                packageName = item.packageName,
                appName = item.appName,
                conversationId = item.conversationId,
                conversationName = chat.name,
                sourceName = chat.sourceName,
                notificationIds = records.map { it.second.id },
                latestMessage = item.text,
                latestTimestamp = item.timestamp,
                policy = chatPolicy?.policy ?: appPolicy?.policy ?: defaultPolicy,
                retentionHours = chatPolicy?.retentionDurationHours ?: appPolicy?.retentionDurationHours ?: defaultRetentionHours,
                isPinned = key in chatMarks.pinned,
                isImportant = key in chatMarks.important
            )
        }
    }

    // Group notifications by App (Favorites pinned at the top)
    val appGroups = remember(archive, allAppPolicies, defaultPolicy, defaultRetentionHours, favoriteApps, chatRecords) {
        val chatCounts = chatRecords.values.groupingBy { it.first().second.packageName }.eachCount()
        archive.groupBy { it.packageName }.map { (pkg, records) ->
            val policyEntity = allAppPolicies.firstOrNull { it.packageName == pkg }
            AppGroupItem(
                packageName = pkg,
                appName = records.first().appName,
                count = records.size,
                chatCount = chatCounts[pkg] ?: 0,
                policy = policyEntity?.policy ?: defaultPolicy,
                retentionHours = policyEntity?.retentionDurationHours ?: defaultRetentionHours,
                isFavorite = favoriteApps.contains(pkg)
            )
        }.sortedWith(
            compareByDescending<AppGroupItem> { it.isFavorite }
                .thenByDescending { it.count }
                .thenBy { it.appName.lowercase() }
        )
    }

    val filteredAppGroups = remember(appGroups, searchQuery, filterOnlyFavorites) {
        var list = appGroups
        if (filterOnlyFavorites) {
            list = list.filter { it.isFavorite }
        }
        if (searchQuery.isNotBlank()) {
            list = list.filter {
                it.appName.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
        list
    }

    val totalFavorites = remember(appGroups) { appGroups.count { it.isFavorite } }
    val totalChats = remember(appGroups) { appGroups.sumOf { it.chatCount } }

    // Navigation Router
    if (selectedConversationKey != null) {
        val targetConv = conversationGroups.firstOrNull { it.id == selectedConversationKey }
        val threadNotifications = selectedConversationKey?.let(chatRecords::get).orEmpty().map { it.second }

        ChatThreadDetailView(
            conversation = targetConv,
            notifications = threadNotifications,
            viewModel = viewModel,
            onBack = { selectedConversationKey = null },
            onEditPolicy = { targetConv?.let { chatPolicyDialogTarget = it } }
        )
    } else if (selectedAppPackage != null) {
        val targetApp = appGroups.firstOrNull { it.packageName == selectedAppPackage }
        val appNotifications = archive.filter { it.packageName == selectedAppPackage }
        val appConversations = conversationGroups.filter { it.packageName == selectedAppPackage }

        AppDetailView(
            app = targetApp,
            packageName = selectedAppPackage!!,
            notifications = appNotifications,
            conversations = appConversations,
            viewModel = viewModel,
            onBack = { selectedAppPackage = null },
            onOpenConversation = { convKey -> selectedConversationKey = convKey },
            onEditChatPolicy = { chatPolicyDialogTarget = it },
            onEditPolicy = {
                targetApp?.let { appPolicyDialogTarget = it }
            }
        )
    } else {
        // Main Apps Screen
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("apps_screen")
        ) {
            // Header Search & Filter
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Text("Apps & chats", style = MaterialTheme.typography.headlineLarge)
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_search_input"),
                        placeholder = {
                            Text(
                                text = "Search recorded apps...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    // Stats and quick filter bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                                Spacer(modifier = Modifier.width(Spacing.sm))
                                Text(
                                    text = "${appGroups.size} Apps",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        FilterChip(
                            selected = filterOnlyFavorites,
                            onClick = { filterOnlyFavorites = !filterOnlyFavorites },
                            label = {
                                Text(
                                    text = if (totalFavorites > 0) "★ Pinned ($totalFavorites)" else "★ Favorites",
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                    fontWeight = if (filterOnlyFavorites) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (filterOnlyFavorites) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = if (filterOnlyFavorites) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(Spacing.lg)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filterOnlyFavorites,
                                borderColor = if (filterOnlyFavorites) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("filter_favorites_chip")
                        )

                    }
                }
            }

            // Apps List
            if (filteredAppGroups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Spacing.xxl),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),

                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.xxl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(Spacing.emblem)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Apps,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(Spacing.section)
                                    )
                                }
                            }

                            Text(
                                text = if (searchQuery.isNotBlank()) "No matching apps found"
                                else if (filterOnlyFavorites) "No pinned favorite apps yet"
                                else "No Apps Recorded Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (searchQuery.isNotBlank()) "Try searching for a different app name or clear the search query."
                                else if (filterOnlyFavorites) "Star any app to pin it to the top of your list for quick access."
                                else "Incoming notifications will automatically appear here grouped by app. Tap each app to view full notification history and active chat conversations.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("apps_list"),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    items(filteredAppGroups, key = { it.packageName }) { app ->
                        AppGroupCard(
                            app = app,
                            onClick = { selectedAppPackage = app.packageName },
                            onToggleFavorite = {
                                viewModel.setFavoriteApp(app.packageName, !app.isFavorite)
                                val isNowFav = !app.isFavorite
                                Toast.makeText(context, if (isNowFav) "Pinned ${app.appName} to top" else "Unpinned ${app.appName}", Toast.LENGTH_SHORT).show()
                            },
                            onEditPolicy = { appPolicyDialogTarget = app },
                            onClearHistory = {
                                viewModel.deleteByPackage(app.packageName)
                                Toast.makeText(context, "Cleared history for ${app.appName}", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    // App Policy Dialog
    appPolicyDialogTarget?.let { app ->
        AppPolicyEditDialog(
            app = app,
            onDismiss = { appPolicyDialogTarget = null },
            onSave = { policy, hours ->
                viewModel.setAppPolicy(app.packageName, app.appName, policy, hours)
                appPolicyDialogTarget = null
                Toast.makeText(context, "Updated policy for ${app.appName}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Chat Policy Dialog
    chatPolicyDialogTarget?.let { conv ->
        ChatPolicyEditDialog(
            conv = conv,
            onDismiss = { chatPolicyDialogTarget = null },
            onSave = { policy, hours ->
                conv.conversationId?.let { id ->
                    viewModel.setChatPolicy(conv.packageName, id, conv.sourceName ?: conv.conversationName, policy, hours)
                }
                chatPolicyDialogTarget = null
                Toast.makeText(context, "Updated override for ${conv.conversationName}", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
