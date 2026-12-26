package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.orbital.TrackedSatellite
import com.example.ui.theme.HorizonEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MistBlue
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpaceOutline
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class RadarDot(val noradId: Int, val x: Float, val y: Float)

/**
 * Interactive polar Azimuth-Elevation sky radar centered on the observer's zenith.
 * Outer ring = 0° horizon, inner rings = 30° & 60° elevation, center = 90° zenith.
 */
@Composable
fun SkyRadarCanvas(
    aboveHorizon: List<TrackedSatellite>,
    selectedNoradId: Int?,
    onSatelliteTapped: (Int) -> Unit,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var lastDots by remember { mutableStateOf<List<RadarDot>>(emptyList()) }

    val labelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = MistBlue
        )
    }
    val ringLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 9.sp,
            color = MistBlue.copy(alpha = 0.65f)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = contentDescriptionText }
            .pointerInput(aboveHorizon) {
                detectTapGestures { offset ->
                    val hitPx = 32f * density
                    var best: RadarDot? = null
                    var bestDist = hitPx * hitPx
                    for (dot in lastDots) {
                        val dx = dot.x - offset.x
                        val dy = dot.y - offset.y
                        val dSq = dx * dx + dy * dy
                        if (dSq < bestDist) {
                            bestDist = dSq
                            best = dot
                        }
                    }
                    best?.let { onSatelliteTapped(it.noradId) }
                }
            }
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val rMax = min(size.width, size.height) * 0.42f

        // Radar dome background
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E2C49), SpaceSurface, SpaceVoid),
                center = Offset(cx, cy),
                radius = rMax
            ),
            radius = rMax,
            center = Offset(cx, cy)
        )

        // Concentric elevation rings: 0° (horizon), 30°, 60°
        val rings = listOf(1f to "0°", 0.667f to "30°", 0.333f to "60°")
        for ((frac, label) in rings) {
            val r = rMax * frac
            drawCircle(
                color = if (frac == 1f) OrbitalCyan.copy(alpha = 0.5f) else SpaceOutline.copy(alpha = 0.8f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = if (frac == 1f) 1.5f * density else 1f * density)
            )
            if (frac < 1f) {
                val measured = textMeasurer.measure(label, ringLabelStyle)
                drawText(
                    measured,
                    topLeft = Offset(cx + 4f * density, cy - r + 2f * density)
                )
            }
        }

        // Crosshairs (N-S, E-W)
        drawLine(
            color = SpaceOutline.copy(alpha = 0.65f),
            start = Offset(cx, cy - rMax),
            end = Offset(cx, cy + rMax),
            strokeWidth = 1f * density
        )
        drawLine(
            color = SpaceOutline.copy(alpha = 0.65f),
            start = Offset(cx - rMax, cy),
            end = Offset(cx + rMax, cy),
            strokeWidth = 1f * density
        )

        // Cardinal labels
        val cardinals = listOf(
            "N" to Offset(cx, cy - rMax - 12f * density),
            "S" to Offset(cx, cy + rMax + 12f * density),
            "E" to Offset(cx + rMax + 12f * density, cy),
            "W" to Offset(cx - rMax - 12f * density, cy)
        )
        for ((letter, pos) in cardinals) {
            val m = textMeasurer.measure(
                letter,
                if (letter == "N") labelStyle.copy(color = HorizonEmerald) else labelStyle
            )
            drawText(
                m,
                topLeft = Offset(pos.x - m.size.width / 2f, pos.y - m.size.height / 2f)
            )
        }

        // Zenith dot
        drawCircle(color = HorizonEmerald.copy(alpha = 0.6f), radius = 2.5f * density, center = Offset(cx, cy))

        // Plot overhead satellites
        val dots = ArrayList<RadarDot>(aboveHorizon.size)
        val cap = aboveHorizon.take(350)
        for (sat in cap) {
            val elev = sat.topocentric.elevationDeg.coerceIn(0.0, 90.0)
            val azRad = sat.topocentric.azimuthDeg * PI / 180.0
            val distFrac = ((90.0 - elev) / 90.0).toFloat()
            val x = cx + (sin(azRad) * distFrac * rMax).toFloat()
            val y = cy - (cos(azRad) * distFrac * rMax).toFloat()
            dots.add(RadarDot(sat.record.noradId, x, y))

            val isSelected = sat.record.noradId == selectedNoradId
            if (isSelected) continue
            drawCircle(
                color = OrbitalCyan.copy(alpha = 0.25f),
                radius = 6f * density,
                center = Offset(x, y)
            )
            drawCircle(
                color = OrbitalCyan,
                radius = 2.8f * density,
                center = Offset(x, y)
            )
        }
        lastDots = dots

        // Draw selected satellite on top with reticle
        val selectedDot = dots.firstOrNull { it.noradId == selectedNoradId }
        if (selectedDot != null) {
            val p = Offset(selectedDot.x, selectedDot.y)
            drawCircle(color = HorizonEmerald.copy(alpha = 0.28f), radius = 13f * density, center = p)
            drawCircle(
                color = StarWhite,
                radius = 9f * density,
                center = p,
                style = Stroke(width = 1.4f * density)
            )
            drawCircle(color = HorizonEmerald, radius = 4.2f * density, center = p)
        }
    }
}
