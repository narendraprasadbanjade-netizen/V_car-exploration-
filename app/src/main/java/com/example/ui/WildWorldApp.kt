package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.core.AppDestination
import com.example.ui.screens.*
import com.example.ui.theme.*

private data class NavTabItem(
    val dest: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val hubTabs = listOf(
    NavTabItem(AppDestination.MENU, "Hub", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTabItem(AppDestination.MAP, "Map", Icons.Filled.Map, Icons.Outlined.Map),
    NavTabItem(AppDestination.GARAGE, "Garage", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    NavTabItem(AppDestination.MISSIONS, "Missions", Icons.Filled.Flag, Icons.Outlined.Flag),
    NavTabItem(AppDestination.SAVES, "Saves", Icons.Filled.Save, Icons.Outlined.Save),
    NavTabItem(AppDestination.STUDIO, "Studio", Icons.Filled.Architecture, Icons.Outlined.Architecture)
)

@Composable
fun WildWorldApp(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.destination == AppDestination.PLAY) {
        Box(modifier = Modifier.fillMaxSize()) {
            GameplayScreen(uiState = uiState, viewModel = viewModel)
            ToastOverlay(uiState.statusToast)
        }
        return
    }

    // Back handler on secondary hub tabs returns to main Hub
    BackHandler(enabled = uiState.destination != AppDestination.MENU) {
        viewModel.navigate(AppDestination.MENU)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        val useRail = maxWidth >= 700.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = AbyssalSlate,
                    contentColor = TextPrimary,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                ) {
                    Spacer(Modifier.height(12.dp))
                    hubTabs.forEach { tab ->
                        val selected = uiState.destination == tab.dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.navigate(tab.dest) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ObsidianNight,
                                selectedTextColor = AmberGold,
                                indicatorColor = AmberGold,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    DestinationHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        contentPadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End).asPaddingValues()
                    )
                    ToastOverlay(uiState.statusToast)
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianNight,
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                bottomBar = {
                    NavigationBar(
                        containerColor = AbyssalSlate,
                        contentColor = TextPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        hubTabs.forEach { tab ->
                            val selected = uiState.destination == tab.dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(tab.dest) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianNight,
                                    selectedTextColor = AmberGold,
                                    indicatorColor = AmberGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    DestinationHost(uiState = uiState, viewModel = viewModel, contentPadding = innerPadding)
                    ToastOverlay(uiState.statusToast)
                }
            }
        }
    }
}

@Composable
private fun DestinationHost(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues
) {
    when (uiState.destination) {
        AppDestination.MENU -> MainMenuScreen(uiState, viewModel, contentPadding)
        AppDestination.MAP -> WorldMapScreen(uiState, viewModel, contentPadding)
        AppDestination.GARAGE -> GarageScreen(uiState, viewModel, contentPadding)
        AppDestination.MISSIONS -> MissionsScreen(uiState, viewModel, contentPadding)
        AppDestination.SAVES -> SavesAndSettingsScreen(uiState, viewModel, contentPadding)
        AppDestination.STUDIO -> StudioPipelineScreen(uiState, viewModel, contentPadding)
        AppDestination.PLAY -> Unit
    }
}

@Composable
private fun BoxScope.ToastOverlay(message: String?) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp, start = 20.dp, end = 20.dp)
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SteelSurfaceHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberSoft,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}
