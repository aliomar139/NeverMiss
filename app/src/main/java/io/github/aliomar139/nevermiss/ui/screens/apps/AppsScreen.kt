package io.github.aliomar139.nevermiss.ui.screens.apps

import io.github.aliomar139.nevermiss.ui.theme.Spacing

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import io.github.aliomar139.nevermiss.ui.components.ClickableUrlText
import io.github.aliomar139.nevermiss.ui.components.NotificationDetailDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.graphics.drawable.toBitmap
import io.github.aliomar139.nevermiss.domain.model.AppPolicy
import io.github.aliomar139.nevermiss.domain.model.ChatPolicy
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.domain.model.recordedChat
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.components.copySensitiveText
import io.github.aliomar139.nevermiss.ui.components.shareExport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppGroupItem(
    val packageName: String,
    val appName: String,
    val count: Int,
    val chatCount: Int,
    val policy: RecordingPolicy,
    val retentionHours: Long,
    val isFavorite: Boolean = false
)

data class ConversationGroupItem(
    val id: String,
    val packageName: String,
    val appName: String,
    val conversationId: String?,
    val conversationName: String,
    val sourceName: String?,
    val notificationIds: List<Long>,
    val latestMessage: String,
    val latestTimestamp: Long,
    val policy: RecordingPolicy,
    val retentionHours: Long,
    val isPinned: Boolean,
    val isImportant: Boolean
) {
    val count: Int get() = notificationIds.size
}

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

@Composable
private fun InstalledAppIcon(packageName: String, appName: String, isFavorite: Boolean = false) {
    val context = LocalContext.current
    val iconSize = with(LocalDensity.current) { Spacing.avatar.roundToPx() }
    val appIcon = remember(context, packageName, iconSize) {
        runCatching {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(iconSize, iconSize).asImageBitmap()
        }.getOrNull()
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isFavorite) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(Spacing.avatar)
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = appName.take(1).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = if (isFavorite) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize
                )
            }
        }
    }
}

@Composable
private fun AppGroupCard(
    app: AppGroupItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditPolicy: () -> Unit,
    onClearHistory: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_item_${app.packageName}"),
        colors = CardDefaults.cardColors(
            containerColor = if (app.isFavorite) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            Spacing.hairline,
            if (app.isFavorite) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InstalledAppIcon(app.packageName, app.appName, app.isFavorite)

                Spacer(modifier = Modifier.width(Spacing.md))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (app.isFavorite) {
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.tertiary)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = Spacing.xs, vertical = Spacing.hairline),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(Spacing.md)
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.xs))
                                    Text(
                                        text = "PINNED",
                                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    PolicyChip(policy = app.policy, hours = app.retentionHours)
                }

                IconButton(
                    onClick = onToggleFavorite
                ) {
                    Icon(
                        imageVector = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (app.isFavorite) "Unpin from Top" else "Pin to Top",
                        tint = if (app.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(Spacing.xl)
                    )
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (app.isFavorite) "Unpin from Top" else "Pin to Top (Favorite)") },
                            onClick = {
                                showMenu = false
                                onToggleFavorite()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (app.isFavorite) Icons.Default.StarBorder else Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit App Policy") },
                            onClick = {
                                showMenu = false
                                onEditPolicy()
                            },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear App History", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onClearHistory()
                            },
                            leadingIcon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                        )
                    }
                }
            }

            // Sub Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Spacing.lg)
                        )
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        Text(
                            text = "${app.count} Notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (app.chatCount > 0) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(Spacing.md)
                                )
                                Spacer(modifier = Modifier.width(Spacing.xs))
                                Text(
                                    text = "${app.chatCount} Chats Inside",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View App",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(Spacing.xs))
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "View Details",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Spacing.lg)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationCard(
    item: ConversationGroupItem,
    onClick: () -> Unit,
    onEditPolicy: () -> Unit,
    onSetPinned: (Boolean) -> Unit,
    onSetImportant: (Boolean) -> Unit,
    onClearHistory: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val timeFormat = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    val timeStr = timeFormat.format(Date(item.latestTimestamp))

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),

    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(Spacing.avatar)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = item.conversationName.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = MaterialTheme.typography.bodyLarge.fontSize
                        )
                    }
                }

                Spacer(modifier = Modifier.width(Spacing.md))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.conversationName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.sourceName ?: item.appName} • ${item.count} messages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    PolicyChip(policy = item.policy, hours = item.retentionHours)
                }

                if (item.isPinned) {
                    Icon(Icons.Default.PushPin, "Pinned", Modifier.size(Spacing.lg), tint = MaterialTheme.colorScheme.primary)
                }
                if (item.isImportant) {
                    Icon(Icons.Default.Star, "Important", Modifier.size(Spacing.lg), tint = MaterialTheme.colorScheme.tertiary)
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Chat options for ${item.conversationName}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open Full Chat") },
                            onClick = {
                                showMenu = false
                                onClick()
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        ChatMarkMenuItems(
                            chat = item,
                            onPin = {
                                showMenu = false
                                onSetPinned(!item.isPinned)
                            },
                            onMarkImportant = {
                                showMenu = false
                                onSetImportant(!item.isImportant)
                            }
                        )
                        if (item.conversationId != null) DropdownMenuItem(
                            text = { Text(if (item.sourceName != null) "Edit source chat retention" else "Edit chat retention") },
                            onClick = {
                                showMenu = false
                                onEditPolicy()
                            },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Chat Messages", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onClearHistory()
                            },
                            leadingIcon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                        )
                    }
                }
            }

            // Latest Message Snippet
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(Spacing.md)) {
                    Text(
                        text = item.latestMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = "Latest: $timeStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMarkMenuItems(chat: ConversationGroupItem, onPin: () -> Unit, onMarkImportant: () -> Unit) {
    DropdownMenuItem(
        text = { Text(if (chat.isPinned) "Unpin chat" else "Pin chat") },
        onClick = onPin,
        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) }
    )
    DropdownMenuItem(
        text = { Text(if (chat.isImportant) "Remove importance" else "Mark as important") },
        onClick = onMarkImportant,
        leadingIcon = {
            Icon(if (chat.isImportant) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = null)
        }
    )
}

// App Detail Screen (Shows all notifications and conversations for this specific App)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDetailView(
    app: AppGroupItem?,
    packageName: String,
    notifications: List<NotificationItem>,
    conversations: List<ConversationGroupItem>,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onEditChatPolicy: (ConversationGroupItem) -> Unit,
    onEditPolicy: () -> Unit
) {
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    BackHandler(onBack = onBack)

    var detailTab by rememberSaveable { mutableIntStateOf(if (conversations.isNotEmpty()) 1 else 0) } // 0: Notifications, 1: Chats
    var appSearchQuery by rememberSaveable { mutableStateOf("") }
    var importantOnly by rememberSaveable { mutableStateOf(false) }
    var isSortNewestFirst by rememberSaveable { mutableStateOf(true) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val isFav = app?.isFavorite == true
    val appName = app?.appName ?: notifications.firstOrNull()?.appName ?: packageName
    val policy = app?.policy ?: RecordingPolicy.PERMANENT
    val retentionHours = app?.retentionHours ?: 168L

    val filteredNotifications = remember(notifications, appSearchQuery, isSortNewestFirst) {
        val list = if (appSearchQuery.isBlank()) notifications
        else notifications.filter {
            it.title.contains(appSearchQuery, ignoreCase = true) ||
            it.text.contains(appSearchQuery, ignoreCase = true) ||
            (it.sender?.contains(appSearchQuery, ignoreCase = true) == true)
        }
        if (isSortNewestFirst) list.sortedWith(compareByDescending<NotificationItem> { it.timestamp }.thenByDescending { it.id })
        else list.sortedWith(compareBy<NotificationItem> { it.timestamp }.thenBy { it.id })
    }

    val filteredConversations = remember(conversations, appSearchQuery, importantOnly, isSortNewestFirst) {
        val order = compareByDescending<ConversationGroupItem> { it.isPinned }
        conversations.filter {
            (!importantOnly || it.isImportant) &&
                (it.conversationName.contains(appSearchQuery, ignoreCase = true) ||
                    it.sourceName?.contains(appSearchQuery, ignoreCase = true) == true ||
                    it.latestMessage.contains(appSearchQuery, ignoreCase = true))
        }.sortedWith(if (isSortNewestFirst) order.thenByDescending { it.latestTimestamp } else order.thenBy { it.latestTimestamp })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("app_detail_view")
    ) {
        // Top App Bar
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InstalledAppIcon(packageName, appName)
                    Spacer(modifier = Modifier.width(Spacing.md))
                    Column {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("app_detail_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        viewModel.setFavoriteApp(packageName, !isFav)
                        val isNowFav = !isFav
                        Toast.makeText(context, if (isNowFav) "Pinned $appName to top" else "Unpinned $appName", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("app_detail_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFav) "Unpin from Top" else "Pin to Top",
                        tint = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PolicyChip(policy = policy, hours = retentionHours)
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isFav) "Unpin from Top" else "Pin to Top (Favorite)") },
                            onClick = {
                                showMenu = false
                                viewModel.setFavoriteApp(packageName, !isFav)
                                val isNowFav = !isFav
                                Toast.makeText(context, if (isNowFav) "Pinned $appName to top" else "Unpinned $appName", Toast.LENGTH_SHORT).show()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.StarBorder else Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Recording Policy") },
                            onClick = {
                                showMenu = false
                                onEditPolicy()
                            },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Notifications (TXT)") },
                            onClick = {
                                showMenu = false
                                shareExport(context, exportScope, "text/plain", "${appName}_notifications.txt") { viewModel.getExportText(notifications) }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Notifications (CSV)") },
                            onClick = {
                                showMenu = false
                                shareExport(context, exportScope, "text/csv", "${appName}_notifications.csv") { viewModel.getExportCsv(notifications) }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy All Records Text") },
                            onClick = {
                                showMenu = false
                                val text = viewModel.getExportText(notifications)
                                copyToClipboard(context, "$appName Notifications", text)
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear All Records for App", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                showDeleteAllDialog = true
                            },
                            leadingIcon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            )
        )

        // Stat Banners Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${notifications.size}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Total Notifications",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${conversations.size}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Chat Threads",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sub Tabs: Notifications & Chats
        TabRow(
            selectedTabIndex = detailTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[detailTab]),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            Tab(
                selected = detailTab == 0,
                onClick = { detailTab = 0 },
                text = {
                    Text(
                        "Notifications (${filteredNotifications.size})",
                        fontWeight = if (detailTab == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (detailTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                icon = {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        tint = if (detailTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                modifier = Modifier.testTag("tab_app_notifications")
            )
            Tab(
                selected = detailTab == 1,
                onClick = { detailTab = 1 },
                text = {
                    Text(
                        "Chats (${filteredConversations.size})",
                        fontWeight = if (detailTab == 1) FontWeight.Bold else FontWeight.Medium,
                        color = if (detailTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                icon = {
                    Icon(
                        Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = if (detailTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                modifier = Modifier.testTag("tab_app_chats")
            )
        }

        // Search & Sort Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    OutlinedTextField(
                        value = appSearchQuery,
                        onValueChange = {
                            appSearchQuery = it
                            selectedIds.clear()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("app_detail_search_input"),
                        placeholder = {
                            Text("Search in $appName...", fontSize = MaterialTheme.typography.labelMedium.fontSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                        },
                        trailingIcon = {
                            if (appSearchQuery.isNotBlank()) {
                                IconButton(onClick = { appSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    OutlinedButton(
                        onClick = { isSortNewestFirst = !isSortNewestFirst },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("app_detail_sort_button"),
                        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Spacing.lg)
                        )
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        Text(
                            text = if (isSortNewestFirst) "Newest" else "Oldest",
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (detailTab == 0) {
                        OutlinedButton(
                            onClick = {
                                isMultiSelectMode = !isMultiSelectMode
                                if (!isMultiSelectMode) selectedIds.clear()
                            },
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                Spacing.hairline,
                                if (isMultiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isMultiSelectMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                            ),
                            modifier = Modifier.testTag("app_detail_multiselect_toggle"),
                            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
                        ) {
                            Text(
                                text = if (isMultiSelectMode) "Done" else "Select",
                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                color = if (isMultiSelectMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isMultiSelectMode && detailTab == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    if (selectedIds.size == filteredNotifications.size) {
                                        selectedIds.clear()
                                    } else {
                                        selectedIds.clear()
                                        selectedIds.addAll(filteredNotifications.map { it.id })
                                    }
                                }
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                                Spacer(modifier = Modifier.width(Spacing.xs))
                                Text(
                                    text = if (selectedIds.size == filteredNotifications.size) "Deselect All" else "Select All (${filteredNotifications.size})",
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${selectedIds.size} selected",
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = Spacing.sm)
                            )
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    val selectedItems = filteredNotifications.filter { selectedIds.contains(it.id) }
                                    val text = viewModel.getExportText(selectedItems)
                                    copyToClipboard(context, "Selected Notifications", text)
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Selected", tint = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            }

                            IconButton(
                                onClick = {
                                    viewModel.deleteNotifications(filteredNotifications.filter { it.id in selectedIds }.map { it.id })
                                    selectedIds.clear()
                                    isMultiSelectMode = false
                                    Toast.makeText(context, "Deleted selected notifications", Toast.LENGTH_SHORT).show()
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        // Body Content
        if (detailTab == 0) {
            // Notifications List
            if (filteredNotifications.isEmpty()) {
                EmptyStateView(message = "No notifications found in $appName.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    items(filteredNotifications, key = { it.id }) { item ->
                        val isSelected = selectedIds.contains(item.id)
                        AppNotificationDetailCard(
                            item = item,
                            isMultiSelectMode = isMultiSelectMode,
                            isSelected = isSelected,
                            onToggleSelection = {
                                if (isSelected) selectedIds.remove(item.id)
                                else selectedIds.add(item.id)
                            },
                            onCopy = {
                                val text = "${item.title}\n${item.text}"
                                copyToClipboard(context, "Notification", text)
                            },
                            onShare = {
                                val text = "[${item.appName}] ${item.title}: ${item.text}"
                                shareExport(context, exportScope, "text/plain", "notification.txt") { text }
                            },
                            onDelete = {
                                viewModel.deleteNotification(item.id)
                                Toast.makeText(context, "Notification deleted", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        } else {
            // Chats List inside App
            if (conversations.isNotEmpty()) {
                FilterChip(
                    selected = importantOnly,
                    onClick = { importantOnly = !importantOnly },
                    label = { Text("Important only") },
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(Spacing.lg)) },
                    modifier = Modifier.padding(horizontal = Spacing.lg)
                )
            }
            if (filteredConversations.isEmpty()) {
                EmptyStateView(
                    message = when {
                        conversations.isEmpty() -> "No chat threads recorded for $appName yet."
                        appSearchQuery.isNotBlank() -> "No chats match your search."
                        else -> "No important chats yet."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    items(filteredConversations, key = { it.id }) { conv ->
                        ConversationCard(
                            item = conv,
                            onClick = { onOpenConversation(conv.id) },
                            onEditPolicy = { onEditChatPolicy(conv) },
                            onSetPinned = { viewModel.setChatPinned(conv.id, it) },
                            onSetImportant = { viewModel.setChatImportant(conv.id, it) },
                            onClearHistory = {
                                viewModel.deleteNotifications(conv.notificationIds)
                                Toast.makeText(context, "Cleared history for ${conv.conversationName}", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Clear All Records for $appName?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("This will permanently delete all recorded notifications and chats for $appName. This action cannot be undone.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteByPackage(packageName)
                        showDeleteAllDialog = false
                        Toast.makeText(context, "Cleared records for $appName", Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

// Full Chat Thread Screen (Allows viewing entire conversation messages chronologically)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatThreadDetailView(
    conversation: ConversationGroupItem?,
    notifications: List<NotificationItem>,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onEditPolicy: () -> Unit
) {
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    BackHandler(onBack = onBack)

    var chatSearchQuery by rememberSaveable { mutableStateOf("") }
    var isSortNewestFirst by rememberSaveable { mutableStateOf(false) } // Default false -> oldest first for natural chat reading!
    var isMultiSelectMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showDeleteChatDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val convName = conversation?.conversationName ?: notifications.firstOrNull()?.conversationName ?: "Chat Thread"
    val appName = conversation?.appName ?: notifications.firstOrNull()?.appName ?: "App"

    val filteredMessages = remember(notifications, chatSearchQuery, isSortNewestFirst) {
        val list = if (chatSearchQuery.isBlank()) notifications
        else notifications.filter {
            it.text.contains(chatSearchQuery, ignoreCase = true) ||
            (it.sender?.contains(chatSearchQuery, ignoreCase = true) == true) ||
            it.title.contains(chatSearchQuery, ignoreCase = true)
        }
        if (isSortNewestFirst) list.sortedWith(compareByDescending<NotificationItem> { it.timestamp }.thenByDescending { it.id })
        else list.sortedWith(compareBy<NotificationItem> { it.timestamp }.thenBy { it.id })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("chat_thread_detail_view")
    ) {
        // Top App Bar
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(Spacing.avatar)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = convName.take(1).uppercase(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontSize = MaterialTheme.typography.bodyLarge.fontSize
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(Spacing.md))
                    Column {
                        Text(
                            text = convName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${conversation?.sourceName ?: appName} • ${notifications.size} messages",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_thread_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
            },
            actions = {
                if (conversation?.isPinned == true) {
                    Icon(Icons.Default.PushPin, "Pinned", Modifier.size(Spacing.lg), tint = MaterialTheme.colorScheme.primary)
                }
                if (conversation?.isImportant == true) {
                    Icon(Icons.Default.Star, "Important", Modifier.size(Spacing.lg), tint = MaterialTheme.colorScheme.tertiary)
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Chat options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        conversation?.let { chat ->
                            ChatMarkMenuItems(
                                chat = chat,
                                onPin = {
                                    showMenu = false
                                    viewModel.setChatPinned(chat.id, !chat.isPinned)
                                },
                                onMarkImportant = {
                                    showMenu = false
                                    viewModel.setChatImportant(chat.id, !chat.isImportant)
                                }
                            )
                        }
                        if (conversation?.conversationId != null) DropdownMenuItem(
                            text = { Text(if (conversation.sourceName != null) "Edit source chat retention" else "Edit chat retention") },
                            onClick = {
                                showMenu = false
                                onEditPolicy()
                            },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Chat (TXT)") },
                            onClick = {
                                showMenu = false
                                shareExport(context, exportScope, "text/plain", "${convName}_chat.txt") { viewModel.getExportText(notifications) }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Chat (CSV)") },
                            onClick = {
                                showMenu = false
                                shareExport(context, exportScope, "text/csv", "${convName}_chat.csv") { viewModel.getExportCsv(notifications) }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Chat (JSON)") },
                            onClick = {
                                showMenu = false
                                shareExport(context, exportScope, "application/json", "${convName}_chat.json") { viewModel.getExportJson(notifications) }
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Entire Conversation") },
                            onClick = {
                                showMenu = false
                                val text = viewModel.getExportText(notifications)
                                copyToClipboard(context, "$convName Chat", text)
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear All Messages in Chat", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                showDeleteChatDialog = true
                            },
                            leadingIcon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            )
        )

        // In-chat Search & Options Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    OutlinedTextField(
                        value = chatSearchQuery,
                        onValueChange = {
                            chatSearchQuery = it
                            selectedIds.clear()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_search_input"),
                        placeholder = {
                            Text("Search messages...", fontSize = MaterialTheme.typography.labelMedium.fontSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                        },
                        trailingIcon = {
                            if (chatSearchQuery.isNotBlank()) {
                                IconButton(onClick = { chatSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    OutlinedButton(
                        onClick = { isSortNewestFirst = !isSortNewestFirst },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(Spacing.hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("chat_sort_button"),
                        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Spacing.lg)
                        )
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        Text(
                            text = if (isSortNewestFirst) "Newest" else "Oldest",
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            isMultiSelectMode = !isMultiSelectMode
                            if (!isMultiSelectMode) selectedIds.clear()
                        },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            Spacing.hairline,
                            if (isMultiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isMultiSelectMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ),
                        modifier = Modifier.testTag("chat_multiselect_toggle"),
                        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
                    ) {
                        Text(
                            text = if (isMultiSelectMode) "Done" else "Select",
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            color = if (isMultiSelectMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                AnimatedVisibility(visible = isMultiSelectMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    if (selectedIds.size == filteredMessages.size) {
                                        selectedIds.clear()
                                    } else {
                                        selectedIds.clear()
                                        selectedIds.addAll(filteredMessages.map { it.id })
                                    }
                                }
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                                Spacer(modifier = Modifier.width(Spacing.xs))
                                Text(
                                    text = if (selectedIds.size == filteredMessages.size) "Deselect All" else "Select All (${filteredMessages.size})",
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${selectedIds.size} selected",
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = Spacing.sm)
                            )
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    val selectedItems = filteredMessages.filter { selectedIds.contains(it.id) }
                                    val text = viewModel.getExportText(selectedItems)
                                    copyToClipboard(context, "Selected Chat Messages", text)
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Selected", tint = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            }

                            IconButton(
                                onClick = {
                                    viewModel.deleteNotifications(filteredMessages.filter { it.id in selectedIds }.map { it.id })
                                    selectedIds.clear()
                                    isMultiSelectMode = false
                                    Toast.makeText(context, "Deleted selected messages", Toast.LENGTH_SHORT).show()
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        // Message Thread Stream (Chat Bubble Layout)
        if (filteredMessages.isEmpty()) {
            EmptyStateView(message = "No messages found in this chat thread.")
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                items(filteredMessages, key = { it.id }) { item ->
                    val isSelected = selectedIds.contains(item.id)
                    ChatMessageBubble(
                        item = item,
                        isMultiSelectMode = isMultiSelectMode,
                        isSelected = isSelected,
                        onToggleSelection = {
                            if (isSelected) selectedIds.remove(item.id)
                            else selectedIds.add(item.id)
                        },
                        onCopy = {
                            copyToClipboard(context, "Message", item.text)
                        },
                        onShare = {
                            val text = "${item.sender ?: item.title}: ${item.text}"
                            shareExport(context, exportScope, "text/plain", "message.txt") { text }
                        },
                        onDelete = {
                            viewModel.deleteNotification(item.id)
                            Toast.makeText(context, "Message deleted", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    if (showDeleteChatDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteChatDialog = false },
            title = { Text("Clear Chat Messages?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("This will permanently delete all recorded messages in the '$convName' conversation.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(
                    onClick = {
                        conversation?.let {
                            viewModel.deleteNotifications(it.notificationIds)
                        }
                        showDeleteChatDialog = false
                        Toast.makeText(context, "Cleared chat messages", Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Chat", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChatDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun ChatMessageBubble(
    item: NotificationItem,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var showDetailDialog by remember { mutableStateOf(false) }
    var showBubbleMenu by remember { mutableStateOf(false) }

    val timeFormat = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
    val timeStr = timeFormat.format(Date(item.timestamp))
    val senderName = item.sender ?: item.title
    val isLongMessage = remember(item.text) { item.text.length > 90 || item.text.contains("\n") }

    if (showDetailDialog) {
        NotificationDetailDialog(
            item = item,
            onDismiss = { showDetailDialog = false }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = {
                    if (isMultiSelectMode) onToggleSelection()
                    else showDetailDialog = true
                }
            )
            .testTag("message_bubble_${item.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) Spacing.xs else Spacing.hairline,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),

    ) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isMultiSelectMode) {
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Spacing.xl)
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(end = Spacing.sm)
                    ) {
                        Text(
                            text = senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize
                    )
                }

                // Quick Action Buttons & Menu
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showDetailDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "View full message",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Spacing.lg)
                        )
                    }

                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Copy message",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Spacing.lg)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showBubbleMenu = true }
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(Spacing.lg)
                            )
                        }

                        DropdownMenu(
                            expanded = showBubbleMenu,
                            onDismissRequest = { showBubbleMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View in Full Window (Scrollable)") },
                                leadingIcon = {
                                    Icon(Icons.Default.OpenInFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showBubbleMenu = false
                                    showDetailDialog = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Copy Text") },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showBubbleMenu = false
                                    onCopy()
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showBubbleMenu = false
                                    onShare()
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Delete Message", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showBubbleMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.sm))

            // Message Body with Clickable URLs
            ClickableUrlText(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            if (isLongMessage) {
                Spacer(modifier = Modifier.height(Spacing.xs))
                TextButton(
                    onClick = { showDetailDialog = true },
                    contentPadding = PaddingValues(Spacing.none),
                    modifier = Modifier.height(Spacing.xxl)
                ) {
                    Text(
                        text = "View full message (scrollable) →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNotificationDetailCard(
    item: NotificationItem,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var showDetailDialog by remember { mutableStateOf(false) }
    var showCardMenu by remember { mutableStateOf(false) }

    val timeFormat = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
    val timeStr = timeFormat.format(Date(item.timestamp))
    val isLongMessage = remember(item.text) { item.text.length > 90 || item.text.contains("\n") }

    if (showDetailDialog) {
        NotificationDetailDialog(
            item = item,
            onDismiss = { showDetailDialog = false }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = {
                    if (isMultiSelectMode) onToggleSelection()
                    else showDetailDialog = true
                }
            )
            .testTag("app_notification_card_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = if (isSelected) Spacing.xs else Spacing.hairline,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),

    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isMultiSelectMode) {
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Spacing.xl)
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize
                    )
                    Spacer(modifier = Modifier.width(Spacing.xs))

                    IconButton(
                        onClick = { showDetailDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "View full dialog",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Spacing.lg)
                        )
                    }

                    IconButton(onClick = onCopy) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                    }

                    Box {
                        IconButton(onClick = { showCardMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                        }

                        DropdownMenu(
                            expanded = showCardMenu,
                            onDismissRequest = { showCardMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View in Full Window (Scrollable)") },
                                leadingIcon = {
                                    Icon(Icons.Default.OpenInFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showCardMenu = false
                                    showDetailDialog = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Copy Notification") },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showCardMenu = false
                                    onCopy()
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showCardMenu = false
                                    onShare()
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Spacing.lg))
                                },
                                onClick = {
                                    showCardMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (item.text.isNotBlank()) {
                ClickableUrlText(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isLongMessage) {
                    TextButton(
                        onClick = { showDetailDialog = true },
                        contentPadding = PaddingValues(Spacing.none),
                        modifier = Modifier.height(Spacing.xxl)
                    ) {
                        Text(
                            text = "View full message (scrollable) →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyChip(policy: RecordingPolicy, hours: Long) {
    val (bg, fg, border, text) = when (policy) {
        RecordingPolicy.PERMANENT -> Quadruple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
            "Permanent"
        )
        RecordingPolicy.TEMPORARY -> Quadruple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f),
            "Temp (${formatHours(hours)})"
        )
        RecordingPolicy.IGNORE -> Quadruple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error.copy(alpha = 0.3f),
            "Ignore"
        )
    }

    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .border(Spacing.hairline, border, MaterialTheme.shapes.small)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontSize = MaterialTheme.typography.labelSmall.fontSize,
            color = fg
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun AppPolicyEditDialog(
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
private fun ChatPolicyEditDialog(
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

@Composable
private fun EmptyStateView(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.section),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {

    copySensitiveText(context, label, text)
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun formatHours(hours: Long): String {
    return when {
        hours < 24 -> "${hours}h"
        hours % 168L == 0L -> "${hours / 168}w"
        hours % 24L == 0L -> "${hours / 24}d"
        else -> "${hours}h"
    }
}
