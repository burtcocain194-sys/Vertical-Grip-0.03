package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CareerRepository
import com.example.data.FelsgriffDatabase
import com.example.data.RouteProgressRepository
import com.example.engine3d.GripMapStorage
import com.example.model.CareerCatalog
import com.example.model.CharacterVisualProfile
import com.example.model.SkillType
import com.example.ui.AppScreen
import com.example.ui.ClimbingViewModel
import com.example.ui.career.CareerHubScreen
import com.example.ui.components.GuideDialog
import com.example.ui.game.ClimbingGameScreen
import com.example.ui.menu.CragRoutePickerScreen
import com.example.ui.theme.FelsgriffTheme
import com.example.ui.training.ReactionGameScreen
import com.example.ui.training.SlacklineGameScreen
import com.example.ui.training.TrainingLobbyScreen
import com.example.ui.training.TreadmillGameScreen

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: ClimbingViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = FelsgriffDatabase.getInstance(applicationContext)
        val repository = RouteProgressRepository(db.routeRecordDao())
        val careerRepository = CareerRepository(db.careerDao())
        val gripStorage = GripMapStorage(applicationContext)
        viewModel = ViewModelProvider(
            this,
            ClimbingViewModel.Factory(repository, careerRepository, gripStorage)
        )[ClimbingViewModel::class.java]

        setContent {
            FelsgriffTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val records by viewModel.routeRecords.collectAsStateWithLifecycle()
                val careerEntities by viewModel.careerEntities.collectAsStateWithLifecycle()
                val selectedCharId by viewModel.selectedCharacterId.collectAsStateWithLifecycle()
                val surfaceField by viewModel.surfaceField.collectAsStateWithLifecycle()
                val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
                val showGuide by viewModel.showGuide.collectAsStateWithLifecycle()
                val showFirstTip by viewModel.showFirstTip.collectAsStateWithLifecycle()
                val isNewBest by viewModel.isNewBest.collectAsStateWithLifecycle()
                val isFirstAscent by viewModel.isFirstAscentRun.collectAsStateWithLifecycle()
                val showGripHeatmap by viewModel.showGripHeatmap.collectAsStateWithLifecycle()
                val orbitYawDeg by viewModel.orbitYawDeg.collectAsStateWithLifecycle()
                val orbitPitchDeg by viewModel.orbitPitchDeg.collectAsStateWithLifecycle()
                val cragSelectedRouteId by viewModel.cragSelectedRouteId.collectAsStateWithLifecycle()
                val cragPanX by viewModel.cragPanX.collectAsStateWithLifecycle()
                val cragZoom by viewModel.cragZoom.collectAsStateWithLifecycle()
                val activeVisualProfile by viewModel.activeVisualProfile.collectAsStateWithLifecycle()
                val trainingBanner by viewModel.lastTrainingBanner.collectAsStateWithLifecycle()
                val lastTrainingReport by viewModel.lastTrainingReport.collectAsStateWithLifecycle()

                val activeCharacter = CareerCatalog.characterById(selectedCharId)
                val activeSkills = careerEntities[selectedCharId]?.toSkills() ?: activeCharacter.baseSkills
                val currentVisual = CharacterVisualProfile.from(activeCharacter, activeSkills)
                val activeEffSkill = activeSkills.effectiveAverage(activeCharacter.strengthFactor).toInt()

                when (val cur = screen) {
                    AppScreen.Home -> {
                        CareerHubScreen(
                            selectedCharacterId = selectedCharId,
                            careerEntities = careerEntities,
                            routeRecords = records,
                            trainingBanner = trainingBanner,
                            onSelectCharacter = viewModel::selectCharacter,
                            onOpenCrag = { cragId -> viewModel.openCragPicker(cragId) },
                            onOpenTrainingLobby = viewModel::openTrainingLobby,
                            onDismissBanner = viewModel::dismissTrainingBanner,
                            onOpenGuide = viewModel::openGuide
                        )
                    }

                    is AppScreen.CragPicker -> {
                        val crag = viewModel.crags.firstOrNull { it.id == cur.cragId } ?: viewModel.crags.first()
                        CragRoutePickerScreen(
                            crag = crag,
                            surfaceField = surfaceField,
                            snapshot = snapshot,
                            characterVisual = activeVisualProfile ?: currentVisual,
                            selectedRouteId = cragSelectedRouteId,
                            routeRecords = records,
                            cragPanX = cragPanX,
                            cragZoom = cragZoom,
                            orbitPitchDeg = orbitPitchDeg,
                            activeEffSkill = activeEffSkill,
                            onPanCrag = viewModel::panCragBy,
                            onZoomCrag = viewModel::zoomCragBy,
                            onSelectRoute = viewModel::selectRouteOnCrag,
                            onStartRoute = viewModel::startRoute,
                            onBack = viewModel::openHome
                        )
                    }

                    AppScreen.TrainingLobby -> {
                        TrainingLobbyScreen(
                            characterName = activeCharacter.name,
                            skills = activeSkills,
                            banner = trainingBanner,
                            onStartSlackline = { viewModel.openTrainingMinigame(AppScreen.TrainingSlackline) },
                            onStartReaction = { viewModel.openTrainingMinigame(AppScreen.TrainingReaction) },
                            onStartTreadmill = { viewModel.openTrainingMinigame(AppScreen.TrainingTreadmill) },
                            onBack = viewModel::openHome
                        )
                    }

                    AppScreen.TrainingSlackline -> {
                        SlacklineGameScreen(
                            balanceSkill = activeSkills.balance,
                            characterVisual = currentVisual,
                            onFinish = { gain, summary ->
                                viewModel.recordTrainingSkillGain(SkillType.BALANCE, gain, summary)
                                viewModel.openTrainingLobby()
                            },
                            onBack = viewModel::openTrainingLobby
                        )
                    }

                    AppScreen.TrainingReaction -> {
                        ReactionGameScreen(
                            characterName = activeCharacter.name,
                            characterVisual = currentVisual,
                            onFinish = { gain, summary ->
                                viewModel.recordTrainingSkillGain(SkillType.KONZENTRATION, gain, summary)
                                viewModel.openTrainingLobby()
                            },
                            onBack = viewModel::openTrainingLobby
                        )
                    }

                    AppScreen.TrainingTreadmill -> {
                        TreadmillGameScreen(
                            ausdauerSkill = activeSkills.ausdauer,
                            characterVisual = currentVisual,
                            onFinish = { gain, summary ->
                                viewModel.recordTrainingSkillGain(SkillType.AUSDAUER, gain, summary)
                                viewModel.openTrainingLobby()
                            },
                            onBack = viewModel::openTrainingLobby
                        )
                    }

                    is AppScreen.Climbing -> {
                        ClimbingGameScreen(
                            surfaceField = surfaceField,
                            snapshot = snapshot,
                            events = viewModel.events,
                            isNewBest = isNewBest,
                            isFirstAscent = isFirstAscent,
                            showFirstTip = showFirstTip,
                            showGripHeatmap = showGripHeatmap,
                            orbitYawDeg = orbitYawDeg,
                            orbitPitchDeg = orbitPitchDeg,
                            characterVisual = activeVisualProfile ?: currentVisual,
                            trainingReport = lastTrainingReport,
                            onPhysicsStep = viewModel::stepPhysicsFromGL,
                            onJoystickDragStart = viewModel::onJoystickDragStart,
                            onJoystickDrag = viewModel::onJoystickDrag,
                            onJoystickRelease = viewModel::onJoystickRelease,
                            onJoystickShakeOut = viewModel::onJoystickShakeOut,
                            onGrabRopePad = viewModel::onGrabRopePad,
                            onCancelRopeClip = viewModel::onCancelRopeClip,
                            onToggleGripHeatmap = viewModel::toggleGripHeatmap,
                            onOrbitDrag = viewModel::orbitCameraBy,
                            onResetOrbit = viewModel::resetOrbitCamera,
                            onDismissFirstTip = viewModel::dismissFirstTip,
                            onSkipLowering = viewModel::skipLowering,
                            onResumeFromBolt = viewModel::resumeFromLastBolt,
                            onRestart = viewModel::restartCurrentRoute,
                            onNextRoute = viewModel::startNextRoute,
                            onReturnToCrag = viewModel::returnToCragFromSummary,
                            onBack = viewModel::backFromClimbing,
                            onOpenGuide = viewModel::openGuide
                        )
                    }
                }

                if (showGuide) {
                    GuideDialog(onDismiss = viewModel::closeGuide)
                }
            }
        }
    }
}
