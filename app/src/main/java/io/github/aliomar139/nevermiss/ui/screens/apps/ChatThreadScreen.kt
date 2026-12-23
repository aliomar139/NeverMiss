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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.components.ClickableUrlText
import io.github.aliomar139.nevermiss.ui.components.NotificationDetailDialog
import io.github.aliomar139.nevermiss.ui.components.shareExport
import io.github.aliomar139.nevermiss.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Full Chat Thread Screen (Allows viewing entire conversation messages chronologically)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatThreadDetailView(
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
