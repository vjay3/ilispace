package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.orbital.CountryOwnerInfo
import com.example.orbital.TrackedSatellite
import com.example.ui.theme.BelowHorizonAmber
import com.example.ui.theme.BelowHorizonAmberContainer
import com.example.ui.theme.HorizonEmerald
import com.example.ui.theme.HorizonEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpaceOutline
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.TelemetrySmallStyle
import com.example.ui.theme.TelemetryValueStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SatelliteDetailSheet(
    satellite: TrackedSatellite,
    ownerInfo: CountryOwnerInfo?,
    isLoadingOwner: Boolean,
    onDismiss: () -> Unit,
    onFocusOnGlobe: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRawTle by remember { mutableStateOf(false) }

    val above = satellite.topocentric.isAboveHorizon
    val regime = remember(satellite.position.altitudeKm) {
        when {
            satellite.position.altitudeKm < 2000.0 -> "LEO"
            satellite.position.altitudeKm < 34000.0 -> "MEO"
            satellite.position.altitudeKm < 38000.0 -> "GEO"
            else -> "HEO"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpacePanel,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (above) HorizonEmeraldContainer else BelowHorizonAmberContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ownerInfo?.flagEmoji ?: "🛰️",
                            fontSize = 24.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = satellite.record.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val countryText = when {
                            ownerInfo != null && ownerInfo.ownerCode != "UNK" -> ownerInfo.countryName
                            isLoadingOwner -> "Looking up country…"
                            else -> "Owner unknown"
                        }
                        Text(
                            text = "$countryText · NORAD ${satellite.record.noradId} · $regime",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("detail_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Visibility status badge
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = stringResource(if (above) R.string.status_above_horizon else R.string.status_below_horizon),
                    tint = if (above) HorizonEmerald else BelowHorizonAmber,
                    bg = if (above) HorizonEmeraldContainer else BelowHorizonAmberContainer
                )
                StatusPill(
                    text = if (satellite.record.elements.isDeepSpace) "J2 DEEP SPACE" else "SGP4 NEAR-EARTH",
                    tint = OrbitalCyan,
                    bg = SpaceSurface
                )
            }

            Spacer(Modifier.height(16.dp))

            // Country / Operator Banner Tile
            val ownerDisplay = when {
                ownerInfo != null && ownerInfo.ownerCode != "UNK" -> "${ownerInfo.flagEmoji}  ${ownerInfo.countryName} (${ownerInfo.ownerCode})"
                isLoadingOwner -> "🛰️  Checking CelesTrak SATCAT…"
                else -> "🛰️  Unknown"
            }
            TelemetryTile("COUNTRY / OPERATOR", ownerDisplay, Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))

            // Primary Telemetry Grid
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryTile("ALTITUDE", String.format(Locale.US, "%.1f km", satellite.position.altitudeKm), Modifier.weight(1f))
                TelemetryTile("SPEED", String.format(Locale.US, "%.2f km/s", satellite.position.velocityKmPerSec), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryTile("ELEVATION", String.format(Locale.US, "%.1f°", satellite.topocentric.elevationDeg), Modifier.weight(1f), highlight = above)
                TelemetryTile("AZIMUTH", String.format(Locale.US, "%.1f°", satellite.topocentric.azimuthDeg), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryTile("SLANT RANGE", String.format(Locale.US, "%.0f km", satellite.topocentric.slantRangeKm), Modifier.weight(1f))
                TelemetryTile("PERIOD", String.format(Locale.US, "%.1f min", satellite.record.elements.periodMinutes), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryTile("LATITUDE", String.format(Locale.US, "%.3f°", satellite.position.latitudeDeg), Modifier.weight(1f))
                TelemetryTile("LONGITUDE", String.format(Locale.US, "%.3f°", satellite.position.longitudeDeg), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryTile("INCLINATION", String.format(Locale.US, "%.2f°", Math.toDegrees(satellite.record.elements.inclinationRad)), Modifier.weight(1f))
                TelemetryTile("ECCENTRICITY", String.format(Locale.US, "%.5f", satellite.record.elements.eccentricity), Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onFocusOnGlobe,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_focus_globe_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrbitalCyan,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_focus_globe), style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = SpaceOutline.copy(alpha = 0.6f))

            // Expandable raw TLE section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRawTle = !showRawTle }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Raw Two-Line Element (TLE)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (showRawTle) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = showRawTle) {
                Surface(
                    color = SpaceSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SpaceOutline, RoundedCornerShape(10.dp))
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "Epoch: ${satellite.record.elements.epochYear} · Day ${String.format(Locale.US, "%.4f", satellite.record.elements.epochDay)}",
                            style = TelemetrySmallStyle,
                            color = OrbitalCyan
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${satellite.record.line1}\n${satellite.record.line2}",
                            style = TelemetrySmallStyle.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(50))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        color = SpaceSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = if (highlight) HorizonEmerald.copy(alpha = 0.45f) else SpaceOutline.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = TelemetryValueStyle,
                color = if (highlight) HorizonEmerald else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
