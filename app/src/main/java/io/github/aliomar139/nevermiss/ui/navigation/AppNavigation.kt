package io.github.aliomar139.nevermiss.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aliomar139.nevermiss.R
import io.github.aliomar139.nevermiss.ui.MainViewModel
import io.github.aliomar139.nevermiss.ui.components.NeverMissMark
import io.github.aliomar139.nevermiss.ui.screens.apps.AppsScreen
import io.github.aliomar139.nevermiss.ui.screens.health.HealthScreen
import io.github.aliomar139.nevermiss.ui.screens.settings.SettingsScreen
import io.github.aliomar139.nevermiss.ui.screens.setup.SetupScreen
import io.github.aliomar139.nevermiss.ui.screens.timeline.TimelineScreen
import io.github.aliomar139.nevermiss.ui.theme.Spacing

private enum class Destination(
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
    val tag: String
) {
    History("History", Icons.Filled.History, Icons.Outlined.History, "nav_timeline"),
    Apps("Apps", Icons.Filled.Apps, Icons.Outlined.Apps, "nav_apps"),
    Status("Status", Icons.Filled.HealthAndSafety, Icons.Outlined.HealthAndSafety, "nav_health"),
    Settings("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val isSetupCompleted by viewModel.isSetupCompleted.collectAsStateWithLifecycle()
    var showSetup by rememberSaveable { mutableStateOf(false) }
    var selectedIndex by rememberSaveable { mutableIntStateOf(Destination.History.ordinal) }

    BackHandler(enabled = showSetup) { showSetup = false }
    if (!isSetupCompleted || showSetup) {
        SetupScreen(viewModel = viewModel, onSetupFinished = { showSetup = false })
        return
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val colors = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("main_app_scaffold"),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeverMissMark(Modifier.size(Spacing.avatar))
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    scrolledContainerColor = colors.surfaceContainerLow
                ),
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = colors.outlineVariant)
                NavigationBar(
                    containerColor = colors.surfaceContainerLow,
                    tonalElevation = Spacing.none,
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    Destination.entries.forEach { destination ->
                        val selected = selectedIndex == destination.ordinal
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedIndex = destination.ordinal },
                            icon = { Icon(if (selected) destination.selectedIcon else destination.icon, null) },
                            label = { Text(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = colors.primaryContainer,
                                selectedIconColor = colors.onPrimaryContainer,
                                selectedTextColor = colors.primary,
                                unselectedIconColor = colors.onSurfaceVariant,
                                unselectedTextColor = colors.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(destination.tag)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (Destination.entries[selectedIndex]) {
                Destination.History -> TimelineScreen(
                    viewModel = viewModel,
                    onOpenStatus = { selectedIndex = Destination.Status.ordinal }
                )
                Destination.Apps -> AppsScreen(viewModel)
                Destination.Status -> HealthScreen(viewModel)
                Destination.Settings -> SettingsScreen(viewModel, onNavigateToSetup = { showSetup = true })
            }
        }
    }
}
