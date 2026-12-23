package io.github.aliomar139.nevermiss.ui.screens.apps

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.components.ClickableUrlText
import io.github.aliomar139.nevermiss.ui.components.NotificationDetailDialog
import io.github.aliomar139.nevermiss.ui.components.shareExport
import io.github.aliomar139.nevermiss.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// App Detail Screen (Shows all notifications and conversations for this specific App)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppDetailView(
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
