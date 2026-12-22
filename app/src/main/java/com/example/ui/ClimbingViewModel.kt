package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CareerCharacterEntity
import com.example.data.CareerRepository
import com.example.data.RouteCatalog
import com.example.data.RouteProgressRepository
import com.example.data.RouteRecord
import com.example.engine.ClimbingPhysicsEngine
import com.example.engine3d.GripMapStorage
import com.example.engine3d.RockSurfaceField
import com.example.model.CareerCatalog
import com.example.model.CharacterSkills
import com.example.model.CharacterVisualProfile
import com.example.model.ClimbPhase
import com.example.model.ClimbTrainingReport
import com.example.model.ClimbingEvent
import com.example.model.ClimbingRoute
import com.example.model.CragArea
import com.example.model.EnvironmentTheme
import com.example.model.LimbType
import com.example.model.PhysicsSnapshot
import com.example.model.SkillType
import com.example.model.Vec2
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data class CragPicker(val cragId: String) : AppScreen
    data class Climbing(val routeId: String, val cragId: String) : AppScreen
    data object TrainingLobby : AppScreen
    data object TrainingSlackline : AppScreen
    data object TrainingReaction : AppScreen
    data object TrainingTreadmill : AppScreen
}

class ClimbingViewModel(
    private val repository: RouteProgressRepository,
    private val careerRepository: CareerRepository,
    private val gripMapStorage: GripMapStorage? = null
) : ViewModel() {

    val crags: List<CragArea> = RouteCatalog.crags
    val routes: List<ClimbingRoute> = RouteCatalog.allRoutes

    val routeRecords: StateFlow<Map<String, RouteRecord>> = repository.allRecords
        .map { list -> list.associateBy { it.routeId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val careerEntities: StateFlow<Map<String, CareerCharacterEntity>> = careerRepository.allCharacters
        .map { list -> list.associateBy { it.characterId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _selectedCharacterId = MutableStateFlow(CareerCatalog.characters.first().id)
    val selectedCharacterId: StateFlow<String> = _selectedCharacterId.asStateFlow()

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _showGuide = MutableStateFlow(false)
    val showGuide: StateFlow<Boolean> = _showGuide.asStateFlow()

    private val _showFirstTip = MutableStateFlow(true)
    val showFirstTip: StateFlow<Boolean> = _showFirstTip.asStateFlow()

    private val _isNewBest = MutableStateFlow(false)
    val isNewBest: StateFlow<Boolean> = _isNewBest.asStateFlow()

    private val _isFirstAscentRun = MutableStateFlow(false)
    val isFirstAscentRun: StateFlow<Boolean> = _isFirstAscentRun.asStateFlow()

    private val _activeVisualProfile = MutableStateFlow<CharacterVisualProfile?>(null)
    val activeVisualProfile: StateFlow<CharacterVisualProfile?> = _activeVisualProfile.asStateFlow()

    private val _showGripHeatmap = MutableStateFlow(false)
    val showGripHeatmap: StateFlow<Boolean> = _showGripHeatmap.asStateFlow()

    private val _orbitYawDeg = MutableStateFlow(0f)
    val orbitYawDeg: StateFlow<Float> = _orbitYawDeg.asStateFlow()

    private val _orbitPitchDeg = MutableStateFlow(0f)
    val orbitPitchDeg: StateFlow<Float> = _orbitPitchDeg.asStateFlow()

    // 3D Crag Route Picker state
    private val _cragSelectedRouteId = MutableStateFlow<String?>(null)
    val cragSelectedRouteId: StateFlow<String?> = _cragSelectedRouteId.asStateFlow()

    private val _cragPanX = MutableStateFlow(14.5f)
    val cragPanX: StateFlow<Float> = _cragPanX.asStateFlow()

    private val _cragZoom = MutableStateFlow(1.0f)
    val cragZoom: StateFlow<Float> = _cragZoom.asStateFlow()

    private val _lastTrainingBanner = MutableStateFlow<String?>(null)
    val lastTrainingBanner: StateFlow<String?> = _lastTrainingBanner.asStateFlow()

    private val _lastTrainingReport = MutableStateFlow<ClimbTrainingReport?>(null)
    val lastTrainingReport: StateFlow<ClimbTrainingReport?> = _lastTrainingReport.asStateFlow()

    private var engine = ClimbingPhysicsEngine(routes.first())

    private val _surfaceField = MutableStateFlow(engine.rockSurface)
    val surfaceField: StateFlow<RockSurfaceField> = _surfaceField.asStateFlow()

    private val _snapshot = MutableStateFlow(engine.snapshot())
    val snapshot: StateFlow<PhysicsSnapshot> = _snapshot.asStateFlow()

    private val _events = MutableSharedFlow<ClimbingEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ClimbingEvent> = _events.asSharedFlow()

    private var summitSavedForRun = false
    private var runBeforeSkills: CharacterSkills? = null

    fun currentSkills(charId: String = _selectedCharacterId.value): CharacterSkills {
        val entity = careerEntities.value[charId]
        return entity?.toSkills() ?: CareerCatalog.characterById(charId).baseSkills
    }

    init {
        viewModelScope.launch {
            val days = careerRepository.checkDetraining(_selectedCharacterId.value)
            if (days > 7f) {
                _lastTrainingBanner.value = "Trainingspause (${days.toInt()} Tage): Körperliche Skills leicht gesunken."
            }
        }
    }

    fun selectCharacter(characterId: String) {
        _selectedCharacterId.value = characterId
        viewModelScope.launch {
            val days = careerRepository.checkDetraining(characterId)
            careerRepository.selectCharacter(characterId)
            if (days > 7f) {
                _lastTrainingBanner.value = "Trainingspause (${days.toInt()} Tage): Skills leicht abgebaut."
            }
        }
    }

    fun openHome() {
        _screen.value = AppScreen.Home
    }

    fun openCragPicker(cragId: String, focusRouteId: String? = null) {
        val crag = crags.firstOrNull { it.id == cragId } ?: crags.first()
        val chosen = crag.routes.firstOrNull { it.id == focusRouteId } ?: crag.routes.first()
        val char = CareerCatalog.characterById(_selectedCharacterId.value)
        val skills = currentSkills(char.id)
        val visual = CharacterVisualProfile.from(char, skills)

        val field = RockSurfaceField(chosen)
        gripMapStorage?.loadInto(chosen.id, field)

        _activeVisualProfile.value = visual
        _cragSelectedRouteId.value = chosen.id
        _cragPanX.value = chosen.bolts.firstOrNull()?.x ?: 14.5f
        _cragZoom.value = 1.0f
        _orbitYawDeg.value = 0f
        _orbitPitchDeg.value = 4f

        engine.reset(
            newRoute = chosen,
            existingSurface = field,
            environment = EnvironmentTheme.OUTDOOR_CRAG,
            hasRope = true,
            hasClippingUI = false,
            showClipTutorialOverlay = false,
            skills = skills,
            heightScale = visual.heightScale,
            isTopRope = false,
            activeIndoorRouteId = null,
            strengthFactor = char.strengthFactor,
            baseBodyKg = char.baseBodyKg,
            isFirstAscent = (routeRecords.value[chosen.id]?.completedCount ?: 0) == 0
        )
        _surfaceField.value = field
        _snapshot.value = engine.snapshot()
        _screen.value = AppScreen.CragPicker(crag.id)
    }

    fun selectRouteOnCrag(routeId: String) {
        val currentPicker = _screen.value as? AppScreen.CragPicker ?: return
        val crag = crags.firstOrNull { it.id == currentPicker.cragId } ?: return
        val rt = crag.routes.firstOrNull { it.id == routeId } ?: return
        _cragSelectedRouteId.value = rt.id
        _cragPanX.value = rt.bolts.firstOrNull()?.x ?: _cragPanX.value
    }

    fun panCragBy(deltaX: Float, deltaPitchDeg: Float) {
        val maxW = _surfaceField.value.worldWidth
        _cragPanX.value = (_cragPanX.value + deltaX).coerceIn(1.8f, (maxW - 1.8f).coerceAtLeast(1.8f))
        _orbitPitchDeg.value = (_orbitPitchDeg.value + deltaPitchDeg).coerceIn(-12f, 26f)
    }

    fun zoomCragBy(factor: Float) {
        _cragZoom.value = (_cragZoom.value * factor).coerceIn(0.65f, 2.0f)
    }

    fun openTrainingLobby() {
        _screen.value = AppScreen.TrainingLobby
    }

    fun openTrainingMinigame(target: AppScreen) {
        _lastTrainingBanner.value = null
        _screen.value = target
    }

    fun dismissTrainingBanner() {
        _lastTrainingBanner.value = null
    }

    fun recordTrainingSkillGain(skill: SkillType, amount: Float, label: String) {
        val charId = _selectedCharacterId.value
        val clamped = amount.coerceAtLeast(0f)
        if (clamped <= 0f) {
            _lastTrainingBanner.value = label
            return
        }
        viewModelScope.launch {
            careerRepository.applySkillGain(charId, skill, clamped)
        }
        _lastTrainingBanner.value = "$label (+${"%.1f".format(clamped)} ${skill.displayName})"
    }

    fun startRoute(routeId: String) {
        val route = RouteCatalog.getRoute(routeId)
        val char = CareerCatalog.characterById(_selectedCharacterId.value)
        val skills = currentSkills(char.id)
        val visual = CharacterVisualProfile.from(char, skills)
        val firstAscent = (routeRecords.value[route.id]?.completedCount ?: 0) == 0

        val field = RockSurfaceField(route)
        gripMapStorage?.loadInto(route.id, field)

        summitSavedForRun = false
        runBeforeSkills = skills
        _lastTrainingReport.value = null
        _isNewBest.value = false
        _isFirstAscentRun.value = firstAscent
        _showFirstTip.value = true
        _orbitYawDeg.value = 0f
        _orbitPitchDeg.value = 0f
        _activeVisualProfile.value = visual

        engine.reset(
            newRoute = route,
            existingSurface = field,
            environment = EnvironmentTheme.OUTDOOR_CRAG,
            hasRope = true,
            hasClippingUI = true,
            showClipTutorialOverlay = false,
            skills = skills,
            heightScale = visual.heightScale,
            isTopRope = false,
            activeIndoorRouteId = null,
            strengthFactor = char.strengthFactor,
            baseBodyKg = char.baseBodyKg,
            isFirstAscent = firstAscent
        )
        _surfaceField.value = field
        _snapshot.value = engine.snapshot()
        _screen.value = AppScreen.Climbing(route.id, route.cragId)
        viewModelScope.launch {
            repository.recordAttempt(route.id)
        }
    }

    private fun finalizeAndPersistReport(isSummit: Boolean, recordAsSummit: Boolean = isSummit) {
        if (summitSavedForRun) return
        summitSavedForRun = true
        val char = CareerCatalog.characterById(_selectedCharacterId.value)
        val before = runBeforeSkills ?: currentSkills(char.id)
        val baseReport = engine.buildTrainingReport(isSummit = isSummit)

        // Compute exact projected after-skills snapshot for Vorher → Nachher evaluation view
        var after = before
        if (baseReport.hasEarnedProgress) {
            for ((skill, delta) in baseReport.skillGains) {
                if (delta > 0f && skill != SkillType.KRAFT && skill != SkillType.GEWICHT) {
                    after = after.add(skill, delta, char.baseBodyKg, char.heightScale)
                } else if (delta > 0f && skill == SkillType.KRAFT && baseReport.muscleGains.isEmpty()) {
                    after = after.add(skill, delta, char.baseBodyKg, char.heightScale)
                }
            }
            for ((group, delta) in baseReport.muscleGains) {
                if (delta > 0f) {
                    after = after.addMuscle(group, delta, char.baseBodyKg, char.heightScale)
                }
            }
            if (baseReport.fatDeltaKg != 0f) {
                after = after.adjustFat(baseReport.fatDeltaKg, char.baseBodyKg, char.heightScale)
            }
        }
        val enriched = baseReport.copy(
            beforeSkills = before,
            afterSkills = after,
            isFirstAscent = baseReport.isFirstAscent || _isFirstAscentRun.value
        )
        _lastTrainingReport.value = enriched

        val snap = engine.snapshot()
        val charId = _selectedCharacterId.value
        viewModelScope.launch {
            if (baseReport.hasEarnedProgress) {
                careerRepository.applySkillGains(
                    characterId = charId,
                    gains = enriched.skillGains,
                    muscleGains = enriched.muscleGains,
                    fatDeltaKg = enriched.fatDeltaKg
                )
            }
            if (recordAsSummit) {
                val (newBest, firstAsc) = repository.recordSummit(snap.route.id, snap.elapsedMs, snap.falls)
                _isNewBest.value = newBest
                _isFirstAscentRun.value = firstAsc
                _lastTrainingReport.value = _lastTrainingReport.value?.copy(isFirstAscent = firstAsc)
            }
        }
    }

    fun skipLowering() {
        engine.skipLoweringToSummary()
        _snapshot.value = engine.snapshot()
        if (!summitSavedForRun) {
            finalizeAndPersistReport(isSummit = _isFirstAscentRun.value || engine.snapshot().altitudeMeters >= engine.snapshot().route.anchorBolt.y - 1.2f)
        }
    }

    fun restartCurrentRoute() {
        val climbing = _screen.value as? AppScreen.Climbing ?: return
        if (!summitSavedForRun) {
            finalizeAndPersistReport(isSummit = false, recordAsSummit = false)
        }
        startRoute(climbing.routeId)
    }

    fun startNextRoute() {
        val climbing = _screen.value as? AppScreen.Climbing ?: return
        val crag = crags.firstOrNull { it.id == climbing.cragId }
        val pool = crag?.routes ?: routes
        val idx = pool.indexOfFirst { it.id == climbing.routeId }
        val next = pool.getOrNull(idx + 1) ?: pool.first()
        startRoute(next.id)
    }

    fun backFromClimbing() {
        val climbing = _screen.value as? AppScreen.Climbing
        val snap = engine.snapshot()
        // If mid-climb with earned altitude, lower gracefully or return to 3D crag picker
        if (!summitSavedForRun && snap.phase == ClimbPhase.CLIMBING && snap.altitudeMeters >= 2.2f) {
            engine.startLowering(fromSummit = false, firstAscent = false)
            finalizeAndPersistReport(isSummit = false, recordAsSummit = false)
            _snapshot.value = engine.snapshot()
            return
        }
        if (!summitSavedForRun && snap.phase == ClimbPhase.CLIMBING) {
            finalizeAndPersistReport(isSummit = false, recordAsSummit = false)
        }
        if (climbing != null) {
            openCragPicker(climbing.cragId, focusRouteId = climbing.routeId)
        } else {
            openHome()
        }
    }

    fun returnToCragFromSummary() {
        val climbing = _screen.value as? AppScreen.Climbing
        if (climbing != null) {
            openCragPicker(climbing.cragId, focusRouteId = climbing.routeId)
        } else {
            openHome()
        }
    }

    fun resumeFromLastBolt() {
        engine.resumeFromLastBolt()
        _snapshot.value = engine.snapshot()
    }

    fun toggleGripHeatmap() {
        _showGripHeatmap.value = !_showGripHeatmap.value
    }

    fun orbitCameraBy(deltaYawDeg: Float, deltaPitchDeg: Float) {
        _orbitYawDeg.value = (_orbitYawDeg.value + deltaYawDeg).coerceIn(-72f, 72f)
        _orbitPitchDeg.value = (_orbitPitchDeg.value + deltaPitchDeg).coerceIn(-35f, 42f)
    }

    fun resetOrbitCamera() {
        _orbitYawDeg.value = 0f
        _orbitPitchDeg.value = 0f
    }

    fun openGuide() {
        _showGuide.value = true
    }

    fun closeGuide() {
        _showGuide.value = false
    }

    fun dismissFirstTip() {
        _showFirstTip.value = false
    }

    fun onJoystickDragStart(limb: LimbType) {
        _showFirstTip.value = false
        engine.onJoystickDragStart(limb)
        _snapshot.value = engine.snapshot()
    }

    fun onJoystickDrag(limb: LimbType, normalizedVector: Vec2) {
        engine.onJoystickDrag(limb, normalizedVector)
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastUiEmitMs >= 24L) {
            lastUiEmitMs = nowMs
            _snapshot.value = engine.snapshot()
        }
    }

    fun onJoystickRelease(limb: LimbType) {
        engine.onJoystickRelease(limb)
        _snapshot.value = engine.snapshot()
    }

    fun onJoystickShakeOut(limb: LimbType, fromWiggle: Boolean) {
        _showFirstTip.value = false
        engine.triggerShakeOut(limb, fromWiggle)
        _snapshot.value = engine.snapshot()
    }

    fun onGrabRopePad(preferredLimb: LimbType? = null) {
        _showFirstTip.value = false
        engine.triggerGrabRope(preferredLimb)
        _snapshot.value = engine.snapshot()
    }

    fun onCancelRopeClip() {
        engine.cancelRopeClip()
        _snapshot.value = engine.snapshot()
    }

    @Volatile
    private var lastUiEmitMs: Long = 0L

    fun stepPhysicsFromGL(dtSeconds: Float): PhysicsSnapshot {
        if (_showGuide.value) return engine.snapshot()
        val emitted = engine.step(dtSeconds)
        val snap = engine.snapshot()

        val nowMs = System.currentTimeMillis()
        if (emitted.isNotEmpty() || nowMs - lastUiEmitMs >= 80L) {
            lastUiEmitMs = nowMs
            _snapshot.value = snap
        }

        for (event in emitted) {
            _events.tryEmit(event)
            if (event is ClimbingEvent.SummitReached && !summitSavedForRun) {
                val firstAsc = (routeRecords.value[snap.route.id]?.completedCount ?: 0) == 0
                _isFirstAscentRun.value = firstAsc
                // Trigger celebratory/exhausted/calm 3D lowering animation BEFORE showing evaluation card!
                engine.startLowering(fromSummit = true, firstAscent = firstAsc)
                finalizeAndPersistReport(isSummit = true, recordAsSummit = true)
                _snapshot.value = engine.snapshot()
            }
        }
        return snap
    }

    fun tickFrame(dtSeconds: Float) {
        stepPhysicsFromGL(dtSeconds)
    }

    class Factory(
        private val repository: RouteProgressRepository,
        private val careerRepository: CareerRepository,
        private val gripMapStorage: GripMapStorage? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClimbingViewModel(repository, careerRepository, gripMapStorage) as T
        }
    }
}

fun formatClimbTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    val tenths = ((ms % 1000L) / 100L).coerceIn(0L, 9L)
    return "%d:%02d.%d".format(mins, secs, tenths)
}
