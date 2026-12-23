package io.github.aliomar139.nevermiss.ui.screens.timeline

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.ui.DateFilter
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.TimelineUiState
import io.github.aliomar139.nevermiss.ui.components.ClickableUrlText
import io.github.aliomar139.nevermiss.ui.components.NotificationDetailDialog
import io.github.aliomar139.nevermiss.ui.components.copySensitiveText
import io.github.aliomar139.nevermiss.ui.theme.OnSuccessGreenContainer
import io.github.aliomar139.nevermiss.ui.theme.Spacing
import io.github.aliomar139.nevermiss.ui.theme.SuccessGreenContainer
import java.text.DateFormat
import java.util.Date

@Composable
fun TimelineScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onOpenStatus: () -> Unit = {}
) {
    val state by viewModel.timelineState.collectAsStateWithLifecycle()
    val isConnected by viewModel.isServiceConnected.collectAsStateWithLifecycle()
    val hasAccess by viewModel.hasNotificationAccess.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val hasFilters = state.selectedType != null || state.selectedDateFilter != DateFilter.ALL || state.selectedPackage != null

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().testTag("timeline_screen"),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.md, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item("history_header") {
            HistoryHeader(
                savedCount = state.totalCount,
                hasAccess = hasAccess,
                isConnected = isConnected,
                onOpenStatus = onOpenStatus
            )
        }
        item("history_tools") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier.fillMaxWidth().testTag("search_text_field"),
                    placeholder = { Text("Search notifications") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) { Icon(Icons.Default.Close, "Clear search") }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = showFilters || hasFilters,
                        onClick = { showFilters = !showFilters },
                        label = { Text(if (showFilters) "Hide filters" else "Filters") },
                        leadingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(Spacing.lg)) },
                        modifier = Modifier.testTag("toggle_filters")
                    )
                    if (!showFilters && state.selectedPackage != null) {
                        TextButton(onClick = { viewModel.setSelectedPackage(null) }) { Text("Clear app") }
                    }
                    Box(Modifier.weight(1f))
                    IconButton(
                        onClick = viewModel::toggleSortOrder,
                        modifier = Modifier.testTag("toggle_sort_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, if (state.isSortNewestFirst) "Sort oldest first" else "Sort newest first")
                    }
                    IconButton(
                        onClick = viewModel::toggleMultiSelectMode,
                        modifier = Modifier.testTag("toggle_multi_select_button")
                    ) {
                        Icon(
                            if (state.isMultiSelectMode) Icons.Default.CheckCircle else Icons.Default.SelectAll,
                            if (state.isMultiSelectMode) "Exit selection" else "Select notifications"
                        )
                    }
                }
                if (showFilters) HistoryFilters(state, viewModel)
            }
        }
        if (state.isMultiSelectMode) {
            item("history_selection") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth().testTag("multi_select_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${state.selectedIds.size} selected", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        TextButton(
                            onClick = { viewModel.selectAll(state.notifications.map { it.id }) },
                            modifier = Modifier.testTag("select_all_button")
                        ) { Text("Select all") }
                        IconButton(
                            onClick = {
                                val selected = state.notifications.filter { it.id in state.selectedIds }
                                if (selected.isNotEmpty()) {
                                    copySensitiveText(context, "Notifications", viewModel.getExportText(selected))
                                    Toast.makeText(context, "Copied ${selected.size} notifications", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = state.selectedIds.isNotEmpty(),
                            modifier = Modifier.testTag("copy_selected_button")
                        ) { Icon(Icons.Default.ContentCopy, "Copy selected") }
                        IconButton(
                            onClick = viewModel::deleteSelectedNotifications,
                            enabled = state.selectedIds.isNotEmpty(),
                            modifier = Modifier.testTag("delete_selected_button")
                        ) { Icon(Icons.Default.Delete, "Delete selected") }
                        IconButton(onClick = viewModel::clearSelection, modifier = Modifier.testTag("cancel_selection_button")) {
                            Icon(Icons.Default.Close, "Cancel selection")
                        }
                    }
                }
            }
        }
        item("history_list_title") {
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved notifications", style = MaterialTheme.typography.titleMedium)
                if (state.notifications.isNotEmpty()) {
                    Text(
                        "${state.notifications.size} shown",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.notifications.isEmpty()) {
            item("history_empty") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().testTag("empty_timeline_view")
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            val filtered = state.searchQuery.isNotBlank() || hasFilters
                            Text(
                                if (filtered) "No matching notifications" else "No notifications yet",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                when {
                                    filtered -> "Try another search or change your filters."
                                    !hasAccess -> "Enable notification access in Status to start saving."
                                    else -> "New notifications will appear here after they’re captured."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(state.notifications, key = { it.id }) { item ->
                NotificationCard(
                    item = item,
                    isSelected = item.id in state.selectedIds,
                    isMultiSelectMode = state.isMultiSelectMode,
                    onToggleSelect = { viewModel.toggleSelection(item.id) },
                    onDelete = { viewModel.deleteNotification(item.id) },
                    onFilterApp = {
                        viewModel.setSelectedPackage(item.packageName)
                        showFilters = true
                    }
                )
            }
            if (state.hasMore) {
                item("load_more") {
                    TextButton(viewModel::loadMore, Modifier.fillMaxWidth()) { Text("Load more") }
                }
            }
        }
    }
}

@Composable
internal fun HistoryHeader(
    savedCount: Int,
    hasAccess: Boolean,
    isConnected: Boolean,
    onOpenStatus: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val recording = hasAccess && isConnected
    val status = when {
        recording -> "Recording on"
        hasAccess -> "Connecting"
        else -> "Recording paused"
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        Text("Notification history", style = MaterialTheme.typography.headlineLarge)
        Surface(
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(start = Spacing.md, end = Spacing.sm, top = Spacing.md, bottom = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceContainerLowest,
                    contentColor = colors.primary,
                    modifier = Modifier.size(Spacing.avatar)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (recording) Icons.Default.Notifications else Icons.Default.NotificationsOff, null)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(status, style = MaterialTheme.typography.titleMedium)
                    Text("$savedCount saved", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onOpenStatus, modifier = Modifier.testTag("history_status_button")) {
                    Text("Status", color = colors.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
private fun HistoryFilters(state: TimelineUiState, viewModel: MainViewModel) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        item("all_types") {
            FilterChip(
                selected = state.selectedType == null,
                onClick = { viewModel.setSelectedType(null) },
                label = { Text("All categories") },
                modifier = Modifier.testTag("filter_all")
            )
        }
        items(NotificationType.entries, key = { it.name }) { type ->
            FilterChip(
                selected = state.selectedType == type,
                onClick = { viewModel.setSelectedType(type.takeUnless { it == state.selectedType }) },
                label = { Text(type.label) },
                modifier = Modifier.testTag("filter_${type.name.lowercase()}")
            )
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        items(DateFilter.entries, key = { it.name }) { date ->
            FilterChip(
                selected = state.selectedDateFilter == date,
                onClick = { viewModel.setSelectedDateFilter(date) },
                label = { Text(date.label) },
                modifier = Modifier.testTag("date_filter_${date.name.lowercase()}")
            )
        }
        if (state.selectedPackage != null) {
            item("app_filter") {
                FilterChip(
                    selected = true,
                    onClick = { viewModel.setSelectedPackage(null) },
                    label = { Text("Clear app filter") },
                    leadingIcon = { Icon(Icons.Default.Close, null, Modifier.size(Spacing.lg)) },
                    modifier = Modifier.testTag("clear_app_filter_chip")
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationCard(
    item: NotificationItem,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    onToggleSelect: () -> Unit,
    onDelete: () -> Unit,
    onFilterApp: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val textStyles = MaterialTheme.typography
    val formattedTime = remember(item.timestamp) {
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(item.timestamp))
    }
    val iconSize = with(LocalDensity.current) { Spacing.section.roundToPx() }
    val appIcon = remember(context, item.packageName, iconSize) {
        runCatching {
            context.packageManager.getApplicationIcon(item.packageName)
                .toBitmap(iconSize, iconSize).asImageBitmap()
        }.getOrNull()
    }
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    var showDetail by rememberSaveable(item.id) { mutableStateOf(false) }
    var showMenu by rememberSaveable(item.id) { mutableStateOf(false) }
    val icon = when (item.type) {
        NotificationType.MESSAGING -> Icons.AutoMirrored.Filled.Chat
        NotificationType.PROGRESS -> Icons.Default.Download
        else -> Icons.Default.Notifications
    }
    val avatarColor = when (item.type) {
        NotificationType.MESSAGING -> SuccessGreenContainer
        NotificationType.PROGRESS -> colors.tertiaryContainer
        NotificationType.SYSTEM -> colors.primaryContainer
        NotificationType.STANDARD -> colors.secondaryContainer
    }
    val avatarInk = when (item.type) {
        NotificationType.MESSAGING -> OnSuccessGreenContainer
        NotificationType.PROGRESS -> colors.onTertiaryContainer
        NotificationType.SYSTEM -> colors.onPrimaryContainer
        NotificationType.STANDARD -> colors.onSecondaryContainer
    }

    if (showDetail) NotificationDetailDialog(item = item, onDismiss = { showDetail = false })

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLowest,
        border = BorderStroke(Spacing.hairline, if (isSelected) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
            .combinedClickable(
                onClickLabel = if (isMultiSelectMode) "Toggle selection" else "Toggle full preview",
                onClick = { if (isMultiSelectMode) onToggleSelect() else expanded = !expanded },
                onLongClickLabel = "Notification options",
                onLongClick = { if (isMultiSelectMode) onToggleSelect() else showMenu = true }
            )
            .testTag("notification_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.md, end = Spacing.xs, top = Spacing.md, bottom = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = avatarColor,
                contentColor = avatarInk,
                modifier = Modifier.size(Spacing.avatar)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (!isMultiSelectMode && appIcon != null) {
                        Image(appIcon, null, Modifier.size(Spacing.section))
                    } else {
                        Icon(
                            imageVector = if (!isMultiSelectMode) icon else if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (!isMultiSelectMode) null else if (isSelected) "Selected" else "Unselected"
                        )
                    }
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        item.appName,
                        Modifier.weight(1f),
                        style = textStyles.labelLarge,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        formattedTime,
                        style = textStyles.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                val headline = item.title.takeIf { it.isNotBlank() && it != item.appName } ?: item.sender
                if (!headline.isNullOrBlank()) {
                    Text(
                        headline,
                        style = textStyles.titleSmall,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.text.isNotBlank()) {
                    ClickableUrlText(
                        text = item.text,
                        color = colors.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expanded) {
                    Text(
                        when (item.retentionType) {
                            RecordingPolicy.PERMANENT -> "Kept until deleted"
                            RecordingPolicy.TEMPORARY -> "Expires automatically"
                            RecordingPolicy.IGNORE -> "Ignored policy"
                        },
                        style = textStyles.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            if (!isMultiSelectMode) {
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.testTag("more_menu_button_${item.id}")) {
                        Icon(Icons.Default.MoreVert, "Notification options", tint = colors.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("View details") }, onClick = {
                            showMenu = false
                            showDetail = true
                        })
                        DropdownMenuItem(text = { Text("Filter by ${item.appName}") }, onClick = {
                            showMenu = false
                            onFilterApp()
                        })
                        DropdownMenuItem(text = { Text("Copy text") }, onClick = {
                            showMenu = false
                            copySensitiveText(context, "Notification", listOf(item.title, item.text).filter(String::isNotBlank).joinToString("\n"))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        })
                        DropdownMenuItem(text = { Text("Share") }, onClick = {
                            showMenu = false
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "[${item.appName}] ${item.title}\n${item.text}")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share notification"))
                        })
                        DropdownMenuItem(text = { Text("Delete", color = colors.error) }, onClick = {
                            showMenu = false
                            onDelete()
                        })
                    }
                }
            }
        }
    }
}
