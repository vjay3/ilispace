package com.example.orbital

enum class SatelliteGroup(
    val apiKey: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    ACTIVE("active", "Active satellites", "Active", "All operational Earth-orbiting spacecraft"),
    STATIONS("stations", "Space stations", "Stations", "ISS, Tiangong & crewed orbital outposts"),
    STARLINK("starlink", "Starlink", "Starlink", "Low-Earth orbit broadband constellation"),
    WEATHER("weather", "Weather satellites", "Weather", "Meteorological & Earth-observation fleets"),
    GPS("gps-ops", "GPS", "GPS", "Global Positioning System navigation craft"),
    VISUAL("visual", "Bright / visible", "Bright", "Brightest satellites observable by eye")
}

enum class DisplayLimit(val count: Int?, val label: String) {
    L500(500, "500"),
    L1500(1500, "1,500"),
    L3000(3000, "3,000"),
    ALL(null, "All")
}

enum class SimSpeed(val factor: Int, val label: String) {
    X1(1, "1×"),
    X10(10, "10×"),
    X60(60, "60×"),
    X600(600, "600×")
}

data class Vec3(val x: Double, val y: Double, val z: Double)

data class TleElements(
    val epochYear: Int,
    val epochDay: Double,
    val jdsatepoch: Double,
    val bstar: Double,
    val inclinationRad: Double,
    val raanRad: Double,
    val eccentricity: Double,
    val argPerigeeRad: Double,
    val meanAnomalyRad: Double,
    val meanMotionRadPerMin: Double,
    val semiMajorAxisKm: Double,
    val periodMinutes: Double,
    val isDeepSpace: Boolean
)

data class SatelliteRecord(
    val name: String,
    val noradId: Int,
    val line1: String,
    val line2: String,
    val elements: TleElements
)

data class OrbitalPosition(
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val altitudeKm: Double,
    val velocityKmPerSec: Double,
    val eciKm: Vec3,
    val ecefKm: Vec3
)

data class TopocentricCoords(
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val slantRangeKm: Double
) {
    val isAboveHorizon: Boolean get() = elevationDeg > 0.0
}

data class TrackedSatellite(
    val record: SatelliteRecord,
    val position: OrbitalPosition,
    val topocentric: TopocentricCoords
)

data class ObserverLocation(
    val name: String = "Nashik, India",
    val latitudeDeg: Double = 19.9975,
    val longitudeDeg: Double = 73.7898,
    val altitudeKm: Double = 0.0
)

data class GeocodedPlace(
    val displayName: String,
    val shortName: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double
)

data class SubsolarPoint(
    val latitudeDeg: Double,
    val longitudeDeg: Double
)
