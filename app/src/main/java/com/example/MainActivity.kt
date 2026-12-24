package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameCatalog
import com.example.data.ScreenRoute
import com.example.engine.RacingGlView
import com.example.ui.screens.CareerSelectScreen
import com.example.ui.screens.GameplayHudScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ModeSetupScreen
import com.example.ui.screens.PauseOverlayScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.StreetRacingTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        setContent {
            StreetRacingTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                // Proper Back navigation across every screen
                BackHandler(enabled = state.route != ScreenRoute.MAIN_MENU) {
                    when (state.route) {
                        ScreenRoute.PLAYING -> viewModel.pauseRace()
                        ScreenRoute.PAUSED -> viewModel.resumeRace()
                        ScreenRoute.SETTINGS -> viewModel.closeSettings()
                        ScreenRoute.GARAGE,
                        ScreenRoute.CAREER_SELECT,
                        ScreenRoute.MODE_SETUP,
                        ScreenRoute.RESULTS -> viewModel.openMainMenu()
                        ScreenRoute.MAIN_MENU -> {}
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Continuous full-bleed OpenGL ES 3D Scene (Menu Showroom / Garage / Race)
                    RacingGlView(
                        world = viewModel.world,
                        physics = viewModel.physics,
                        onHudFrame = viewModel::onHudFrame,
                        modifier = Modifier.fillMaxSize()
                    )

                    when (state.route) {
                        ScreenRoute.MAIN_MENU -> {
                            MainMenuScreen(
                                saveData = state.saveData,
                                dailyRewardAvailable = state.dailyRewardAvailable,
                                dailyRewardAmount = state.dailyRewardAmount,
                                onQuickPlay = viewModel::quickPlay,
                                onSelectMode = viewModel::openMode,
                                onOpenGarage = viewModel::openGarage,
                                onOpenSettings = { viewModel.openSettings(ScreenRoute.MAIN_MENU) },
                                onClaimDailyReward = viewModel::claimDailyReward
                            )
                        }

                        ScreenRoute.GARAGE -> {
                            val viewingCar = GameCatalog.carById(state.viewingCarId)
                            GarageScreen(
                                saveData = state.saveData,
                                viewingCar = viewingCar,
                                statusMessage = state.garageStatusMessage,
                                onBack = viewModel::openMainMenu,
                                onPrevCar = { viewModel.browseCarDelta(-1) },
                                onNextCar = { viewModel.browseCarDelta(1) },
                                onSelectOrBuyCar = viewModel::selectOrBuyCar,
                                onPaintSelected = viewModel::selectOrBuyPaint,
                                onWheelSelected = viewModel::selectOrBuyWheel,
                                onSpoilerSelected = viewModel::selectOrBuySpoiler,
                                onUpgradeClicked = viewModel::upgradeCar,
                                onRaceWithCar = viewModel::quickPlay
                            )
                        }

                        ScreenRoute.CAREER_SELECT -> {
                            CareerSelectScreen(
                                saveData = state.saveData,
                                onBack = viewModel::openMainMenu,
                                onStartMission = viewModel::startCareerMission
                            )
                        }

                        ScreenRoute.MODE_SETUP -> {
                            ModeSetupScreen(
                                mode = state.setupMode,
                                saveData = state.saveData,
                                onBack = viewModel::openMainMenu,
                                onStart = viewModel::startConfiguredMode
                            )
                        }

                        ScreenRoute.PLAYING -> {
                            val mode = state.activeRaceConfig?.mode ?: state.setupMode
                            GameplayHudScreen(
                                hud = state.hud,
                                mode = mode,
                                controls = viewModel.world.controls,
                                onPause = viewModel::pauseRace,
                                onCycleCamera = viewModel::cycleCamera
                            )
                        }

                        ScreenRoute.PAUSED -> {
                            PauseOverlayScreen(
                                onResume = viewModel::resumeRace,
                                onRestart = viewModel::restartRace,
                                onSettings = { viewModel.openSettings(ScreenRoute.PAUSED) },
                                onMainMenu = viewModel::openMainMenu
                            )
                        }

                        ScreenRoute.SETTINGS -> {
                            SettingsScreen(
                                settings = state.saveData.settings,
                                onBack = viewModel::closeSettings,
                                onUpdateSettings = viewModel::updateSettings,
                                onResetProgress = viewModel::resetAllProgress
                            )
                        }

                        ScreenRoute.RESULTS -> {
                            val res = state.lastResult
                            if (res != null) {
                                ResultsScreen(
                                    result = res,
                                    onRetry = viewModel::restartRace,
                                    onContinue = viewModel::continueAfterResults,
                                    onGarage = viewModel::openGarage,
                                    onMainMenu = viewModel::openMainMenu
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    viewModel.openMainMenu()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        viewModel.onAppResumed()
    }

    override fun onPause() {
        viewModel.onAppPaused()
        super.onPause()
    }

    // Desktop / Emulator keyboard driving controls
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val controls = viewModel.world.controls
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> { controls.throttle = true; return true }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> { controls.brake = true; return true }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> { controls.steerLeft = true; return true }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> { controls.steerRight = true; return true }
            KeyEvent.KEYCODE_SPACE -> { controls.handbrake = true; return true }
            KeyEvent.KEYCODE_C -> {
                if (viewModel.uiState.value.route == ScreenRoute.PLAYING) {
                    viewModel.cycleCamera()
                    return true
                }
            }
            KeyEvent.KEYCODE_P -> {
                if (viewModel.uiState.value.route == ScreenRoute.PLAYING) {
                    viewModel.pauseRace()
                    return true
                } else if (viewModel.uiState.value.route == ScreenRoute.PAUSED) {
                    viewModel.resumeRace()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        val controls = viewModel.world.controls
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> { controls.throttle = false; return true }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> { controls.brake = false; return true }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> { controls.steerLeft = false; return true }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> { controls.steerRight = false; return true }
            KeyEvent.KEYCODE_SPACE -> { controls.handbrake = false; return true }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
