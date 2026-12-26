package com.example.data

import android.content.Context
import com.example.orbital.GeocodedPlace
import com.example.orbital.SatelliteCountryCatalog
import com.example.orbital.SatelliteGroup
import com.example.orbital.SatelliteRecord
import com.example.orbital.Sgp4Propagator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CatalogLoadResult(
    val records: List<SatelliteRecord>,
    val fromCache: Boolean,
    val fetchedAtMillis: Long,
    val warningMessage: String? = null
)

class SatelliteRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Polite identifying User-Agent per CelesTrak usage guidelines (avoids generic okhttp/x.x blocks)
    private val appUserAgent = "ILISpaceTracker/1.0 (Android; educational satellite visualization)"

    // Circuit breaker: avoid hammering CelesTrak if it returned HTTP 403/429 recently
    @Volatile
    private var celestrakCooldownUntilMs: Long = 0L

    private val cacheDir: File
        get() = File(context.filesDir, "celestrak_cache").apply { mkdirs() }

    private fun cacheFile(group: SatelliteGroup): File =
        File(cacheDir, "${group.apiKey}.tle")

    private fun isCelestrakCoolingDown(): Boolean =
        System.currentTimeMillis() < celestrakCooldownUntilMs

    private fun tripCelestrakCooldown(code: Int) {
        if (code == 403 || code == 429) {
            // Stop hitting CelesTrak for 15 minutes so we don't extend an IP block
            celestrakCooldownUntilMs = System.currentTimeMillis() + 15L * 60L * 1000L
        }
    }

    suspend fun fetchGroup(
        group: SatelliteGroup,
        forceRefresh: Boolean = false
    ): Result<CatalogLoadResult> = withContext(Dispatchers.IO) {
        val file = cacheFile(group)
        val now = System.currentTimeMillis()
        val cacheMaxAgeMs = 2L * 60L * 60L * 1000L // CelesTrak GP updates roughly every 2 hours

        // 1. Serve fresh cache when available (unless user explicitly tapped Reload)
        if (!forceRefresh && file.exists() && now - file.lastModified() < cacheMaxAgeMs) {
            val cached = readCachedTle(file)
            if (cached.isNotEmpty()) {
                return@withContext Result.success(
                    CatalogLoadResult(
                        records = cached,
                        fromCache = true,
                        fetchedAtMillis = file.lastModified()
                    )
                )
            }
        }

        // 2. Try CelesTrak directly (lowercase format=tle, single polite request)
        var primaryError: Exception? = null
        if (!isCelestrakCoolingDown() || forceRefresh) {
            val url = "https://celestrak.org/NORAD/elements/gp.php?GROUP=${group.apiKey}&FORMAT=tle"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", appUserAgent)
                .header("Accept", "text/plain, */*")
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        tripCelestrakCooldown(response.code)
                        throw IllegalStateException("CelesTrak returned HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = Sgp4Propagator.parseTleCatalog(body)
                    if (parsed.isEmpty()) {
                        throw IllegalStateException("No orbital records returned by CelesTrak.")
                    }
                    celestrakCooldownUntilMs = 0L
                    runCatching { file.writeText(body) }
                    return@withContext Result.success(
                        CatalogLoadResult(
                            records = parsed,
                            fromCache = false,
                            fetchedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            } catch (e: Exception) {
                primaryError = e
            }
        } else {
            primaryError = IllegalStateException("CelesTrak temporarily paused after HTTP 403/429")
        }

        // 3. Fallback to tle.ivanstanojevic.me public TLE API (no key required)
        val tleApiRecords = runCatching { fetchFromTleApi(group) }.getOrNull()
        if (!tleApiRecords.isNullOrEmpty()) {
            runCatching { writeTleCache(file, tleApiRecords) }
            return@withContext Result.success(
                CatalogLoadResult(
                    records = tleApiRecords,
                    fromCache = false,
                    fetchedAtMillis = System.currentTimeMillis(),
                    warningMessage = "Using backup TLE feed (${tleApiRecords.size} live satellites)."
                )
            )
        }

        // 4. Fallback to SatNOGS DB public TLE API (no key required)
        val satnogsRecords = runCatching { fetchFromSatnogsTle() }.getOrNull()
        if (!satnogsRecords.isNullOrEmpty()) {
            runCatching { writeTleCache(file, satnogsRecords) }
            return@withContext Result.success(
                CatalogLoadResult(
                    records = satnogsRecords,
                    fromCache = false,
                    fetchedAtMillis = System.currentTimeMillis(),
                    warningMessage = "Using SatNOGS live feed (${satnogsRecords.size} satellites)."
                )
            )
        }

        // 5. Serve stale local cache if one exists from a prior successful load
        if (file.exists()) {
            val cached = readCachedTle(file)
            if (cached.isNotEmpty()) {
                return@withContext Result.success(
                    CatalogLoadResult(
                        records = cached,
                        fromCache = true,
                        fetchedAtMillis = file.lastModified(),
                        warningMessage = "Showing cached orbital data (${primaryError?.message ?: "offline"})."
                    )
                )
            }
        }

        Result.failure(primaryError ?: IllegalStateException("Unable to reach orbital data sources."))
    }

    /** Public backup TLE API (https://tle.ivanstanojevic.me) — returns live JSON TLE sets. */
    private fun fetchFromTleApi(group: SatelliteGroup): List<SatelliteRecord> {
        val queries = when (group) {
            SatelliteGroup.STATIONS -> listOf("ISS", "CSS", "TIANGONG")
            SatelliteGroup.STARLINK -> listOf("STARLINK")
            SatelliteGroup.WEATHER -> listOf("NOAA", "METEOSAT", "GOES")
            SatelliteGroup.GPS -> listOf("NAVSTAR", "GPS")
            SatelliteGroup.VISUAL -> listOf("ISS", "HUBBLE", "CSS", "NOAA")
            SatelliteGroup.ACTIVE -> listOf("STARLINK", "NOAA", "NAVSTAR", "COSMOS", "ISS")
        }

        val collected = LinkedHashMap<Int, SatelliteRecord>()
        for (q in queries) {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val url = "https://tle.ivanstanojevic.me/api/tle/?search=$encoded&page-size=100"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", appUserAgent)
                .header("Accept", "application/json")
                .build()
            runCatching {
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val root = JSONObject(response.body?.string().orEmpty())
                    val members = root.optJSONArray("member") ?: return@use
                    for (i in 0 until members.length()) {
                        val obj = members.getJSONObject(i)
                        val name = obj.optString("name").trim()
                        val l1 = obj.optString("line1").trim()
                        val l2 = obj.optString("line2").trim()
                        val parsed = Sgp4Propagator.parseSingleTle(name, l1, l2)
                        if (parsed != null) {
                            collected[parsed.noradId] = parsed
                        }
                    }
                }
            }
        }
        return collected.values.toList()
    }

    /** Public SatNOGS DB TLE feed (https://db.satnogs.org/api/tle/). */
    private fun fetchFromSatnogsTle(): List<SatelliteRecord> {
        val url = "https://db.satnogs.org/api/tle/?format=json"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", appUserAgent)
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("SatNOGS returned HTTP ${response.code}")
            }
            val arr = JSONArray(response.body?.string().orEmpty())
            val out = LinkedHashMap<Int, SatelliteRecord>()
            val limit = minOf(arr.length(), 1500)
            for (i in 0 until limit) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("tle0").removePrefix("0 ").trim()
                val l1 = obj.optString("tle1").trim()
                val l2 = obj.optString("tle2").trim()
                val parsed = Sgp4Propagator.parseSingleTle(name, l1, l2)
                if (parsed != null) {
                    out[parsed.noradId] = parsed
                }
            }
            return out.values.toList()
        }
    }

    private fun readCachedTle(file: File): List<SatelliteRecord> {
        val text = runCatching { file.readText() }.getOrNull() ?: return emptyList()
        return Sgp4Propagator.parseTleCatalog(text)
    }

    private fun writeTleCache(file: File, records: List<SatelliteRecord>) {
        file.bufferedWriter().use { writer ->
            for (rec in records) {
                writer.append(rec.name).append('\n')
                    .append(rec.line1).append('\n')
                    .append(rec.line2).append('\n')
            }
        }
    }

    /** Real geocoding using OpenStreetMap Nominatim (free, no API key required). */
    suspend fun searchPlace(query: String): Result<List<GeocodedPlace>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", appUserAgent)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Place search returned HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val arr = JSONArray(body)
                val out = ArrayList<GeocodedPlace>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val displayName = obj.optString("display_name")
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val shortName = displayName.split(",").take(2).joinToString(",").trim()
                    out.add(
                        GeocodedPlace(
                            displayName = displayName,
                            shortName = shortName.ifBlank { displayName },
                            latitudeDeg = lat,
                            longitudeDeg = lon
                        )
                    )
                }
                out
            }
        }
    }

    /**
     * Looks up a single satellite's owner country code on demand.
     * Uses CelesTrak SATCAT when healthy, and automatically falls back to SatNOGS DB
     * (ISO-2 country code) when CelesTrak is rate-limited or returns HTTP 403.
     */
    suspend fun fetchSatelliteOwner(noradId: Int): String? = withContext(Dispatchers.IO) {
        if (!isCelestrakCoolingDown()) {
            val fromCelestrak = fetchOwnerFromCelestrak(noradId)
            if (!fromCelestrak.isNullOrBlank()) return@withContext fromCelestrak
        }
        fetchOwnerFromSatnogs(noradId)
    }

    private fun fetchOwnerFromCelestrak(noradId: Int): String? {
        val url = "https://celestrak.org/satcat/records.php?CATNR=$noradId&FORMAT=json"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", appUserAgent)
            .header("Accept", "application/json")
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    tripCelestrakCooldown(response.code)
                    return@use null
                }
                val body = response.body?.string().orEmpty()
                val arr = JSONArray(body)
                if (arr.length() == 0) return@use null
                arr.getJSONObject(0).optString("OWNER").trim().ifEmpty { null }
            }
        }.getOrNull()
    }

    private fun fetchOwnerFromSatnogs(noradId: Int): String? {
        val url = "https://db.satnogs.org/api/satellites/?norad_cat_id=$noradId&format=json"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", appUserAgent)
            .header("Accept", "application/json")
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val arr = JSONArray(response.body?.string().orEmpty())
                if (arr.length() == 0) return@use null
                val countries = arr.getJSONObject(0).optString("countries").trim()
                val first = countries.split(",").firstOrNull()?.trim().orEmpty()
                if (first.isNotEmpty()) {
                    // Validate via SatelliteCountryCatalog to ensure consistent formatting
                    SatelliteCountryCatalog.fromOwnerCode(first).ownerCode
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
