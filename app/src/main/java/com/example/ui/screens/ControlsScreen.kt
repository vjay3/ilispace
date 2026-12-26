package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.orbital.DisplayLimit
import com.example.orbital.SatelliteGroup
import com.example.orbital.SimSpeed
import com.example.ui.SpaceTrackerUiState
import com.example.ui.theme.BelowHorizonAmber
import com.example.ui.theme.HorizonEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceOutline
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.TelemetrySmallStyle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ControlsScreen(
    state: SpaceTrackerUiState,
    onPlaceQueryChanged: (String) -> Unit,
    onSearchPlace: () -> Unit,
    onApplyObserver: (name: String, lat: Double, lon: Double) -> Unit,
    onLocationMessage: (String?) -> Unit,
    onSelectGroup: (SatelliteGroup) -> Unit,
    onSelectLimit: (DisplayLimit) -> Unit,
    onFilterChanged: (String) -> Unit,
    onReloadCatalog: () -> Unit,
    onOpenDateTimeDialog: () -> Unit,
    onTogglePlay: () -> Unit,
    onSelectSpeed: (SimSpeed) -> Unit,
    onResetNow: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    var latInput by remember { mutableStateOf(String.format(Locale.US, "%.4f", state.observer.latitudeDeg)) }
    var lonInput by remember { mutableStateOf(String.format(Locale.US, "%.4f", state.observer.longitudeDeg)) }
    var coordError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.observer.latitudeDeg, state.observer.longitudeDeg) {
        latInput = String.format(Locale.US, "%.4f", state.observer.latitudeDeg)
        lonInput = String.format(Locale.US, "%.4f", state.observer.longitudeDeg)
    }

    @SuppressLint("MissingPermission")
    fun fetchDeviceLocation() {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        onLocationMessage("Acquiring GPS location…")
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onApplyObserver("Current GPS", location.latitude, location.longitude)
                } else {
                    fused.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            onApplyObserver("Last GPS fix", last.latitude, last.longitude)
                        } else {
                            onLocationMessage("Location unavailable right now. Enter coordinates manually.")
                        }
                    }.addOnFailureListener {
                        onLocationMessage("Could not read GPS location.")
                    }
                }
            }
            .addOnFailureListener {
                onLocationMessage("Could not read GPS location: ${it.message ?: "error"}")
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchDeviceLocation()
        } else {
            onLocationMessage("Location permission denied. You can still search a place or enter coordinates.")
        }
    }

    val utcFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceAbyss)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = contentPadding.calculateBottomPadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Controls & Data",
                style = MaterialTheme.typography.headlineMedium,
                color = StarWhite
            )

            // 1. Observation Location Card
            SectionCard(
                title = "Observation Location",
                icon = Icons.Outlined.LocationOn,
                iconTint = HorizonEmerald
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.placeQuery,
                        onValueChange = onPlaceQueryChanged,
                        label = { Text("Search a place") },
                        placeholder = { Text("e.g. Nashik, India") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("place_search_input")
                    )
                    Button(
                        onClick = onSearchPlace,
                        enabled = !state.isSearchingPlace,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrbitalCyan,
                            contentColor = SpaceVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("place_search_button")
                    ) {
                        if (state.isSearchingPlace) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SpaceVoid)
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.action_find))
                        }
                    }
                }

                if (state.placeError != null) {
                    Text(
                        text = state.placeError,
                        style = MaterialTheme.typography.bodySmall,
                        color = BelowHorizonAmber
                    )
                }

                if (state.placeResults.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, SpaceOutline, RoundedCornerShape(12.dp))
                    ) {
                        state.placeResults.forEachIndexed { idx, place ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SpaceSurface)
                                    .clickable {
                                        onApplyObserver(place.shortName, place.latitudeDeg, place.longitudeDeg)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(place.shortName, style = MaterialTheme.typography.titleSmall, color = StarWhite)
                                Text(
                                    place.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx < state.placeResults.lastIndex) {
                                HorizontalDivider(color = SpaceOutline.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latInput,
                        onValueChange = { latInput = it; coordError = null },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lat_input")
                    )
                    OutlinedTextField(
                        value = lonInput,
                        onValueChange = { lonInput = it; coordError = null },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lon_input")
                    )
                }

                if (coordError != null) {
                    Text(coordError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val lat = latInput.toDoubleOrNull()
                            val lon = lonInput.toDoubleOrNull()
                            if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                                coordError = "Latitude must be -90..90 and longitude -180..180."
                            } else {
                                onApplyObserver(
                                    String.format(Locale.US, "%.2f°, %.2f°", lat, lon),
                                    lat,
                                    lon
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("apply_coords_button")
                    ) {
                        Text(stringResource(R.string.action_apply_coords))
                    }

                    Button(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                fetchDeviceLocation()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HorizonEmerald,
                            contentColor = SpaceVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("use_location_button")
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("GPS", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (state.locationMessage != null) {
                    Text(
                        text = state.locationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = HorizonEmerald
                    )
                }
            }

            // 2. Catalogue & Filters Card
            SectionCard(
                title = "Catalogue & Filters",
                icon = Icons.Outlined.SatelliteAlt,
                iconTint = OrbitalCyan
            ) {
                Text("Orbital group", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SatelliteGroup.entries.forEach { group ->
                        SelectChip(
                            label = group.label,
                            selected = state.group == group,
                            onClick = { onSelectGroup(group) },
                            testTag = "controls_group_${group.apiKey}"
                        )
                    }
                }

                Text("Display limit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DisplayLimit.entries.forEach { limit ->
                        SelectChip(
                            label = limit.label,
                            selected = state.displayLimit == limit,
                            onClick = { onSelectLimit(limit) },
                            modifier = Modifier.weight(1f),
                            testTag = "limit_${limit.name}"
                        )
                    }
                }

                OutlinedTextField(
                    value = state.filterQuery,
                    onValueChange = onFilterChanged,
                    label = { Text("Filter by name or NORAD ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("controls_filter_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.totalCatalogCount} records loaded",
                            style = MaterialTheme.typography.titleSmall,
                            color = StarWhite
                        )
                        val cacheLabel = state.fetchedAtMillis?.let {
                            val stamp = SimpleDateFormat("HH:mm 'UTC'", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }.format(Date(it))
                            if (state.fromCache) "Cached · $stamp" else "Live · $stamp"
                        } ?: "Not yet fetched"
                        Text(
                            text = cacheLabel,
                            style = TelemetrySmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onReloadCatalog,
                        enabled = !state.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrbitalCyan,
                            contentColor = SpaceVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("controls_reload_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SpaceVoid)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Reload")
                    }
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = BelowHorizonAmber
                    )
                }
            }

            // 3. Time Simulation Card
            SectionCard(
                title = "Time Simulation",
                icon = Icons.Outlined.Schedule,
                iconTint = OrbitalCyan
            ) {
                Surface(
                    color = SpaceSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SpaceOutline, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenDateTimeDialog)
                        .testTag("controls_utc_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Simulation time (UTC)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(utcFormatter.format(Date(state.epochMillis)), style = MaterialTheme.typography.titleMedium, color = StarWhite)
                        }
                        Text("Edit", style = MaterialTheme.typography.labelLarge, color = OrbitalCyan)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTogglePlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isPlaying) BelowHorizonAmber else OrbitalCyan,
                            contentColor = SpaceVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play))
                    }
                    OutlinedButton(
                        onClick = onResetNow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_now))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SimSpeed.entries.forEach { spd ->
                        SelectChip(
                            label = spd.label,
                            selected = state.simSpeed == spd,
                            onClick = { onSelectSpeed(spd) },
                            modifier = Modifier.weight(1f),
                            testTag = "controls_speed_${spd.factor}"
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.disclaimer_time),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 4. Data Source & Educational Notes
            SectionCard(
                title = "Data Source & Notes",
                icon = Icons.Outlined.Info,
                iconTint = BelowHorizonAmber
            ) {
                Text(
                    text = stringResource(R.string.disclaimer_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Surface(
        color = SpacePanel,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SpaceOutline.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = StarWhite)
            }
            content()
        }
    }
}

@Composable
private fun SelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        color = if (selected) OrbitalCyan.copy(alpha = 0.2f) else SpaceSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .border(
                1.dp,
                if (selected) OrbitalCyan else SpaceOutline,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) OrbitalCyan else StarWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SpaceSurface,
    unfocusedContainerColor = SpaceSurface,
    focusedBorderColor = OrbitalCyan,
    unfocusedBorderColor = SpaceOutline
)
