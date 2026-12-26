package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.SpaceTrackerViewModel
import com.example.ui.components.SatelliteDetailSheet
import com.example.ui.components.UtcDateTimeDialog
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.GlobeScreen
import com.example.ui.screens.OverheadScreen
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.OrbitalCyanContainer
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.SpaceTrackerTheme
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            SpaceTrackerTheme {
                SpaceTrackerApp()
            }
        }
    }
}

private data class NavTab(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(AppDestination.GLOBE, R.string.nav_globe, Icons.Rounded.Public, Icons.Outlined.Public, "nav_globe"),
    NavTab(AppDestination.OVERHEAD, R.string.nav_overhead, Icons.Rounded.Radar, Icons.Outlined.Radar, "nav_overhead"),
    NavTab(AppDestination.CONTROLS, R.string.nav_controls, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_controls"),
)

@Composable
private fun SpaceTrackerApp(
    viewModel: SpaceTrackerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Support system back gesture returning from secondary tabs to Globe
    if (state.destination != AppDestination.GLOBE) {
        BackHandler {
            viewModel.navigateTo(AppDestination.GLOBE)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = SpacePanel,
                    contentColor = StarWhite
                ) {
                    Spacer(Modifier.weight(1f))
                    NAV_TABS.forEach { tab ->
                        val selected = state.destination == tab.destination
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(tab.destination) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = OrbitalCyan,
                                selectedTextColor = OrbitalCyan,
                                indicatorColor = OrbitalCyanContainer,
                                unselectedIconColor = StarWhite.copy(alpha = 0.65f),
                                unselectedTextColor = StarWhite.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                ScreenContent(
                    state = state,
                    viewModel = viewModel,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Scaffold(
                containerColor = SpaceVoid,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = SpacePanel,
                        contentColor = StarWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = state.destination == tab.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(tab.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OrbitalCyan,
                                    selectedTextColor = OrbitalCyan,
                                    indicatorColor = OrbitalCyanContainer,
                                    unselectedIconColor = StarWhite.copy(alpha = 0.65f),
                                    unselectedTextColor = StarWhite.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                ScreenContent(
                    state = state,
                    viewModel = viewModel,
                    contentPadding = innerPadding,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (state.showDetailSheet && state.selectedSatellite != null) {
        SatelliteDetailSheet(
            satellite = state.selectedSatellite!!,
            ownerInfo = state.selectedOwner,
            isLoadingOwner = state.isLoadingOwner,
            onDismiss = viewModel::dismissDetailSheet,
            onFocusOnGlobe = viewModel::focusOnSelectedSatellite
        )
    }

    if (state.showDateTimeDialog) {
        UtcDateTimeDialog(
            initialEpochMillis = state.epochMillis,
            onDismiss = { viewModel.setDateTimeDialogVisible(false) },
            onApplyUtcMillis = viewModel::setExactUtcTime,
            onResetNow = {
                viewModel.resetToNow()
                viewModel.setDateTimeDialogVisible(false)
            }
        )
    }
}

@Composable
private fun ScreenContent(
    state: com.example.ui.SpaceTrackerUiState,
    viewModel: SpaceTrackerViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        when (state.destination) {
            AppDestination.GLOBE -> GlobeScreen(
                state = state,
                onSelectGroup = viewModel::selectGroup,
                onRefresh = { viewModel.loadCatalog(forceRefresh = true) },
                onSatelliteTapped = { id -> viewModel.selectSatellite(id, openSheet = false) },
                onOpenSelectedSheet = {
                    state.selectedNoradId?.let { viewModel.selectSatellite(it, openSheet = true) }
                },
                onClearSelection = viewModel::clearSelection,
                onToggleTerminator = viewModel::toggleTerminator,
                onToggleOrbitTrack = viewModel::toggleOrbitTrack,
                onFocusObserver = viewModel::focusOnObserver,
                onTogglePlay = viewModel::togglePlayPause,
                onCycleSpeed = viewModel::cycleSpeed,
                onResetNow = viewModel::resetToNow,
                onOpenDateTimeDialog = { viewModel.setDateTimeDialogVisible(true) },
                contentPadding = contentPadding
            )

            AppDestination.OVERHEAD -> OverheadScreen(
                state = state,
                onFilterChanged = viewModel::updateFilterQuery,
                onSatelliteSelected = { id -> viewModel.selectSatellite(id, openSheet = true) },
                onEditLocation = { viewModel.navigateTo(AppDestination.CONTROLS) },
                contentPadding = contentPadding
            )

            AppDestination.CONTROLS -> ControlsScreen(
                state = state,
                onPlaceQueryChanged = viewModel::updatePlaceQuery,
                onSearchPlace = viewModel::searchPlace,
                onApplyObserver = viewModel::updateObserver,
                onLocationMessage = viewModel::setLocationMessage,
                onSelectGroup = viewModel::selectGroup,
                onSelectLimit = viewModel::updateDisplayLimit,
                onFilterChanged = viewModel::updateFilterQuery,
                onReloadCatalog = { viewModel.loadCatalog(forceRefresh = true) },
                onOpenDateTimeDialog = { viewModel.setDateTimeDialogVisible(true) },
                onTogglePlay = viewModel::togglePlayPause,
                onSelectSpeed = viewModel::setSpeed,
                onResetNow = viewModel::resetToNow,
                contentPadding = contentPadding
            )
        }
    }
}
