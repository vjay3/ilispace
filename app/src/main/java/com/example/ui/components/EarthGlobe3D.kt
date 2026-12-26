package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orbital.CountryOwnerInfo
import com.example.orbital.ObserverLocation
import com.example.orbital.OrbitalPosition
import com.example.orbital.SubsolarPoint
import com.example.orbital.TrackedSatellite
import kotlin.math.roundToInt
import com.example.ui.theme.BelowHorizonAmber
import com.example.ui.theme.GlobeAtmosphere
import com.example.ui.theme.GlobeCoastDay
import com.example.ui.theme.GlobeCoastNight
import com.example.ui.theme.GlobeGridLine
import com.example.ui.theme.GlobeLandDay
import com.example.ui.theme.GlobeLandNight
import com.example.ui.theme.GlobeOceanDay
import com.example.ui.theme.GlobeOceanNight
import com.example.ui.theme.GlobeTrackCyan
import com.example.ui.theme.HorizonEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val EARTH_RADIUS_KM = 6371.0
private const val DEG_TO_RAD = (PI / 180.0).toFloat()

data class GlobeCameraTarget(
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val zoom: Float = 1.18f,
    val token: Long = 0L
)

private data class Star(val xFrac: Float, val yFrac: Float, val radiusPx: Float, val alpha: Float)

private data class ProjectedSat(
    val sat: TrackedSatellite,
    val screenX: Float,
    val screenY: Float,
    val depth: Float,
    val isVisible: Boolean
)

@Composable
fun EarthGlobe3D(
    satellites: List<TrackedSatellite>,
    selectedSatellite: TrackedSatellite?,
    selectedOwner: CountryOwnerInfo?,
    selectedOrbitTrack: List<OrbitalPosition>,
    observer: ObserverLocation,
    subsolarPoint: SubsolarPoint,
    showTerminator: Boolean,
    showOrbitTrack: Boolean,
    cameraTarget: GlobeCameraTarget?,
    onSatelliteTapped: (Int) -> Unit,
    onCalloutTapped: () -> Unit,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    // Camera orientation: centered latitude & longitude in degrees
    var camLatDeg by remember { mutableFloatStateOf(observer.latitudeDeg.toFloat().coerceIn(-75f, 75f)) }
    var camLonDeg by remember { mutableFloatStateOf(observer.longitudeDeg.toFloat()) }
    var camZoom by remember { mutableFloatStateOf(1.06f) }

    // Trigger smooth animation when an external focus request arrives
    var animatingToTarget by remember { mutableStateOf(false) }
    var animTargetLat by remember { mutableFloatStateOf(camLatDeg) }
    var animTargetLon by remember { mutableFloatStateOf(camLonDeg) }
    var animTargetZoom by remember { mutableFloatStateOf(camZoom) }

    LaunchedEffect(cameraTarget?.token) {
        if (cameraTarget != null) {
            animTargetLat = cameraTarget.latitudeDeg.toFloat().coerceIn(-80f, 80f)
            // Shortest longitude delta around the date line
            var deltaLon = (cameraTarget.longitudeDeg.toFloat() - camLonDeg) % 360f
            if (deltaLon > 180f) deltaLon -= 360f
            if (deltaLon < -180f) deltaLon += 360f
            animTargetLon = camLonDeg + deltaLon
            animTargetZoom = cameraTarget.zoom.coerceIn(0.62f, 2.8f)
            animatingToTarget = true
        }
    }

    val smoothLat by animateFloatAsState(
        targetValue = if (animatingToTarget) animTargetLat else camLatDeg,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "globe_lat",
        finishedListener = {
            if (animatingToTarget) {
                camLatDeg = animTargetLat
                camLonDeg = wrapLon(animTargetLon)
                camZoom = animTargetZoom
                animatingToTarget = false
            }
        }
    )
    val smoothLon by animateFloatAsState(
        targetValue = if (animatingToTarget) animTargetLon else camLonDeg,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "globe_lon"
    )
    val smoothZoom by animateFloatAsState(
        targetValue = if (animatingToTarget) animTargetZoom else camZoom,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "globe_zoom"
    )

    val displayLat = if (animatingToTarget) smoothLat else camLatDeg
    val displayLon = if (animatingToTarget) smoothLon else camLonDeg
    val displayZoom = if (animatingToTarget) smoothZoom else camZoom

    // Deterministic starfield backdrop
    val stars = remember {
        val rng = Random(42)
        List(110) {
            Star(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusPx = rng.nextFloat() * 1.9f + 0.6f,
                alpha = rng.nextFloat() * 0.55f + 0.2f
            )
        }
    }

    // Keep latest projected satellites for accurate tap hit-testing
    var lastProjectedSats by remember { mutableStateOf<List<ProjectedSat>>(emptyList()) }

    val observerRing = remember(observer.latitudeDeg, observer.longitudeDeg) {
        // Approximate LEO (550 km) geometric visibility horizon (~23.3 deg angular radius)
        WorldGeography.buildSurfaceCircle(observer.latitudeDeg, observer.longitudeDeg, 23.0, 56)
    }

    val sunVec = remember(subsolarPoint.latitudeDeg, subsolarPoint.longitudeDeg) {
        WorldGeography.latLonToSphere(subsolarPoint.latitudeDeg, subsolarPoint.longitudeDeg)
    }

    val localDensity = LocalDensity.current
    var canvasSizePx by remember { mutableStateOf(IntSize.Zero) }
    var calloutSizePx by remember { mutableStateOf(IntSize.Zero) }

    // Project selected satellite screen position synchronously for jitter-free callout tracking
    val selectedCalloutOffset: Offset? = remember(
        selectedSatellite,
        displayLat,
        displayLon,
        displayZoom,
        canvasSizePx
    ) {
        if (selectedSatellite == null || canvasSizePx.width <= 0 || canvasSizePx.height <= 0) return@remember null
        val cx = canvasSizePx.width * 0.5f
        val cy = canvasSizePx.height * 0.47f
        val baseRadius = min(canvasSizePx.width.toFloat(), canvasSizePx.height.toFloat()) * 0.36f
        val radius = baseRadius * displayZoom
        val latR = displayLat * DEG_TO_RAD
        val lonR = displayLon * DEG_TO_RAD
        val cosLat = cos(latR)
        val sinLat = sin(latR)
        val cosLon = cos(lonR)
        val sinLon = sin(lonR)
        val unit = WorldGeography.latLonToSphere(
            selectedSatellite.position.latitudeDeg,
            selectedSatellite.position.longitudeDeg
        )
        val x1 = unit.x * cosLon + unit.z * sinLon
        val z1 = -unit.x * sinLon + unit.z * cosLon
        val sz = x1 * cosLat + unit.y * sinLat
        val sy = -x1 * sinLat + unit.y * cosLat
        val sx = z1
        val altScale = visualAltitudeScale(selectedSatellite.position.altitudeKm)
        val distSq = (sx * altScale) * (sx * altScale) + (sy * altScale) * (sy * altScale)
        if (sz < 0f && distSq < 0.99f) return@remember null
        Offset(cx + sx * radius * altScale, cy - sy * radius * altScale)
    }

    Box(modifier = modifier.fillMaxSize()) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSizePx = it }
            .semantics { contentDescription = contentDescriptionText }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (animatingToTarget) {
                        camLatDeg = smoothLat
                        camLonDeg = wrapLon(smoothLon)
                        camZoom = smoothZoom
                        animatingToTarget = false
                    }
                    val sensitivity = 0.24f / camZoom.coerceAtLeast(0.6f)
                    camLonDeg = wrapLon(camLonDeg - pan.x * sensitivity)
                    camLatDeg = (camLatDeg + pan.y * sensitivity).coerceIn(-82f, 82f)
                    camZoom = (camZoom * zoom).coerceIn(0.62f, 3.0f)
                }
            }
            .pointerInput(satellites, selectedSatellite) {
                detectTapGestures { tapOffset ->
                    val hitRadiusPx = 38f * density
                    var bestSat: ProjectedSat? = null
                    var bestDistSq = hitRadiusPx * hitRadiusPx
                    for (item in lastProjectedSats) {
                        if (!item.isVisible) continue
                        val dx = item.screenX - tapOffset.x
                        val dy = item.screenY - tapOffset.y
                        val dSq = dx * dx + dy * dy
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq
                            bestSat = item
                        }
                    }
                    bestSat?.let { onSatelliteTapped(it.sat.record.noradId) }
                }
            }
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.47f
        val baseRadius = min(size.width, size.height) * 0.36f
        val radius = baseRadius * displayZoom

        // Camera rotation trigonometry
        val latR = displayLat * DEG_TO_RAD
        val lonR = displayLon * DEG_TO_RAD
        val cosLat = cos(latR)
        val sinLat = sin(latR)
        val cosLon = cos(lonR)
        val sinLon = sin(lonR)

        // Rotates unit-sphere point (x,y,z) into view space: (sx right, sy up, sz toward camera)
        fun projectUnit(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
            // Yaw around Y by -lon so target lon faces +X
            val x1 = x * cosLon + z * sinLon
            val z1 = -x * sinLon + z * cosLon
            // Pitch around Z by -lat so target lat faces +X
            val sz = x1 * cosLat + y * sinLat // toward viewer
            val sy = -x1 * sinLat + y * cosLat // screen up
            val sx = z1 // screen right
            return Triple(sx, sy, sz)
        }

        // 1. Deep space backdrop + stars
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0A1E38), SpaceVoid),
                center = Offset(cx, cy),
                radius = maxOf(size.width, size.height) * 0.85f
            )
        )
        for (star in stars) {
            drawCircle(
                color = StarWhite.copy(alpha = star.alpha),
                radius = star.radiusPx,
                center = Offset(star.xFrac * size.width, star.yFrac * size.height)
            )
        }

        // 2. Outer atmospheric Fresnel glow halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlobeAtmosphere.copy(alpha = 0.28f),
                    GlobeAtmosphere.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius * 1.24f
            ),
            radius = radius * 1.24f,
            center = Offset(cx, cy)
        )

        // 3. Base ocean sphere
        val (sunSx, sunSy, sunSz) = projectUnit(sunVec.x, sunVec.y, sunVec.z)
        val sunLightCenter = Offset(cx + sunSx * radius * 0.55f, cy - sunSy * radius * 0.55f)
        drawCircle(
            brush = if (showTerminator) {
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF15497A),
                        GlobeOceanDay,
                        GlobeOceanNight
                    ),
                    center = sunLightCenter,
                    radius = radius * 1.55f
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF14426D), GlobeOceanDay, Color(0xFF061529)),
                    center = Offset(cx - radius * 0.3f, cy - radius * 0.3f),
                    radius = radius * 1.5f
                )
            },
            radius = radius,
            center = Offset(cx, cy)
        )

        // 4. Lat/Lon graticule lines (front hemisphere)
        drawGraticule(
            cx = cx, cy = cy, radius = radius,
            projectUnit = ::projectUnit
        )

        // 5. Continents (front hemisphere with live day/night shading)
        drawContinents(
            cx = cx, cy = cy, radius = radius,
            sunVec = sunVec,
            showTerminator = showTerminator,
            projectUnit = ::projectUnit
        )

        // 6. Soft terminator shadow overlay along sphere edge for crisp 3D depth
        if (showTerminator && sunSz < 0.85f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)),
                    center = sunLightCenter,
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
        }

        // Crisp atmospheric rim
        drawCircle(
            color = GlobeAtmosphere.copy(alpha = 0.52f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f * density)
        )

        // 7. Observer horizon footprint ring (dashed emerald)
        drawSpherePolyline(
            points = observerRing,
            cx = cx, cy = cy, radius = radius,
            color = HorizonEmerald.copy(alpha = 0.55f),
            strokeWidth = 1.3f * density,
            dashed = true,
            projectUnit = ::projectUnit
        )

        // 8. Selected satellite orbital track + nadir link
        if (showOrbitTrack && selectedOrbitTrack.size > 2) {
            drawOrbitTrackPath(
                track = selectedOrbitTrack,
                cx = cx, cy = cy, radius = radius,
                density = density,
                projectUnit = ::projectUnit
            )
        }

        // 9. Project all satellites into 3D space (behind-Earth satellites occluded by sphere)
        val projectedList = ArrayList<ProjectedSat>(satellites.size)
        for (sat in satellites) {
            val altScale = visualAltitudeScale(sat.position.altitudeKm)
            val unit = WorldGeography.latLonToSphere(sat.position.latitudeDeg, sat.position.longitudeDeg)
            val (sx, sy, sz) = projectUnit(unit.x, unit.y, unit.z)
            val screenX = cx + sx * radius * altScale
            val screenY = cy - sy * radius * altScale
            val distFromCenterSq = (sx * altScale) * (sx * altScale) + (sy * altScale) * (sy * altScale)
            val isOccluded = sz < 0f && distFromCenterSq < 0.99f
            if (!isOccluded) {
                projectedList.add(
                    ProjectedSat(
                        sat = sat,
                        screenX = screenX,
                        screenY = screenY,
                        depth = sz,
                        isVisible = true
                    )
                )
            }
        }
        // Sort back-to-front so closer satellites & selected satellite draw cleanly on top
        projectedList.sortBy { it.depth }
        lastProjectedSats = projectedList

        val selectedNorad = selectedSatellite?.record?.noradId

        // 10. Observer pin (on Earth surface if front hemisphere)
        val obsUnit = WorldGeography.latLonToSphere(observer.latitudeDeg, observer.longitudeDeg)
        val (ox, oy, oz) = projectUnit(obsUnit.x, obsUnit.y, obsUnit.z)
        if (oz > -0.02f) {
            val obsPos = Offset(cx + ox * radius, cy - oy * radius)
            drawCircle(
                color = HorizonEmerald.copy(alpha = 0.28f),
                radius = 10f * density,
                center = obsPos
            )
            drawCircle(
                color = HorizonEmerald,
                radius = 4.2f * density,
                center = obsPos
            )
            drawCircle(
                color = SpaceVoid,
                radius = 1.8f * density,
                center = obsPos
            )
        }

        // 11. Draw satellites
        for (item in projectedList) {
            val isSelected = item.sat.record.noradId == selectedNorad
            if (isSelected) continue // draw last with nadir line & reticle
            val above = item.sat.topocentric.isAboveHorizon
            val dotColor = if (above) OrbitalCyan else BelowHorizonAmber
            val dotRadius = if (above) 2.7f * density else 2.0f * density
            drawCircle(
                color = dotColor.copy(alpha = if (above) 0.28f else 0.16f),
                radius = dotRadius * 2.1f,
                center = Offset(item.screenX, item.screenY)
            )
            drawCircle(
                color = dotColor.copy(alpha = if (above) 0.96f else 0.82f),
                radius = dotRadius,
                center = Offset(item.screenX, item.screenY)
            )
        }

        // 12. Draw selected satellite on top with nadir drop line + glowing reticle
        if (selectedSatellite != null) {
            val selUnit = WorldGeography.latLonToSphere(
                selectedSatellite.position.latitudeDeg,
                selectedSatellite.position.longitudeDeg
            )
            val (sx, sy, sz) = projectUnit(selUnit.x, selUnit.y, selUnit.z)
            val altScale = visualAltitudeScale(selectedSatellite.position.altitudeKm)
            val satScreen = Offset(cx + sx * radius * altScale, cy - sy * radius * altScale)
            val groundScreen = Offset(cx + sx * radius, cy - sy * radius)
            val distSq = (sx * altScale) * (sx * altScale) + (sy * altScale) * (sy * altScale)
            if (!(sz < 0f && distSq < 0.99f)) {
                if (sz > 0f) {
                    // Nadir link to sub-satellite point on Earth
                    drawLine(
                        color = StarWhite.copy(alpha = 0.5f),
                        start = groundScreen,
                        end = satScreen,
                        strokeWidth = 1.1f * density,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                    )
                    drawCircle(
                        color = GlobeTrackCyan.copy(alpha = 0.7f),
                        radius = 3.2f * density,
                        center = groundScreen
                    )
                }
                val accent = if (selectedSatellite.topocentric.isAboveHorizon) OrbitalCyan else BelowHorizonAmber
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = 15f * density,
                    center = satScreen
                )
                drawCircle(
                    color = StarWhite,
                    radius = 10.5f * density,
                    center = satScreen,
                    style = Stroke(width = 1.4f * density)
                )
                drawCircle(
                    color = accent,
                    radius = 5.2f * density,
                    center = satScreen
                )
                drawCircle(
                    color = SpaceVoid,
                    radius = 1.9f * density,
                    center = satScreen
                )
            }
        }
    }

    // Crisp floating satellite name + country flag callout anchored above the selected marker
    if (selectedSatellite != null && selectedCalloutOffset != null) {
        val marginPx = with(localDensity) { 12.dp.roundToPx() }
        val topSafePx = with(localDensity) { 132.dp.roundToPx() }
        val liftPx = with(localDensity) { 18.dp.roundToPx() }
        val maxW = (canvasSizePx.width - calloutSizePx.width - marginPx).coerceAtLeast(marginPx)
        val rawX = (selectedCalloutOffset.x - calloutSizePx.width / 2f).roundToInt()
        val rawY = (selectedCalloutOffset.y - calloutSizePx.height - liftPx).roundToInt()
        val clampedX = rawX.coerceIn(marginPx, maxW)
        val clampedY = if (rawY < topSafePx) {
            (selectedCalloutOffset.y + liftPx).roundToInt()
                .coerceAtMost((canvasSizePx.height - calloutSizePx.height - marginPx).coerceAtLeast(topSafePx))
        } else {
            rawY
        }
        val accent = if (selectedSatellite.topocentric.isAboveHorizon) HorizonEmerald else BelowHorizonAmber
        val flag = selectedOwner?.flagEmoji ?: "🛰️"

        Surface(
            color = Color(0xEC08182C),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset(clampedX, clampedY) }
                .onSizeChanged { calloutSizePx = it }
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                .clickable(onClick = onCalloutTapped)
                .testTag("globe_satellite_callout")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = flag,
                    fontSize = 18.sp
                )
                Spacer(Modifier.width(7.dp))
                Column {
                    Text(
                        text = selectedSatellite.record.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = StarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedOwner != null && selectedOwner.ownerCode != "UNK") {
                        Text(
                            text = selectedOwner.countryName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    }
}

/** Smoothly exaggerates orbital altitude visually so LEO, MEO, and GEO layers separate clearly on mobile. */
private fun visualAltitudeScale(altitudeKm: Double): Float {
    val clamped = altitudeKm.coerceAtLeast(0.0)
    // True scale is alt/6371; add a gentle boost for LEO so markers float cleanly above the limb
    val raw = clamped / EARTH_RADIUS_KM
    val boosted = if (raw < 0.25) {
        0.045 + raw * 0.45
    } else {
        (0.1575 + (raw - 0.25) * 0.22).coerceAtMost(0.58)
    }
    return (1.0 + boosted).toFloat()
}

private fun DrawScope.drawGraticule(
    cx: Float,
    cy: Float,
    radius: Float,
    projectUnit: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val strokeW = 0.7f * density
    for (ring in WorldGeography.latitudeRings) {
        drawSpherePolyline(ring, cx, cy, radius, GlobeGridLine.copy(alpha = 0.34f), strokeW, false, projectUnit)
    }
    for (ring in WorldGeography.longitudeRings) {
        drawSpherePolyline(ring, cx, cy, radius, GlobeGridLine.copy(alpha = 0.30f), strokeW, false, projectUnit)
    }
}

private fun DrawScope.drawSpherePolyline(
    points: List<SpherePoint>,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    strokeWidth: Float,
    dashed: Boolean,
    projectUnit: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val path = Path()
    var drawing = false
    for (pt in points) {
        val (sx, sy, sz) = projectUnit(pt.x, pt.y, pt.z)
        if (sz >= 0f) {
            val px = cx + sx * radius
            val py = cy - sy * radius
            if (!drawing) {
                path.moveTo(px, py)
                drawing = true
            } else {
                path.lineTo(px, py)
            }
        } else {
            drawing = false
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
        )
    )
}

private fun DrawScope.drawContinents(
    cx: Float,
    cy: Float,
    radius: Float,
    sunVec: SpherePoint,
    showTerminator: Boolean,
    projectUnit: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val outlineStroke = 0.9f * density
    for (poly in WorldGeography.landPolygons) {
        // Compute quick sunlit factor at polygon centroid
        val dotSun = poly.center.x * sunVec.x + poly.center.y * sunVec.y + poly.center.z * sunVec.z
        val litFactor = if (showTerminator) ((dotSun + 0.15f) / 0.85f).coerceIn(0f, 1f) else 0.85f
        val fillColor = lerpColor(GlobeLandNight, GlobeLandDay, litFactor)
        val coastColor = lerpColor(GlobeCoastNight, GlobeCoastDay, litFactor).copy(alpha = 0.72f)

        val path = Path()
        var started = false
        var frontCount = 0
        for (pt in poly.points) {
            val (sx, sy, sz) = projectUnit(pt.x, pt.y, pt.z)
            // Clamp back-hemisphere vertices cleanly to the sphere limb for smooth silhouette polygons
            val (px, py) = if (sz >= 0f) {
                frontCount++
                cx + sx * radius to cy - sy * radius
            } else {
                val len = sqrt(sx * sx + sy * sy).coerceAtLeast(1e-5f)
                cx + (sx / len) * radius to cy - (sy / len) * radius
            }
            if (!started) {
                path.moveTo(px, py)
                started = true
            } else {
                path.lineTo(px, py)
            }
        }
        if (frontCount == 0) continue
        path.close()
        drawPath(path = path, color = fillColor)
        drawPath(path = path, color = coastColor, style = Stroke(width = outlineStroke))
    }
}

private fun DrawScope.drawOrbitTrackPath(
    track: List<OrbitalPosition>,
    cx: Float,
    cy: Float,
    radius: Float,
    density: Float,
    projectUnit: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val orbitPath = Path()
    val groundPath = Path()
    var prevVisibleOrbit = false
    var prevVisibleGround = false

    for (pos in track) {
        val unit = WorldGeography.latLonToSphere(pos.latitudeDeg, pos.longitudeDeg)
        val (sx, sy, sz) = projectUnit(unit.x, unit.y, unit.z)
        val altScale = visualAltitudeScale(pos.altitudeKm)
        val ox = cx + sx * radius * altScale
        val oy = cy - sy * radius * altScale
        val distSq = (sx * altScale) * (sx * altScale) + (sy * altScale) * (sy * altScale)
        val orbitVisible = !(sz < 0f && distSq < 0.99f)

        if (orbitVisible) {
            if (!prevVisibleOrbit) orbitPath.moveTo(ox, oy) else orbitPath.lineTo(ox, oy)
            prevVisibleOrbit = true
        } else {
            prevVisibleOrbit = false
        }

        if (sz >= 0f) {
            val gx = cx + sx * radius
            val gy = cy - sy * radius
            if (!prevVisibleGround) groundPath.moveTo(gx, gy) else groundPath.lineTo(gx, gy)
            prevVisibleGround = true
        } else {
            prevVisibleGround = false
        }
    }

    drawPath(
        path = groundPath,
        color = GlobeTrackCyan.copy(alpha = 0.25f),
        style = Stroke(
            width = 1.0f * density,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
    )
    drawPath(
        path = orbitPath,
        color = GlobeTrackCyan.copy(alpha = 0.85f),
        style = Stroke(width = 2.0f * density, cap = StrokeCap.Round)
    )
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}

private fun wrapLon(deg: Float): Float {
    var r = (deg + 180f) % 360f
    if (r < 0f) r += 360f
    return r - 180f
}
