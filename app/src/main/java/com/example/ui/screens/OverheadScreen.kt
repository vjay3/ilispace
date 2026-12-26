package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.orbital.TrackedSatellite
import com.example.ui.SpaceTrackerUiState
import com.example.ui.components.SkyRadarCanvas
import com.example.ui.theme.HorizonEmerald
import com.example.ui.theme.HorizonEmeraldContainer
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceOutline
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.StarWhite
import com.example.ui.theme.TelemetrySmallStyle
import com.example.ui.theme.TelemetryValueStyle
import java.util.Locale

@Composable
fun OverheadScreen(
    state: SpaceTrackerUiState,
    onFilterChanged: (String) -> Unit,
    onSatelliteSelected: (Int) -> Unit,
    onEditLocation: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceAbyss)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = contentPadding.calculateBottomPadding())
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Overhead Sky",
                    style = MaterialTheme.typography.headlineMedium,
                    color = StarWhite
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEditLocation)
                        .padding(vertical = 2.dp)
                        .testTag("overhead_location_chip")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = HorizonEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s · %.2f°, %.2f°",
                            state.observer.name,
                            state.observer.latitudeDeg,
                            state.observer.longitudeDeg
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                color = HorizonEmeraldContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier.border(1.dp, HorizonEmerald.copy(alpha = 0.5f), RoundedCornerShape(50))
            ) {
                Text(
                    text = "${state.aboveHorizonSatellites.size} above",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = HorizonEmerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RadarPanel(
                        state = state,
                        onSatelliteSelected = onSatelliteSelected,
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .padding(bottom = 16.dp)
                    )
                    Column(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                        FilterBar(query = state.filterQuery, onFilterChanged = onFilterChanged)
                        Spacer(Modifier.height(10.dp))
                        OverheadList(
                            satellites = state.aboveHorizonSatellites,
                            selectedNoradId = state.selectedNoradId,
                            isLoading = state.isLoading,
                            onSatelliteSelected = onSatelliteSelected,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        RadarPanel(
                            state = state,
                            onSatelliteSelected = onSatelliteSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(265.dp)
                        )
                    }
                    item {
                        FilterBar(query = state.filterQuery, onFilterChanged = onFilterChanged)
                    }
                    if (state.aboveHorizonSatellites.isEmpty()) {
                        item {
                            EmptyOverheadState(isLoading = state.isLoading)
                        }
                    } else {
                        items(
                            items = state.aboveHorizonSatellites.take(80),
                            key = { it.record.noradId }
                        ) { sat ->
                            OverheadSatelliteRow(
                                sat = sat,
                                selected = sat.record.noradId == state.selectedNoradId,
                                onClick = { onSatelliteSelected(sat.record.noradId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarPanel(
    state: SpaceTrackerUiState,
    onSatelliteSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SpacePanel,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(1.dp, SpaceOutline.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            SkyRadarCanvas(
                aboveHorizon = state.aboveHorizonSatellites,
                selectedNoradId = state.selectedNoradId,
                onSatelliteTapped = onSatelliteSelected,
                contentDescriptionText = stringResource(R.string.cd_sky_radar)
            )
            Text(
                text = state.group.shortLabel.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = OrbitalCyan.copy(alpha = 0.8f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            )
            Text(
                text = "TAP BLIP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun FilterBar(
    query: String,
    onFilterChanged: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onFilterChanged,
        placeholder = { Text("Filter by name or NORAD ID") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onFilterChanged("") }) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear_search)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SpacePanel,
            unfocusedContainerColor = SpacePanel,
            focusedBorderColor = OrbitalCyan,
            unfocusedBorderColor = SpaceOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overhead_filter_input")
    )
}

@Composable
private fun OverheadList(
    satellites: List<TrackedSatellite>,
    selectedNoradId: Int?,
    isLoading: Boolean,
    onSatelliteSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (satellites.isEmpty()) {
        EmptyOverheadState(isLoading = isLoading)
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(satellites.take(80), key = { it.record.noradId }) { sat ->
                OverheadSatelliteRow(
                    sat = sat,
                    selected = sat.record.noradId == selectedNoradId,
                    onClick = { onSatelliteSelected(sat.record.noradId) }
                )
            }
        }
    }
}

@Composable
private fun OverheadSatelliteRow(
    sat: TrackedSatellite,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) SpaceSurface else SpacePanel,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                1.dp,
                if (selected) OrbitalCyan.copy(alpha = 0.7f) else SpaceOutline.copy(alpha = 0.65f),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("overhead_sat_row_${sat.record.noradId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sat.record.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Az %.0f° · %.0f km range · Alt %.0f km",
                        sat.topocentric.azimuthDeg,
                        sat.topocentric.slantRangeKm,
                        sat.position.altitudeKm
                    ),
                    style = TelemetrySmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "%.1f°", sat.topocentric.elevationDeg),
                    style = TelemetryValueStyle,
                    color = HorizonEmerald
                )
                Text(
                    text = "ELEV",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyOverheadState(isLoading: Boolean) {
    Surface(
        color = SpacePanel,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SpaceOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Radar,
                contentDescription = null,
                tint = OrbitalCyan.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (isLoading) "Calculating passes above horizon…"
                else "No satellites currently above the horizon for this filter and location.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
