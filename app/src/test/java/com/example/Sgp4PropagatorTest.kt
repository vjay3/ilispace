package com.example

import com.example.orbital.ObserverLocation
import com.example.orbital.Sgp4Propagator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class Sgp4PropagatorTest {

    private val sampleCatalog = """
        ISS (ZARYA)
        1 25544U 98067A   25001.50000000  .00016717  00000-0  30000-3 0  9995
        2 25544  51.6416 247.4627 0006703 130.5360 325.0288 15.49815350489001
        0 GPS BIIR-2  (PRN 13)
        1 24876U 97035A   25001.50000000 -.00000042  00000-0  00000+0 0  9990
        2 24876  55.4321 120.0000 0045000  45.0000 315.0000  2.00563500201001
    """.trimIndent()

    @Test
    fun parseAndPropagateIssMatchesLeoPhysics() {
        val records = Sgp4Propagator.parseTleCatalog(sampleCatalog)
        assertEquals(2, records.size)

        val iss = records[0]
        assertEquals("ISS (ZARYA)", iss.name)
        assertEquals(25544, iss.noradId)
        assertTrue(iss.elements.periodMinutes in 90.0..95.0)

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2025, Calendar.JANUARY, 1, 12, 0, 0)
        }
        val pos = Sgp4Propagator.propagate(iss, cal.timeInMillis)
        assertNotNull(pos)
        pos!!
        assertTrue("ISS lat in [-55, 55], got ${pos.latitudeDeg}", pos.latitudeDeg in -55.0..55.0)
        assertTrue("ISS lon in [-180, 180], got ${pos.longitudeDeg}", pos.longitudeDeg in -180.0..180.0)
        assertTrue("ISS alt in [380, 460], got ${pos.altitudeKm}", pos.altitudeKm in 380.0..460.0)
        assertTrue("ISS vel in [7.4, 7.9], got ${pos.velocityKmPerSec}", pos.velocityKmPerSec in 7.4..7.9)
    }

    @Test
    fun parseAndPropagateGpsMatchesMeoPhysics() {
        val records = Sgp4Propagator.parseTleCatalog(sampleCatalog)
        val gps = records[1]
        assertEquals("GPS BIIR-2  (PRN 13)", gps.name)
        assertTrue(gps.elements.isDeepSpace)

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2025, Calendar.JANUARY, 1, 12, 0, 0)
        }
        val pos = Sgp4Propagator.propagate(gps, cal.timeInMillis)
        assertNotNull(pos)
        pos!!
        assertTrue("GPS alt in [19500, 21000], got ${pos.altitudeKm}", pos.altitudeKm in 19500.0..21000.0)
        assertTrue("GPS vel in [3.6, 4.1], got ${pos.velocityKmPerSec}", pos.velocityKmPerSec in 3.6..4.1)
    }

    @Test
    fun topocentricOverheadZenithAngleIsNear90Degrees() {
        val records = Sgp4Propagator.parseTleCatalog(sampleCatalog)
        val iss = records[0]
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2025, Calendar.JANUARY, 1, 12, 0, 0)
        }
        val pos = Sgp4Propagator.propagate(iss, cal.timeInMillis)!!
        val observerDirectlyBelow = ObserverLocation(
            name = "Subpoint",
            latitudeDeg = pos.latitudeDeg,
            longitudeDeg = pos.longitudeDeg
        )
        val topo = Sgp4Propagator.topocentric(pos, observerDirectlyBelow)
        assertTrue("Elevation should be > 88°, got ${topo.elevationDeg}", topo.elevationDeg > 88.0)
        assertEquals(pos.altitudeKm, topo.slantRangeKm, 1.5)
    }

    @Test
    fun orbitTrackProducesContinuousSamples() {
        val records = Sgp4Propagator.parseTleCatalog(sampleCatalog)
        val iss = records[0]
        val track = Sgp4Propagator.computeOrbitTrack(iss, System.currentTimeMillis(), 20, 20)
        assertEquals(41, track.size)
    }

    @Test
    fun subsolarPointRemainsInSolarBounds() {
        val sun = Sgp4Propagator.computeSubsolarPoint(System.currentTimeMillis())
        assertTrue(sun.latitudeDeg in -24.0..24.0)
        assertTrue(sun.longitudeDeg in -180.0..180.0)
    }
}
