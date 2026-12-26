package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.orbital.CountryOwnerInfo
import com.example.orbital.SatelliteGroup
import com.example.orbital.TrackedSatellite
import com.example.ui.SpaceTrackerUiState
import com.example.ui.components.EarthGlobe3D
import com.example.ui.theme.BelowHorizonAmber
import com.example.ui.theme.HorizonEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceOutline
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.TelemetrySmallStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun GlobeScreen(
    state: SpaceTrackerUiState,
    onSelectGroup: (SatelliteGroup) -> Unit,
    onRefresh: () -> Unit,
    onSatelliteTapped: (Int) -> Unit,
    onOpenSelectedSheet: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleTerminator: () -> Unit,
    onToggleOrbitTrack: () -> Unit,
    onFocusObserver: () -> Unit,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onResetNow: () -> Unit,
    onOpenDateTimeDialog: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val utcFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val utcText = remember(state.epochMillis) { utcFormatter.format(Date(state.epochMillis)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
    ) {
        // Full-bleed interactive 3D Earth globe
        EarthGlobe3D(
            satellites = state.displayedSatellites,
            selectedSatellite = state.selectedSatellite,
            selectedOwner = state.selectedOwner,
            selectedOrbitTrack = state.selectedOrbitTrack,
            observer = state.observer,
            subsolarPoint = state.subsolarPoint,
            showTerminator = state.showTerminator,
            showOrbitTrack = state.showOrbitTrack,
            cameraTarget = state.cameraTarget,
            onSatelliteTapped = onSatelliteTapped,
            onCalloutTapped = onOpenSelectedSheet,
            contentDescriptionText = stringResource(R.string.cd_globe_view),
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top vignette for crisp HUD legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(SpaceAbyss.copy(alpha = 0.88f), Color.Transparent)
                    )
                )
        )

        // Top HUD Header + Catalogue Pills
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.brand_prefix) + " ",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = StarWhite
                        )
                        Text(
                            text = stringResource(R.string.brand_suffix),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            color = OrbitalCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${state.displayedSatellites.size} shown · ${state.aboveHorizonSatellites.size} overhead",
                            style = TelemetrySmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = OrbitalCyan
                            )
                        }
                    }
                }

                // Refresh catalogue button
                Surface(
                    color = SpacePanel.copy(alpha = 0.82f),
                    shape = CircleShape,
                    modifier = Modifier
                        .border(1.dp, SpaceOutline.copy(alpha = 0.8f), CircleShape)
                ) {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !state.isLoading,
                        modifier = Modifier.testTag("globe_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = if (state.isLoading) MaterialTheme.colorScheme.onSurfaceVariant else OrbitalCyan
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Scrollable group filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SatelliteGroup.entries.forEach { group ->
                    val selected = state.group == group
                    Surface(
                        color = if (selected) OrbitalCyan else SpacePanel.copy(alpha = 0.80f),
                        contentColor = if (selected) SpaceVoid else StarWhite,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .border(
                                width = 1.dp,
                                color = if (selected) OrbitalCyan else SpaceOutline.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { onSelectGroup(group) }
                            .testTag("group_chip_${group.apiKey}")
                    ) {
                        Text(
                            text = group.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Right-side utility buttons (Terminator, Orbit Track, Center Observer)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlobeUtilityButton(
                active = state.showTerminator,
                onClick = onToggleTerminator,
                icon = if (state.showTerminator) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(R.string.cd_toggle_terminator),
                testTag = "toggle_terminator_button"
            )
            GlobeUtilityButton(
                active = state.showOrbitTrack,
                onClick = onToggleOrbitTrack,
                icon = Icons.Outlined.Timeline,
                contentDescription = "Toggle orbit track",
                testTag = "toggle_orbit_button"
            )
            GlobeUtilityButton(
                active = false,
                onClick = onFocusObserver,
                icon = Icons.Outlined.MyLocation,
                contentDescription = stringResource(R.string.cd_center_observer),
                testTag = "center_observer_button"
            )
        }

        // Empty / Error overlay if no catalogue loaded yet
        if (state.totalCatalogCount == 0 && (state.isLoading || state.errorMessage != null)) {
            Surface(
                color = SpacePanel.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .border(1.dp, SpaceOutline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = OrbitalCyan)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StarWhite
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SatelliteAlt,
                            contentDescription = null,
                            tint = BelowHorizonAmber,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = state.errorMessage ?: "Unable to load catalogue",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StarWhite
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrbitalCyan,
                                contentColor = SpaceVoid
                            ),
                            modifier = Modifier.testTag("retry_load_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // Bottom HUD: Legend + Selected Satellite Banner + Time Control Deck
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = contentPadding.calculateBottomPadding() + 10.dp)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact legend pill when no satellite is selected
            if (state.selectedSatellite == null && state.totalCatalogCount > 0) {
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(OrbitalCyan, "Above horizon")
                    LegendDot(BelowHorizonAmber, "Below")
                    LegendDot(HorizonEmerald, "Observer")
                }
            }

            // Selected satellite quick-peek banner
            AnimatedVisibility(
                visible = state.selectedSatellite != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                state.selectedSatellite?.let { sat ->
                    SelectedQuickCard(
                        satellite = sat,
                        ownerInfo = state.selectedOwner,
                        onOpenDetails = onOpenSelectedSheet,
                        onDismiss = onClearSelection
                    )
                }
            }

            // Compact Time Control Deck
            Surface(
                color = SpacePanel.copy(alpha = 0.90f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SpaceOutline.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (state.isPlaying) OrbitalCyan else SpaceSurface)
                            .testTag("play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = if (state.isPlaying) SpaceVoid else OrbitalCyan
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    // Tap UTC readout to pick exact date & time
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenDateTimeDialog)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("utc_time_readout")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (state.isLiveClock) HorizonEmerald else OrbitalCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    state.isPlaying -> "SIMULATING · ${state.simSpeed.label}"
                                    state.isLiveClock -> "LIVE UTC"
                                    else -> "PAUSED UTC"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.isLiveClock) HorizonEmerald else OrbitalCyan
                            )
                        }
                        Text(
                            text = utcText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp
                            ),
                            color = StarWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Speed cycle pill
                    Surface(
                        color = SpaceSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, SpaceOutline, RoundedCornerShape(10.dp))
                            .clickable(onClick = onCycleSpeed)
                            .testTag("speed_cycle_button")
                    ) {
                        Text(
                            text = state.simSpeed.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = OrbitalCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    // Now reset chip
                    Surface(
                        color = if (state.isLiveClock) HorizonEmerald.copy(alpha = 0.16f) else SpaceSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (state.isLiveClock) HorizonEmerald.copy(alpha = 0.5f) else SpaceOutline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(onClick = onResetNow)
                            .testTag("now_reset_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_now),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.isLiveClock) HorizonEmerald else StarWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobeUtilityButton(
    active: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String
) {
    Surface(
        color = if (active) OrbitalCyan.copy(alpha = 0.22f) else SpacePanel.copy(alpha = 0.80f),
        shape = CircleShape,
        modifier = Modifier.border(
            1.dp,
            if (active) OrbitalCyan.copy(alpha = 0.7f) else SpaceOutline.copy(alpha = 0.8f),
            CircleShape
        )
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) OrbitalCyan else StarWhite.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Surface(
        color = SpacePanel.copy(alpha = 0.74f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, SpaceOutline.copy(alpha = 0.6f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = StarWhite.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun SelectedQuickCard(
    satellite: TrackedSatellite,
    ownerInfo: CountryOwnerInfo?,
    onOpenDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val above = satellite.topocentric.isAboveHorizon
    val accent = if (above) HorizonEmerald else BelowHorizonAmber
    val flag = ownerInfo?.flagEmoji ?: "🛰️"
    val countryLabel = if (ownerInfo != null && ownerInfo.ownerCode != "UNK") {
        "${ownerInfo.countryName} · "
    } else {
        ""
    }
    Surface(
        color = SpacePanel.copy(alpha = 0.94f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetails)
            .testTag("selected_satellite_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = flag,
                fontSize = 24.sp,
                modifier = Modifier.testTag("selected_country_flag")
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = satellite.record.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%sAlt %.0f km · El %.1f° · %.2f km/s",
                        countryLabel,
                        satellite.position.altitudeKm,
                        satellite.topocentric.elevationDeg,
                        satellite.position.velocityKmPerSec
                    ),
                    style = TelemetrySmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("clear_selected_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear selected satellite",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
