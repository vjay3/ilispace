package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SatelliteRepository
import com.example.orbital.CountryOwnerInfo
import com.example.orbital.DisplayLimit
import com.example.orbital.GeocodedPlace
import com.example.orbital.ObserverLocation
import com.example.orbital.OrbitalPosition
import com.example.orbital.SatelliteCountryCatalog
import com.example.orbital.SatelliteGroup
import com.example.orbital.SatelliteRecord
import com.example.orbital.Sgp4Propagator
import com.example.orbital.SimSpeed
import com.example.orbital.SubsolarPoint
import com.example.orbital.TrackedSatellite
import com.example.ui.components.GlobeCameraTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppDestination {
    GLOBE, OVERHEAD, CONTROLS
}

data class SpaceTrackerUiState(
    val destination: AppDestination = AppDestination.GLOBE,
    val group: SatelliteGroup = SatelliteGroup.ACTIVE,
    val displayLimit: DisplayLimit = DisplayLimit.L1500,
    val filterQuery: String = "",
    val observer: ObserverLocation = ObserverLocation(),
    val epochMillis: Long = System.currentTimeMillis(),
    val isLiveClock: Boolean = true,
    val isPlaying: Boolean = false,
    val simSpeed: SimSpeed = SimSpeed.X60,
    val showTerminator: Boolean = true,
    val showOrbitTrack: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String = "Connecting to CelesTrak orbital catalogue…",
    val fetchedAtMillis: Long? = null,
    val fromCache: Boolean = false,
    val totalCatalogCount: Int = 0,
    val displayedSatellites: List<TrackedSatellite> = emptyList(),
    val aboveHorizonSatellites: List<TrackedSatellite> = emptyList(),
    val selectedNoradId: Int? = null,
    val selectedSatellite: TrackedSatellite? = null,
    val selectedOwner: CountryOwnerInfo? = null,
    val isLoadingOwner: Boolean = false,
    val selectedOrbitTrack: List<OrbitalPosition> = emptyList(),
    val showDetailSheet: Boolean = false,
    val showDateTimeDialog: Boolean = false,
    val subsolarPoint: SubsolarPoint = Sgp4Propagator.computeSubsolarPoint(System.currentTimeMillis()),
    val cameraTarget: GlobeCameraTarget? = null,
    val placeQuery: String = "",
    val placeResults: List<GeocodedPlace> = emptyList(),
    val isSearchingPlace: Boolean = false,
    val placeError: String? = null,
    val locationMessage: String? = null
)

class SpaceTrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SatelliteRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(SpaceTrackerUiState())
    val uiState: StateFlow<SpaceTrackerUiState> = _uiState.asStateFlow()

    @Volatile
    private var rawRecords: List<SatelliteRecord> = emptyList()
    @Volatile
    private var ownerCodeByNorad: MutableMap<Int, String> = java.util.concurrent.ConcurrentHashMap()
    private var propagationJob: Job? = null
    private var loadJob: Job? = null
    private var ownerLookupJob: Job? = null
    private var cameraToken = 1L

    init {
        loadCatalog(SatelliteGroup.ACTIVE, forceRefresh = false)
        startClockLoop()
    }

    private fun startClockLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                when {
                    current.isPlaying -> {
                        val nextEpoch = current.epochMillis + current.simSpeed.factor * 1000L
                        _uiState.update { it.copy(epochMillis = nextEpoch, isLiveClock = false) }
                        if (rawRecords.isNotEmpty()) recomputePositions(recomputeTrack = false)
                    }
                    current.isLiveClock -> {
                        val now = System.currentTimeMillis()
                        _uiState.update { it.copy(epochMillis = now) }
                        if (rawRecords.isNotEmpty()) recomputePositions(recomputeTrack = false)
                    }
                }
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun selectGroup(group: SatelliteGroup) {
        if (_uiState.value.group == group && rawRecords.isNotEmpty()) return
        _uiState.update {
            it.copy(
                group = group,
                selectedNoradId = null,
                selectedSatellite = null,
                selectedOrbitTrack = emptyList(),
                showDetailSheet = false
            )
        }
        loadCatalog(group, forceRefresh = false)
    }

    fun loadCatalog(group: SatelliteGroup = _uiState.value.group, forceRefresh: Boolean = true) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    group = group,
                    isLoading = true,
                    errorMessage = null,
                    statusMessage = "Downloading ${group.label.lowercase()} from CelesTrak…"
                )
            }
            val result = repository.fetchGroup(group, forceRefresh = forceRefresh)
            result.fold(
                onSuccess = { loaded ->
                    rawRecords = loaded.records
                    // Auto-pick ISS when viewing space stations for instant delight
                    val initialSelected = if (_uiState.value.selectedNoradId == null && group == SatelliteGroup.STATIONS) {
                        loaded.records.firstOrNull { it.noradId == 25544 }?.noradId ?: loaded.records.firstOrNull()?.noradId
                    } else {
                        _uiState.value.selectedNoradId
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            totalCatalogCount = loaded.records.size,
                            fetchedAtMillis = loaded.fetchedAtMillis,
                            fromCache = loaded.fromCache,
                            errorMessage = loaded.warningMessage,
                            selectedNoradId = initialSelected,
                            statusMessage = loaded.warningMessage
                                ?: if (loaded.fromCache) "Loaded ${loaded.records.size} cached records."
                                else "Loaded ${loaded.records.size} live orbital records."
                        )
                    }
                    recomputePositions(recomputeTrack = true)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Could not load satellite data: ${err.message ?: "network error"}.",
                            statusMessage = "Check connection and tap Retry."
                        )
                    }
                }
            )
        }
    }

    fun updateDisplayLimit(limit: DisplayLimit) {
        _uiState.update { it.copy(displayLimit = limit) }
        recomputePositions(recomputeTrack = false)
    }

    fun updateFilterQuery(query: String) {
        _uiState.update { it.copy(filterQuery = query) }
        recomputePositions(recomputeTrack = false)
    }

    fun togglePlayPause() {
        _uiState.update {
            val nextPlay = !it.isPlaying
            it.copy(isPlaying = nextPlay, isLiveClock = if (nextPlay) false else it.isLiveClock)
        }
    }

    fun cycleSpeed() {
        val speeds = SimSpeed.entries
        val next = speeds[(speeds.indexOf(_uiState.value.simSpeed) + 1) % speeds.size]
        _uiState.update { it.copy(simSpeed = next) }
    }

    fun setSpeed(speed: SimSpeed) {
        _uiState.update { it.copy(simSpeed = speed) }
    }

    fun resetToNow() {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(epochMillis = now, isLiveClock = true, isPlaying = false) }
        recomputePositions(recomputeTrack = true)
    }

    fun setExactUtcTime(epochMillis: Long) {
        _uiState.update {
            it.copy(
                epochMillis = epochMillis,
                isLiveClock = false,
                isPlaying = false,
                showDateTimeDialog = false
            )
        }
        recomputePositions(recomputeTrack = true)
    }

    fun setDateTimeDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showDateTimeDialog = visible) }
    }

    fun toggleTerminator() {
        _uiState.update { it.copy(showTerminator = !it.showTerminator) }
    }

    fun toggleOrbitTrack() {
        _uiState.update { it.copy(showOrbitTrack = !it.showOrbitTrack) }
        if (_uiState.value.showOrbitTrack) {
            recomputePositions(recomputeTrack = true)
        }
    }

    fun selectSatellite(noradId: Int, openSheet: Boolean = true) {
        val rec = rawRecords.firstOrNull { it.noradId == noradId }
        val cachedOwnerCode = ownerCodeByNorad[noradId]
        val initialOwner = when {
            cachedOwnerCode != null -> SatelliteCountryCatalog.fromOwnerCode(cachedOwnerCode)
            rec != null -> SatelliteCountryCatalog.inferFromName(rec.name)
            else -> null
        }
        _uiState.update {
            it.copy(
                selectedNoradId = noradId,
                selectedOwner = initialOwner,
                isLoadingOwner = cachedOwnerCode == null,
                showDetailSheet = openSheet
            )
        }
        recomputePositions(recomputeTrack = true)

        if (cachedOwnerCode == null) {
            ownerLookupJob?.cancel()
            ownerLookupJob = viewModelScope.launch {
                val fetchedCode = repository.fetchSatelliteOwner(noradId)
                if (fetchedCode != null) {
                    ownerCodeByNorad[noradId] = fetchedCode
                }
                if (_uiState.value.selectedNoradId == noradId) {
                    val resolved = when {
                        fetchedCode != null -> SatelliteCountryCatalog.fromOwnerCode(fetchedCode)
                        rec != null -> SatelliteCountryCatalog.inferFromName(rec.name) ?: SatelliteCountryCatalog.unknown
                        else -> SatelliteCountryCatalog.unknown
                    }
                    _uiState.update {
                        it.copy(
                            selectedOwner = resolved,
                            isLoadingOwner = false
                        )
                    }
                }
            }
        }
    }

    fun dismissDetailSheet() {
        _uiState.update { it.copy(showDetailSheet = false) }
    }

    fun clearSelection() {
        ownerLookupJob?.cancel()
        _uiState.update {
            it.copy(
                selectedNoradId = null,
                selectedSatellite = null,
                selectedOwner = null,
                isLoadingOwner = false,
                selectedOrbitTrack = emptyList(),
                showDetailSheet = false
            )
        }
    }

    fun focusOnSelectedSatellite() {
        val sat = _uiState.value.selectedSatellite ?: return
        cameraToken++
        _uiState.update {
            it.copy(
                destination = AppDestination.GLOBE,
                showDetailSheet = false,
                cameraTarget = GlobeCameraTarget(
                    latitudeDeg = sat.position.latitudeDeg,
                    longitudeDeg = sat.position.longitudeDeg,
                    zoom = 1.25f,
                    token = cameraToken
                )
            )
        }
    }

    fun focusOnObserver() {
        val obs = _uiState.value.observer
        cameraToken++
        _uiState.update {
            it.copy(
                destination = AppDestination.GLOBE,
                cameraTarget = GlobeCameraTarget(
                    latitudeDeg = obs.latitudeDeg,
                    longitudeDeg = obs.longitudeDeg,
                    zoom = 1.15f,
                    token = cameraToken
                )
            )
        }
    }

    fun updateObserver(name: String, latitudeDeg: Double, longitudeDeg: Double) {
        val clampedLat = latitudeDeg.coerceIn(-90.0, 90.0)
        val clampedLon = longitudeDeg.coerceIn(-180.0, 180.0)
        _uiState.update {
            it.copy(
                observer = ObserverLocation(name = name, latitudeDeg = clampedLat, longitudeDeg = clampedLon),
                placeResults = emptyList(),
                locationMessage = "Observer set to $name"
            )
        }
        recomputePositions(recomputeTrack = false)
    }

    fun setLocationMessage(message: String?) {
        _uiState.update { it.copy(locationMessage = message) }
    }

    fun updatePlaceQuery(query: String) {
        _uiState.update { it.copy(placeQuery = query, placeError = null) }
    }

    fun searchPlace() {
        val query = _uiState.value.placeQuery.trim()
        if (query.length < 2) {
            _uiState.update { it.copy(placeError = "Enter at least 2 characters to search.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingPlace = true, placeError = null) }
            repository.searchPlace(query).fold(
                onSuccess = { places ->
                    _uiState.update {
                        it.copy(
                            isSearchingPlace = false,
                            placeResults = places,
                            placeError = if (places.isEmpty()) "No matching places found." else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingPlace = false,
                            placeError = "Search failed: ${err.message ?: "check internet connection"}."
                        )
                    }
                }
            )
        }
    }

    private fun recomputePositions(recomputeTrack: Boolean) {
        val snapshot = rawRecords
        if (snapshot.isEmpty()) return
        val state = _uiState.value
        val epoch = state.epochMillis
        val observer = state.observer
        val needle = state.filterQuery.trim().lowercase()
        val limit = state.displayLimit.count ?: snapshot.size
        val selectedId = state.selectedNoradId

        propagationJob?.cancel()
        propagationJob = viewModelScope.launch(Dispatchers.Default) {
            val displayed = ArrayList<TrackedSatellite>(minOf(limit, snapshot.size))
            val above = ArrayList<TrackedSatellite>(256)
            var selectedTracked: TrackedSatellite? = null

            for (record in snapshot) {
                val matchesFilter = needle.isEmpty() ||
                    record.name.lowercase().contains(needle) ||
                    record.noradId.toString().contains(needle)
                val isSelected = record.noradId == selectedId
                if (!matchesFilter && !isSelected) continue

                val pos = Sgp4Propagator.propagate(record, epoch) ?: continue
                if (!pos.latitudeDeg.isFinite() || !pos.longitudeDeg.isFinite() || !pos.altitudeKm.isFinite()) continue
                val topo = Sgp4Propagator.topocentric(pos, observer)
                val tracked = TrackedSatellite(record, pos, topo)

                if (isSelected) {
                    selectedTracked = tracked
                }
                if (matchesFilter) {
                    if (topo.isAboveHorizon) {
                        above.add(tracked)
                    }
                    if (displayed.size < limit || isSelected) {
                        displayed.add(tracked)
                    }
                }
            }

            above.sortByDescending { it.topocentric.elevationDeg }
            val sun = Sgp4Propagator.computeSubsolarPoint(epoch)
            val orbitTrack = if (selectedTracked != null && state.showOrbitTrack) {
                if (recomputeTrack || state.selectedOrbitTrack.isEmpty()) {
                    Sgp4Propagator.computeOrbitTrack(selectedTracked.record, epoch)
                } else {
                    state.selectedOrbitTrack
                }
            } else {
                emptyList()
            }

            val status = if (state.errorMessage != null) {
                state.errorMessage
            } else {
                "Showing ${displayed.size} of ${snapshot.size} · Cyan above horizon"
            }

            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        displayedSatellites = displayed,
                        aboveHorizonSatellites = above,
                        selectedSatellite = selectedTracked,
                        selectedOrbitTrack = orbitTrack,
                        subsolarPoint = sun,
                        statusMessage = status
                    )
                }
            }
        }
    }
}
