package com.example.orbital

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin TLE parser, SGP4 near-Earth propagator (with J2 secular Keplerian deep-space
 * fallback for MEO/GEO/HEO objects such as GPS), WGS-84 geodetic conversion, topocentric
 * look angles, and subsolar lighting calculator.
 */
object Sgp4Propagator {

    private const val TWO_PI = 2.0 * PI
    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI
    private const val MIN_PER_DAY = 1440.0
    private const val XPDOTP = 1440.0 / TWO_PI

    // WGS-84 / EGM constants (consistent with SGP4 Vallado 2006)
    private const val MU_KM3_S2 = 398600.5
    private const val RADIUS_EARTH_KM = 6378.137
    private const val FLATTENING = 1.0 / 298.257223563
    private const val E2 = 2.0 * FLATTENING - FLATTENING * FLATTENING
    private const val J2 = 1.08262998905e-3
    private const val J3 = -2.53215306e-6
    private const val J4 = -1.61098761e-6
    private const val KE = 0.07436691613317341 // sqrt(mu) in Earth-radii^(3/2)/min
    private const val XKE = 0.07436691613317341
    private const val J3OJ2 = J3 / J2

    /** Parses a CelesTrak 3-line or 2-line TLE text payload into [SatelliteRecord] items. */
    fun parseTleCatalog(text: String): List<SatelliteRecord> {
        val rawLines = text.lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .toList()

        val result = ArrayList<SatelliteRecord>(rawLines.size / 3 + 16)
        var i = 0
        while (i < rawLines.size) {
            val current = rawLines[i]
            val next = rawLines.getOrNull(i + 1)
            val next2 = rawLines.getOrNull(i + 2)

            if (next != null && next2 != null && next.startsWith("1 ") && next2.startsWith("2 ")) {
                val cleanedName = current.trim().let { if (it.startsWith("0 ")) it.substring(2).trim() else it }
                parseSingleTle(cleanedName, next, next2)?.let { result.add(it) }
                i += 3
            } else if (next != null && current.startsWith("1 ") && next.startsWith("2 ")) {
                val norad = current.substring(2, 7).trim()
                parseSingleTle("SAT $norad", current, next)?.let { result.add(it) }
                i += 2
            } else {
                i += 1
            }
        }
        return result
    }

    fun parseSingleTle(name: String, line1: String, line2: String): SatelliteRecord? {
        if (line1.length < 68 || line2.length < 68) return null
        return try {
            val noradId = line1.substring(2, 7).trim().toInt()
            val epochYearTwoDigit = line1.substring(18, 20).trim().toInt()
            val epochYear = if (epochYearTwoDigit < 57) 2000 + epochYearTwoDigit else 1900 + epochYearTwoDigit
            val epochDay = line1.substring(20, 32).trim().toDouble()
            val bstar = parseTleExponential(line1.substring(53, 61))

            val incDeg = line2.substring(8, 16).trim().toDouble()
            val raanDeg = line2.substring(17, 25).trim().toDouble()
            val eccStr = "0." + line2.substring(26, 33).trim()
            val ecc = eccStr.toDouble()
            val argpDeg = line2.substring(34, 42).trim().toDouble()
            val moDeg = line2.substring(43, 51).trim().toDouble()
            val meanMotionRevPerDay = line2.substring(52, 63).trim().toDouble()

            if (!meanMotionRevPerDay.isFinite() || meanMotionRevPerDay <= 0.0) return null
            if (!ecc.isFinite() || ecc < 0.0 || ecc >= 0.9999) return null

            val no = meanMotionRevPerDay / XPDOTP // rad/min
            val aEarthRadii = (XKE / no).pow(2.0 / 3.0)
            val aKm = aEarthRadii * RADIUS_EARTH_KM
            val periodMin = MIN_PER_DAY / meanMotionRevPerDay
            val jdsatepoch = julianDateFromYearDay(epochYear, epochDay)

            val elements = TleElements(
                epochYear = epochYear,
                epochDay = epochDay,
                jdsatepoch = jdsatepoch,
                bstar = bstar,
                inclinationRad = incDeg * DEG_TO_RAD,
                raanRad = raanDeg * DEG_TO_RAD,
                eccentricity = ecc,
                argPerigeeRad = argpDeg * DEG_TO_RAD,
                meanAnomalyRad = moDeg * DEG_TO_RAD,
                meanMotionRadPerMin = no,
                semiMajorAxisKm = aKm,
                periodMinutes = periodMin,
                isDeepSpace = periodMin >= 225.0
            )
            SatelliteRecord(
                name = name.ifBlank { "NORAD $noradId" },
                noradId = noradId,
                line1 = line1,
                line2 = line2,
                elements = elements
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseTleExponential(raw: String): Double {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0.0
        val sign = if (trimmed.startsWith("-")) -1.0 else 1.0
        val body = if (trimmed.startsWith("-") || trimmed.startsWith("+")) trimmed.substring(1) else trimmed
        val expIdx = maxOf(body.lastIndexOf('-'), body.lastIndexOf('+'))
        if (expIdx <= 0) {
            return trimmed.toDoubleOrNull() ?: 0.0
        }
        val mantissa = ("0." + body.substring(0, expIdx).trim()).toDoubleOrNull() ?: return 0.0
        val exp = body.substring(expIdx).trim().toIntOrNull() ?: return 0.0
        return sign * mantissa * 10.0.pow(exp)
    }

    fun julianDateFromEpochMillis(epochMillis: Long): Double {
        return epochMillis / 86_400_000.0 + 2440587.5
    }

    fun julianDateFromYearDay(year: Int, dayOfYear: Double): Double {
        val y = year - 1
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        val jan0 = floor(365.25 * (y + 4716.0)) + floor(30.6001 * 14.0) + b - 1524.5
        return jan0 + dayOfYear
    }

    /** Greenwich Mean Sidereal Time (radians) from Julian Date (IAU 1982). */
    fun gstime(jd: Double): Double {
        val tut1 = (jd - 2451545.0) / 36525.0
        var temp = -6.2e-6 * tut1 * tut1 * tut1 +
            0.093104 * tut1 * tut1 +
            (876600.0 * 3600.0 + 8640184.812866) * tut1 +
            67310.54841
        temp = (temp * DEG_TO_RAD / 240.0) % TWO_PI
        if (temp < 0.0) temp += TWO_PI
        return temp
    }

    /** Computes approximate subsolar latitude & longitude (degrees) for real-time terminator shading. */
    fun computeSubsolarPoint(epochMillis: Long): SubsolarPoint {
        val jd = julianDateFromEpochMillis(epochMillis)
        val n = jd - 2451545.0
        val meanLonDeg = normalizeDeg(280.460 + 0.9856474 * n)
        val meanAnomRad = normalizeDeg(357.528 + 0.9856003 * n) * DEG_TO_RAD
        val eclipticLonRad = (meanLonDeg + 1.915 * sin(meanAnomRad) + 0.020 * sin(2.0 * meanAnomRad)) * DEG_TO_RAD
        val obliquityRad = (23.439 - 0.0000004 * n) * DEG_TO_RAD

        val sinDec = sin(obliquityRad) * sin(eclipticLonRad)
        val decRad = asin(sinDec.coerceIn(-1.0, 1.0))
        val raRad = atan2(cos(obliquityRad) * sin(eclipticLonRad), cos(eclipticLonRad))
        val gmstRad = gstime(jd)
        var lonDeg = (raRad - gmstRad) * RAD_TO_DEG
        lonDeg = wrapLonDeg(lonDeg)
        return SubsolarPoint(decRad * RAD_TO_DEG, lonDeg)
    }

    /** Propagates a satellite to the specified UTC epoch milliseconds. */
    fun propagate(record: SatelliteRecord, epochMillis: Long): OrbitalPosition? {
        val jd = julianDateFromEpochMillis(epochMillis)
        val tsinceMin = (jd - record.elements.jdsatepoch) * MIN_PER_DAY
        val eci = if (record.elements.isDeepSpace) {
            propagateKeplerJ2(record.elements, tsinceMin)
        } else {
            propagateSgp4NearEarth(record.elements, tsinceMin)
                ?: propagateKeplerJ2(record.elements, tsinceMin)
        } ?: return null

        val (rEci, vEci) = eci
        if (!rEci.x.isFinite() || !rEci.y.isFinite() || !rEci.z.isFinite()) return null

        val gmst = gstime(jd)
        val cosG = cos(gmst)
        val sinG = sin(gmst)
        val ecefX = cosG * rEci.x + sinG * rEci.y
        val ecefY = -sinG * rEci.x + cosG * rEci.y
        val ecefZ = rEci.z

        val lonDeg = wrapLonDeg(atan2(ecefY, ecefX) * RAD_TO_DEG)
        val p = sqrt(ecefX * ecefX + ecefY * ecefY)
        var latRad = atan2(ecefZ, p * (1.0 - E2))
        var altKm = 0.0
        for (iter in 0 until 5) {
            val sinLat = sin(latRad)
            val nCurv = RADIUS_EARTH_KM / sqrt(1.0 - E2 * sinLat * sinLat)
            altKm = p / cos(latRad).coerceAtLeast(1e-12) - nCurv
            val nextLat = atan2(ecefZ + E2 * nCurv * sinLat, p)
            if (abs(nextLat - latRad) < 1e-10) {
                latRad = nextLat
                break
            }
            latRad = nextLat
        }
        val sinLatFinal = sin(latRad)
        val nFinal = RADIUS_EARTH_KM / sqrt(1.0 - E2 * sinLatFinal * sinLatFinal)
        altKm = if (abs(latRad) > 1.4) {
            abs(ecefZ) / abs(sinLatFinal).coerceAtLeast(1e-12) - nFinal * (1.0 - E2)
        } else {
            p / cos(latRad).coerceAtLeast(1e-12) - nFinal
        }

        val speedKmS = sqrt(vEci.x * vEci.x + vEci.y * vEci.y + vEci.z * vEci.z)
        return OrbitalPosition(
            latitudeDeg = latRad * RAD_TO_DEG,
            longitudeDeg = lonDeg,
            altitudeKm = altKm,
            velocityKmPerSec = speedKmS,
            eciKm = rEci,
            ecefKm = Vec3(ecefX, ecefY, ecefZ)
        )
    }

    /** Computes Azimuth (0=N, 90=E), Elevation (deg), and Slant Range (km) from WGS-84 observer. */
    fun topocentric(position: OrbitalPosition, observer: ObserverLocation): TopocentricCoords {
        val latRad = observer.latitudeDeg * DEG_TO_RAD
        val lonRad = observer.longitudeDeg * DEG_TO_RAD
        val sinLat = sin(latRad)
        val cosLat = cos(latRad)
        val sinLon = sin(lonRad)
        val cosLon = cos(lonRad)

        val nCurv = RADIUS_EARTH_KM / sqrt(1.0 - E2 * sinLat * sinLat)
        val obsX = (nCurv + observer.altitudeKm) * cosLat * cosLon
        val obsY = (nCurv + observer.altitudeKm) * cosLat * sinLon
        val obsZ = (nCurv * (1.0 - E2) + observer.altitudeKm) * sinLat

        val dx = position.ecefKm.x - obsX
        val dy = position.ecefKm.y - obsY
        val dz = position.ecefKm.z - obsZ

        val east = -sinLon * dx + cosLon * dy
        val north = -sinLat * cosLon * dx - sinLat * sinLon * dy + cosLat * dz
        val up = cosLat * cosLon * dx + cosLat * sinLon * dy + sinLat * dz

        val range = sqrt(east * east + north * north + up * up).coerceAtLeast(1e-9)
        val elevDeg = asin((up / range).coerceIn(-1.0, 1.0)) * RAD_TO_DEG
        val azDeg = normalizeDeg(atan2(east, north) * RAD_TO_DEG)
        return TopocentricCoords(azimuthDeg = azDeg, elevationDeg = elevDeg, slantRangeKm = range)
    }

    /** Generates a sampled ground/orbital track around [centerEpochMillis] for the selected satellite. */
    fun computeOrbitTrack(
        record: SatelliteRecord,
        centerEpochMillis: Long,
        samplesBefore: Int = 36,
        samplesAfter: Int = 48
    ): List<OrbitalPosition> {
        val periodMs = (record.elements.periodMinutes.coerceIn(75.0, 1500.0) * 60_000.0)
        val totalSamples = samplesBefore + samplesAfter
        val spanMs = periodMs * 1.15
        val stepMs = spanMs / totalSamples
        val startMs = centerEpochMillis - (stepMs * samplesBefore)

        val pts = ArrayList<OrbitalPosition>(totalSamples + 1)
        for (i in 0..totalSamples) {
            val t = (startMs + i * stepMs).toLong()
            propagate(record, t)?.let { pts.add(it) }
        }
        return pts
    }

    /**
     * Near-Earth SGP4 propagation returning (position km, velocity km/s) in TEME/ECI frame.
     * Based on Hoots & Roehrich Spacetrack Report #3 / Vallado et al. (2006).
     */
    private fun propagateSgp4NearEarth(el: TleElements, tsince: Double): Pair<Vec3, Vec3>? {
        val ecc0 = el.eccentricity
        val inc0 = el.inclinationRad
        val om0 = el.raanRad
        val argp0 = el.argPerigeeRad
        val mo0 = el.meanAnomalyRad
        val noKozai = el.meanMotionRadPerMin
        val bstar = el.bstar

        val cosio = cos(inc0)
        val sinio = sin(inc0)
        val theta2 = cosio * cosio
        val x3thm1 = 3.0 * theta2 - 1.0
        val eosq = ecc0 * ecc0
        val betao2 = 1.0 - eosq
        val betao = sqrt(betao2)

        // Recover original mean motion (noUnk) and semimajor axis (ao)
        val a1 = (KE / noKozai).pow(2.0 / 3.0)
        val del1 = 0.75 * J2 * x3thm1 / (a1 * a1 * betao * betao2)
        val ao = a1 * (1.0 - del1 * (1.0 / 3.0 + del1 * (1.0 + 134.0 / 81.0 * del1)))
        val delo = 0.75 * J2 * x3thm1 / (ao * ao * betao * betao2)
        val noUnk = noKozai / (1.0 + delo)
        val aodp = (KE / noUnk).pow(2.0 / 3.0)

        val perigeeKm = (aodp * (1.0 - ecc0) - 1.0) * RADIUS_EARTH_KM
        val s = if (perigeeKm < 156.0) {
            val sKm = (perigeeKm - 78.0).coerceAtLeast(20.0)
            sKm / RADIUS_EARTH_KM + 1.0
        } else {
            78.0 / RADIUS_EARTH_KM + 1.0
        }
        val qzms2t = ((120.0 - 78.0) / RADIUS_EARTH_KM).pow(4.0)
        val pinvsq = 1.0 / ((aodp * betao2).pow(2.0))
        val tsi = 1.0 / (aodp - s)
        val eta = aodp * ecc0 * tsi
        val etasq = eta * eta
        val eeta = ecc0 * eta
        val psisq = abs(1.0 - etasq)
        val coef = qzms2t * tsi.pow(4.0)
        val coef1 = coef / psisq.pow(3.5)

        val c2 = coef1 * noUnk * (
            aodp * (1.0 + 1.5 * etasq + eeta * (4.0 + etasq)) +
                0.375 * J2 * tsi / psisq * x3thm1 * (8.0 + 3.0 * etasq * (8.0 + etasq))
            )
        val c1 = bstar * c2
        val c3 = if (ecc0 > 1.0e-4) -2.0 * coef * tsi * J3OJ2 * noUnk * sinio / ecc0 else 0.0
        val x1mth2 = 1.0 - theta2
        val c4 = 2.0 * noUnk * coef1 * aodp * betao2 * (
            eta * (2.0 + 0.5 * etasq) + ecc0 * (0.5 + 2.0 * etasq) -
                J2 * tsi / (aodp * psisq) * (
                    -3.0 * x3thm1 * (1.0 - 2.0 * eeta + etasq * (1.5 - 0.5 * eeta)) +
                        0.75 * x1mth2 * (2.0 * etasq - eeta * (1.0 + etasq)) * cos(2.0 * argp0)
                    )
            )
        val theta4 = theta2 * theta2
        val temp1 = 1.5 * J2 * pinvsq * noUnk
        val temp2 = 0.5 * temp1 * J2 * pinvsq
        val temp3 = -0.46875 * J4 * pinvsq * pinvsq * noUnk

        val mdot = noUnk + 0.5 * temp1 * betao * x3thm1 +
            0.0625 * temp2 * betao * (13.0 - 78.0 * theta2 + 137.0 * theta4)
        val argpdot = -0.5 * temp1 * (1.0 - 5.0 * theta2) +
            0.0625 * temp2 * (7.0 - 114.0 * theta2 + 395.0 * theta4) +
            temp3 * (3.0 - 36.0 * theta2 + 49.0 * theta4)
        val xhdot1 = -temp1 * cosio
        val nodeDot = xhdot1 + (0.5 * temp2 * (4.0 - 19.0 * theta2) +
            2.0 * temp3 * (3.0 - 7.0 * theta2)) * cosio

        val xnodcf = 3.5 * betao2 * xhdot1 * c1
        val t2cof = 1.5 * c1
        val xlcof = if (abs(cosio + 1.0) > 1.5e-12) {
            -0.25 * J3OJ2 * sinio * (3.0 + 5.0 * cosio) / (1.0 + cosio)
        } else {
            -0.25 * J3OJ2 * sinio * (3.0 + 5.0 * cosio) / 1.5e-12
        }
        val aycof = -0.5 * J3OJ2 * sinio
        val x7thm1 = 7.0 * theta2 - 1.0

        // Update for secular gravity and atmospheric drag
        val xmdf = mo0 + mdot * tsince
        val argpdf = argp0 + argpdot * tsince
        val nodedf = om0 + nodeDot * tsince
        val t2 = tsince * tsince
        val nodep = nodedf + xnodcf * t2
        var tempa = 1.0 - c1 * tsince
        var tempe = bstar * c4 * tsince
        var templ = t2cof * t2

        var argpp = argpdf
        var mm = xmdf
        if (perigeeKm >= 220.0) {
            val c5 = 2.0 * coef1 * aodp * betao2 * (1.0 + 2.75 * (etasq + eeta) + eeta * etasq)
            val omgcof = bstar * c3 * cos(argp0)
            val xmcof = if (ecc0 > 1e-4) -2.0 / 3.0 * coef * bstar / eeta else 0.0
            val delmo = (1.0 + eta * cos(mo0)).pow(3.0)
            val sinmao = sin(mo0)
            val d2 = 4.0 * aodp * tsi * c1 * c1
            val t3 = t2 * tsince
            val t4 = t3 * tsince
            val delomg = omgcof * tsince
            val delm = xmcof * ((1.0 + eta * cos(xmdf)).pow(3.0) - delmo)
            val temp = delomg + delm
            mm = xmdf + temp
            argpp = argpdf - temp
            val d3 = 0.25 * d2 * (17.0 * aodp + s) * tsi
            val d4 = 0.5 * d2 * d2 * aodp * tsi * (221.0 * aodp + 31.0 * s) / 16.0
            tempa = tempa - d2 * t2 - d3 * t3 - d4 * t4
            tempe = tempe + bstar * c5 * (sin(mm) - sinmao)
            templ = templ + (d2 * 2.0 + c1 * c1) * t3 / 3.0
        }

        val am = aodp * tempa * tempa
        val em = (ecc0 - tempe).coerceIn(1e-6, 0.99999)
        if (am <= 1.0) return null
        val xlm = mm + argpp + nodep + noUnk * templ

        // Long period periodics
        val axnl = em * cos(argpp)
        val tempInv = 1.0 / (am * (1.0 - em * em))
        val aynl = em * sin(argpp) + tempInv * aycof
        val xl = wrapRad(xlm + tempInv * xlcof * axnl)

        // Solve Kepler's equation for (E + w)
        val u = wrapRad(xl - nodep)
        var eo1 = u
        for (iter in 0 until 10) {
            val sineo1 = sin(eo1)
            val coseo1 = cos(eo1)
            val delta = (u - aynl * coseo1 + axnl * sineo1 - eo1) /
                (1.0 - coseo1 * axnl - sineo1 * aynl)
            val clamped = delta.coerceIn(-0.95, 0.95)
            eo1 += clamped
            if (abs(clamped) < 1e-12) break
        }

        // Short period preliminary quantities
        val sineo1 = sin(eo1)
        val coseo1 = cos(eo1)
        val ecose = axnl * coseo1 + aynl * sineo1
        val esine = axnl * sineo1 - aynl * coseo1
        val el2 = axnl * axnl + aynl * aynl
        val pl = am * (1.0 - el2)
        if (pl < 0.0) return null

        val rl = am * (1.0 - ecose)
        val rdotl = sqrt(am) * esine / rl
        val rvdotl = sqrt(pl) / rl
        val betal = sqrt(1.0 - el2)
        val temp = esine / (1.0 + betal)
        val sinu = am / rl * (sineo1 - aynl - axnl * temp)
        val cosu = am / rl * (coseo1 - axnl + aynl * temp)
        val su = atan2(sinu, cosu)
        val sin2u = (cosu + cosu) * sinu
        val cos2u = 1.0 - 2.0 * sinu * sinu
        val t1p = 1.0 / pl
        val t1j = 0.5 * J2 * t1p
        val t2j = t1j * t1p

        // Update for short periodics
        val mrt = rl * (1.0 - 1.5 * t2j * betal * x3thm1) + 0.5 * t1j * x1mth2 * cos2u
        val suCorr = su - 0.25 * t2j * x7thm1 * sin2u
        val xnode = nodep + 1.5 * t2j * cosio * sin2u
        val xinc = inc0 + 1.5 * t2j * cosio * sinio * cos2u
        val mvt = rdotl - noUnk * t1j * x1mth2 * sin2u / KE
        val rvdot = rvdotl + noUnk * t1j * (x1mth2 * cos2u + 1.5 * x3thm1) / KE

        return orbitalToEci(mrt, suCorr, xnode, xinc, mvt, rvdot)
    }

    /**
     * Keplerian propagator with J2 secular nodal precession and apsidal rotation.
     * Used cleanly for deep-space orbits (GPS/MEO/GEO) and edge-case near-Earth fallbacks.
     */
    private fun propagateKeplerJ2(el: TleElements, tsinceMin: Double): Pair<Vec3, Vec3>? {
        val aEr = (KE / el.meanMotionRadPerMin).pow(2.0 / 3.0)
        val e = el.eccentricity
        val p = aEr * (1.0 - e * e)
        if (p <= 1.0) return null
        val cosI = cos(el.inclinationRad)
        val sinI = sin(el.inclinationRad)
        val j2Rate = -1.5 * J2 * el.meanMotionRadPerMin / (p * p)
        val raanDot = j2Rate * cosI
        val argpDot = -0.5 * j2Rate * (5.0 * cosI * cosI - 1.0)

        val raan = el.raanRad + raanDot * tsinceMin
        val argp = el.argPerigeeRad + argpDot * tsinceMin
        val meanAnom = wrapRad(el.meanAnomalyRad + el.meanMotionRadPerMin * tsinceMin)

        // Solve M = E - e*sin(E)
        var eccAnom = meanAnom
        for (iter in 0 until 10) {
            val f = eccAnom - e * sin(eccAnom) - meanAnom
            val fPrime = 1.0 - e * cos(eccAnom)
            val delta = f / fPrime
            eccAnom -= delta
            if (abs(delta) < 1e-12) break
        }
        val trueAnom = atan2(sqrt(1.0 - e * e) * sin(eccAnom), cos(eccAnom) - e)
        val r = aEr * (1.0 - e * cos(eccAnom))
        val u = argp + trueAnom
        val rdot = sqrt(aEr) * e * sin(eccAnom) / r
        val rvdot = sqrt(p) / r
        return orbitalToEci(r, u, raan, el.inclinationRad, rdot, rvdot)
    }

    private fun orbitalToEci(
        rEr: Double,
        su: Double,
        xnode: Double,
        xinc: Double,
        mvt: Double,
        rvdot: Double
    ): Pair<Vec3, Vec3> {
        val sinsu = sin(su)
        val cossu = cos(su)
        val snod = sin(xnode)
        val cnod = cos(xnode)
        val sini = sin(xinc)
        val cosi = cos(xinc)

        val xmx = -snod * cosi
        val xmy = cnod * cosi
        val ux = xmx * sinsu + cnod * cossu
        val uy = xmy * sinsu + snod * cossu
        val uz = sini * sinsu
        val vx = xmx * cossu - cnod * sinsu
        val vy = xmy * cossu - snod * sinsu
        val vz = sini * cossu

        val vScale = RADIUS_EARTH_KM * KE / 60.0 // earth-radii/min -> km/s
        val rx = rEr * ux * RADIUS_EARTH_KM
        val ry = rEr * uy * RADIUS_EARTH_KM
        val rz = rEr * uz * RADIUS_EARTH_KM
        val velX = (mvt * ux + rvdot * vx) * vScale
        val velY = (mvt * uy + rvdot * vy) * vScale
        val velZ = (mvt * uz + rvdot * vz) * vScale
        return Vec3(rx, ry, rz) to Vec3(velX, velY, velZ)
    }

    private fun wrapRad(angle: Double): Double {
        var r = angle % TWO_PI
        if (r < 0.0) r += TWO_PI
        return r
    }

    private fun normalizeDeg(deg: Double): Double {
        var r = deg % 360.0
        if (r < 0.0) r += 360.0
        return r
    }

    private fun wrapLonDeg(deg: Double): Double {
        var r = (deg + 180.0) % 360.0
        if (r < 0.0) r += 360.0
        return r - 180.0
    }
}
