package com.example.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unit-sphere vertex in right-handed Earth-fixed coordinates:
 * x = cos(lat) * cos(lon), y = sin(lat), z = cos(lat) * sin(lon).
 *
 * Notice we align y with North Pole so screen-space camera rotation maps cleanly:
 * camera facing (lat=0, lon=0) puts +x toward viewer, +y up, +z right (east).
 */
data class SpherePoint(val x: Float, val y: Float, val z: Float)

data class LandPolygon(
    val name: String,
    val points: List<SpherePoint>,
    val center: SpherePoint
)

object WorldGeography {

    private const val DEG = PI / 180.0

    fun latLonToSphere(latDeg: Double, lonDeg: Double): SpherePoint {
        val lat = latDeg * DEG
        val lon = lonDeg * DEG
        val cLat = cos(lat)
        return SpherePoint(
            x = (cLat * cos(lon)).toFloat(),
            y = sin(lat).toFloat(),
            z = (cLat * sin(lon)).toFloat()
        )
    }

    private fun poly(name: String, vararg coords: Double): LandPolygon {
        val pts = ArrayList<SpherePoint>(coords.size / 2)
        var sx = 0f
        var sy = 0f
        var sz = 0f
        var i = 0
        while (i + 1 < coords.size) {
            val p = latLonToSphere(coords[i], coords[i + 1])
            pts.add(p)
            sx += p.x
            sy += p.y
            sz += p.z
            i += 2
        }
        val len = kotlin.math.sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-5f)
        return LandPolygon(name, pts, SpherePoint(sx / len, sy / len, sz / len))
    }

    /** Simplified Natural-Earth-derived continental coastlines (lat, lon pairs). */
    val landPolygons: List<LandPolygon> by lazy {
        listOf(
            // North America
            poly(
                "North America",
                70.0, -162.0, 71.0, -140.0, 69.0, -125.0, 68.0, -110.0, 69.0, -94.0,
                64.0, -90.0, 62.0, -78.0, 58.0, -76.0, 53.0, -78.0, 52.0, -64.0,
                56.0, -60.0, 52.0, -56.0, 47.0, -60.0, 44.0, -66.0, 41.0, -71.0,
                39.0, -74.0, 35.0, -75.0, 30.0, -81.0, 25.0, -80.0, 29.0, -84.0,
                29.0, -90.0, 26.0, -97.0, 21.0, -97.0, 19.0, -91.0, 21.0, -87.0,
                16.0, -84.0, 10.0, -83.0, 8.0, -77.0, 9.0, -81.0, 13.0, -87.0,
                16.0, -95.0, 19.0, -104.0, 23.0, -106.0, 28.0, -111.0, 32.0, -115.0,
                24.0, -110.0, 28.0, -114.0, 33.0, -118.0, 38.0, -123.0, 45.0, -124.0,
                50.0, -127.0, 56.0, -133.0, 60.0, -142.0, 59.0, -152.0, 55.0, -162.0,
                60.0, -166.0, 66.0, -168.0
            ),
            // Cuba / Caribbean
            poly("Cuba", 22.0, -84.5, 23.0, -80.5, 20.5, -74.5, 19.8, -77.5, 21.8, -81.5),
            // Greenland
            poly(
                "Greenland",
                60.0, -44.0, 65.0, -39.0, 70.0, -22.0, 76.0, -19.0, 82.0, -25.0,
                83.0, -45.0, 81.0, -64.0, 76.0, -70.0, 71.0, -56.0, 64.0, -52.0
            ),
            // Iceland
            poly("Iceland", 64.0, -22.0, 66.2, -23.0, 66.3, -15.0, 64.2, -14.5, 63.5, -19.0),
            // South America
            poly(
                "South America",
                12.0, -72.0, 10.0, -62.0, 6.0, -54.0, 1.0, -50.0, -4.0, -38.0,
                -8.0, -35.0, -15.0, -39.0, -23.0, -42.0, -30.0, -50.0, -35.0, -54.0,
                -41.0, -63.0, -48.0, -66.0, -54.0, -67.0, -55.0, -71.0, -48.0, -75.0,
                -38.0, -73.0, -24.0, -70.0, -18.0, -71.0, -12.0, -77.0, -5.0, -81.0,
                2.0, -79.0, 8.0, -77.0
            ),
            // Europe
            poly(
                "Europe",
                36.0, -9.0, 43.0, -9.0, 43.5, -2.0, 48.0, -4.5, 51.0, 2.0,
                53.5, 6.0, 56.0, 8.5, 57.5, 10.5, 54.5, 11.0, 54.5, 19.0,
                59.0, 23.0, 60.0, 29.0, 65.0, 25.0, 61.0, 21.0, 56.0, 16.0,
                56.5, 12.5, 59.0, 10.5, 63.0, 8.0, 69.0, 17.0, 71.0, 26.0,
                69.0, 32.0, 67.0, 42.0, 68.0, 60.0, 60.0, 60.0, 50.0, 45.0,
                46.0, 38.0, 45.0, 30.0, 41.0, 29.0, 40.0, 24.0, 37.0, 22.0,
                39.0, 20.0, 45.0, 14.0, 41.0, 18.0, 38.0, 16.0, 41.0, 13.0,
                44.0, 9.0, 43.0, 5.0, 40.0, 0.0, 36.0, -5.5
            ),
            // Great Britain & Ireland
            poly("UK", 50.2, -5.2, 52.0, -4.5, 55.0, -4.8, 58.6, -4.8, 57.5, -1.8, 54.5, -0.5, 52.5, 1.8, 51.0, 1.3),
            poly("Ireland", 51.8, -10.2, 54.8, -8.5, 55.1, -6.0, 52.2, -6.3),
            // Africa
            poly(
                "Africa",
                35.8, -5.5, 37.0, 10.0, 32.0, 15.0, 31.5, 25.0, 31.0, 33.0,
                22.0, 37.0, 15.0, 40.0, 12.0, 44.0, 11.5, 51.2, 4.0, 47.0,
                -2.0, 41.0, -10.0, 40.5, -18.0, 37.0, -25.0, 35.0, -34.0, 25.0,
                -34.8, 18.5, -26.0, 14.8, -17.0, 11.8, -6.0, 12.2, 4.0, 9.0,
                5.0, 3.0, 5.0, -4.0, 6.5, -11.0, 14.5, -17.2, 21.0, -17.0,
                28.0, -13.0, 32.0, -9.5
            ),
            // Madagascar
            poly("Madagascar", -12.5, 49.2, -16.0, 50.0, -24.5, 47.2, -25.2, 44.2, -19.0, 44.2, -14.0, 47.5),
            // Asia (incl. Middle East, India, SE Asia, Siberia)
            poly(
                "Asia",
                41.0, 29.0, 42.0, 41.0, 46.0, 40.0, 47.0, 48.0, 55.0, 60.0,
                68.0, 60.0, 72.0, 78.0, 76.0, 105.0, 73.0, 128.0, 71.0, 150.0,
                69.0, 178.0, 64.0, 172.0, 59.0, 162.0, 52.0, 157.0, 58.0, 150.0,
                54.0, 140.0, 47.0, 138.0, 42.0, 131.0, 39.0, 128.0, 35.0, 129.0,
                36.0, 126.0, 40.0, 124.0, 38.0, 118.0, 34.0, 120.0, 30.0, 122.0,
                23.0, 117.0, 21.0, 110.0, 16.0, 108.5, 11.0, 109.0, 9.0, 104.5,
                13.0, 100.5, 7.0, 101.0, 1.5, 103.8, 7.0, 98.5, 16.0, 97.5,
                22.0, 91.5, 16.0, 81.5, 8.2, 77.5, 15.0, 73.8, 22.0, 69.0,
                25.0, 62.0, 26.5, 56.0, 29.0, 49.0, 25.0, 51.0, 22.5, 59.5,
                14.5, 49.5, 12.8, 43.5, 22.0, 39.0, 30.0, 35.0, 36.5, 36.0,
                37.0, 27.0
            ),
            // Sri Lanka
            poly("Sri Lanka", 9.6, 80.1, 7.5, 81.8, 6.0, 80.3, 7.9, 79.8),
            // Japan
            poly("Japan", 31.2, 130.5, 34.0, 131.5, 35.5, 136.0, 37.5, 137.5, 40.5, 140.0, 43.5, 145.0, 44.8, 142.0, 41.0, 141.2, 36.0, 140.8, 33.5, 135.5, 32.0, 132.0),
            // Taiwan
            poly("Taiwan", 25.2, 121.6, 23.5, 121.5, 22.0, 120.8, 23.8, 120.2),
            // Philippines
            poly("Philippines", 18.4, 121.5, 14.2, 123.8, 9.5, 126.2, 6.0, 125.0, 8.5, 122.8, 14.5, 120.2),
            // Borneo
            poly("Borneo", 6.5, 117.0, 2.0, 118.8, -3.5, 115.8, -3.0, 110.5, 1.8, 109.5, 5.5, 115.0),
            // Sumatra
            poly("Sumatra", 5.4, 95.5, 1.0, 101.8, -5.5, 105.5, -5.0, 103.5, 0.5, 98.5),
            // Java
            poly("Java", -6.0, 106.0, -7.8, 114.2, -8.5, 114.0, -7.2, 106.0),
            // Sulawesi
            poly("Sulawesi", 1.2, 120.8, -1.5, 123.5, -4.8, 122.0, -5.0, 119.5, -0.5, 119.5),
            // New Guinea
            poly("New Guinea", -1.5, 132.0, -3.5, 142.0, -9.5, 149.0, -10.2, 147.0, -8.0, 138.0, -4.0, 133.5),
            // Australia
            poly(
                "Australia",
                -12.5, 131.0, -12.0, 136.5, -15.5, 136.5, -11.0, 142.5, -18.0, 146.5,
                -25.0, 153.2, -34.0, 151.5, -38.0, 147.5, -35.5, 138.0, -32.0, 132.0,
                -35.0, 117.5, -32.0, 115.5, -24.0, 113.5, -18.0, 122.2, -14.0, 127.0
            ),
            // Tasmania
            poly("Tasmania", -41.0, 145.0, -41.0, 148.2, -43.3, 147.2, -42.8, 145.5),
            // New Zealand
            poly("New Zealand North", -35.0, 173.2, -37.5, 178.0, -41.4, 175.2, -39.2, 173.8),
            poly("New Zealand South", -41.2, 172.8, -43.5, 173.0, -46.5, 168.5, -44.8, 167.2),
            // Antarctica (simplified polar cap segments so it wraps nicely around South Pole)
            poly(
                "Antarctica",
                -70.0, -180.0, -73.0, -140.0, -74.0, -100.0, -68.0, -65.0, -72.0, -40.0,
                -71.0, -10.0, -70.0, 20.0, -68.0, 50.0, -67.0, 80.0, -67.0, 110.0,
                -69.0, 140.0, -72.0, 170.0, -75.0, 180.0, -89.5, 180.0, -89.5, -180.0
            )
        )
    }

    /** Precomputed latitude lines every 30 degrees. */
    val latitudeRings: List<List<SpherePoint>> by lazy {
        listOf(-60.0, -30.0, 0.0, 30.0, 60.0).map { lat ->
            (0..72).map { step -> latLonToSphere(lat, step * 5.0 - 180.0) }
        }
    }

    /** Precomputed longitude meridians every 30 degrees. */
    val longitudeRings: List<List<SpherePoint>> by lazy {
        (0 until 12).map { idx ->
            val lon = idx * 30.0 - 180.0
            (-80..80 step 5).map { lat -> latLonToSphere(lat.toDouble(), lon) }
        }
    }

    /** Computes a small-circle horizon footprint ring on Earth around an observer or nadir point. */
    fun buildSurfaceCircle(
        centerLatDeg: Double,
        centerLonDeg: Double,
        angularRadiusDeg: Double,
        segments: Int = 56
    ): List<SpherePoint> {
        val lat0 = centerLatDeg * DEG
        val lon0 = centerLonDeg * DEG
        val d = angularRadiusDeg * DEG
        val sinLat0 = sin(lat0)
        val cosLat0 = cos(lat0)
        val sinD = sin(d)
        val cosD = cos(d)
        val pts = ArrayList<SpherePoint>(segments + 1)
        for (i in 0..segments) {
            val brng = 2.0 * PI * i / segments
            val lat = kotlin.math.asin((sinLat0 * cosD + cosLat0 * sinD * cos(brng)).coerceIn(-1.0, 1.0))
            val lon = lon0 + kotlin.math.atan2(sin(brng) * sinD * cosLat0, cosD - sinLat0 * sin(lat))
            val cLat = cos(lat)
            pts.add(
                SpherePoint(
                    x = (cLat * cos(lon)).toFloat(),
                    y = sin(lat).toFloat(),
                    z = (cLat * sin(lon)).toFloat()
                )
            )
        }
        return pts
    }
}
