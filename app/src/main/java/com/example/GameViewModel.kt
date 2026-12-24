package com.example

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import com.example.audio.SoundEngine
import com.example.data.CameraMode
import com.example.data.CarSpec
import com.example.data.CareerMission
import com.example.data.EnvironmentType
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.RaceConfig
import com.example.data.RaceResult
import com.example.data.SaveData
import com.example.data.SaveRepository
import com.example.data.ScreenRoute
import com.example.data.SpoilerStyle
import com.example.data.TimeOfDay
import com.example.data.UpgradeType
import com.example.data.WheelStyle
import com.example.engine.HudSnapshot
import com.example.engine.PhysicsEngine
import com.example.engine.RaceEventListener
import com.example.engine.RaceWorldState
import com.example.engine.SceneMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

data class GameUiState(
    val route: ScreenRoute = ScreenRoute.MAIN_MENU,
    val returnRouteFromSettings: ScreenRoute = ScreenRoute.MAIN_MENU,
    val setupMode: GameMode = GameMode.FREE_DRIVE,
    val saveData: SaveData = SaveData(),
    val viewingCarId: String = "street_sport",
    val garageStatusMessage: String? = null,
    val hud: HudSnapshot = HudSnapshot(),
    val activeRaceConfig: RaceConfig? = null,
    val lastResult: RaceResult? = null,
    val dailyRewardAvailable: Boolean = false,
    val dailyRewardAmount: Int = 250
)

class GameViewModel(application: Application) : AndroidViewModel(application), RaceEventListener {

    private val saveRepo = SaveRepository(application)
    val soundEngine = SoundEngine()
    val world = RaceWorldState()
    val physics = PhysicsEngine()

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        physics.listener = this
        val loaded = saveRepo.load()
        val today = currentEpochDay()
        val rewardAvailable = loaded.lastDailyRewardDay < today
        val streak = if (loaded.lastDailyRewardDay == today - 1L) loaded.dailyStreak else 0

        _uiState.value = GameUiState(
            saveData = loaded,
            viewingCarId = loaded.selectedCarId,
            dailyRewardAvailable = rewardAvailable,
            dailyRewardAmount = GameCatalog.dailyRewardCoins(streak)
        )
        applySettingsToEngine(loaded.settings)
        syncWorldCarVisuals(loaded.selectedCarId, loaded)
        soundEngine.start()
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }

    fun onAppResumed() {
        soundEngine.paused = _uiState.value.route == ScreenRoute.PAUSED
    }

    fun onAppPaused() {
        soundEngine.paused = true
        world.controls.clear()
        saveRepo.save(_uiState.value.saveData)
    }

    /** Called ~20x/sec from the GL thread to push HUD & audio parameters. */
    fun onHudFrame(@Suppress("UNUSED_PARAMETER") dt: Float) {
        val state = _uiState.value
        val inRace = state.route == ScreenRoute.PLAYING
        soundEngine.engineActive = inRace && !world.raceEnded
        soundEngine.paused = state.route == ScreenRoute.PAUSED
        if (inRace) {
            val snap = physics.buildHudSnapshot(world)
            soundEngine.speedNorm = snap.maxSpeedNorm
            soundEngine.rpmNorm = snap.rpmNorm
            soundEngine.throttle = if (world.controls.throttle) 1f else 0f
            soundEngine.driftIntensity = if (snap.isDrifting) 1f else 0f
            soundEngine.brakingIntensity = if (snap.isBraking) 1f else 0f
            _uiState.value = state.copy(hud = snap)
        }
    }

    // --- Navigation ---

    fun openMainMenu() {
        soundEngine.playClick()
        world.paused = false
        world.controls.clear()
        world.sceneMode = SceneMode.MENU_SHOWROOM
        syncWorldCarVisuals(_uiState.value.saveData.selectedCarId, _uiState.value.saveData)
        _uiState.value = _uiState.value.copy(
            route = ScreenRoute.MAIN_MENU,
            garageStatusMessage = null
        )
    }

    fun openGarage() {
        soundEngine.playClick()
        val sd = _uiState.value.saveData
        world.paused = false
        world.controls.clear()
        world.sceneMode = SceneMode.GARAGE_SHOWROOM
        world.garageAutoSpin = true
        world.garageYawDeg = -34f
        syncWorldCarVisuals(sd.selectedCarId, sd)
        _uiState.value = _uiState.value.copy(
            route = ScreenRoute.GARAGE,
            viewingCarId = sd.selectedCarId,
            garageStatusMessage = null
        )
    }

    fun openMode(mode: GameMode) {
        soundEngine.playClick()
        world.controls.clear()
        if (mode == GameMode.CAREER) {
            _uiState.value = _uiState.value.copy(route = ScreenRoute.CAREER_SELECT)
        } else {
            _uiState.value = _uiState.value.copy(
                route = ScreenRoute.MODE_SETUP,
                setupMode = mode
            )
        }
    }

    fun quickPlay() {
        soundEngine.playClick()
        val sd = _uiState.value.saveData
        val nextMission = GameCatalog.careerMissions.firstOrNull { it.id !in sd.completedMissionIds }
        if (nextMission != null) {
            startRace(
                RaceConfig(
                    mode = GameMode.CAREER,
                    environment = nextMission.environment,
                    timeOfDay = nextMission.timeOfDay,
                    mission = nextMission
                )
            )
        } else {
            startRace(
                RaceConfig(
                    mode = GameMode.ENDLESS,
                    environment = EnvironmentType.HIGHWAY,
                    timeOfDay = sd.settings.preferredTimeOfDay
                )
            )
        }
    }

    fun startCareerMission(mission: CareerMission) {
        soundEngine.playClick()
        startRace(
            RaceConfig(
                mode = GameMode.CAREER,
                environment = mission.environment,
                timeOfDay = mission.timeOfDay,
                mission = mission
            )
        )
    }

    fun startConfiguredMode(env: EnvironmentType, tod: TimeOfDay) {
        soundEngine.playClick()
        val mode = _uiState.value.setupMode
        startRace(RaceConfig(mode = mode, environment = env, timeOfDay = tod))
    }

    fun startRace(config: RaceConfig) {
        val sd = _uiState.value.saveData
        val car = GameCatalog.carById(sd.selectedCarId)
        val custom = sd.customizations[car.id] ?: GameCatalog.defaultCustomizationFor(car)
        val stats = GameCatalog.computeStats(car, custom)
        syncWorldCarVisuals(car.id, sd)
        world.cameraMode = sd.settings.cameraMode
        physics.startRace(world, config, stats)
        _uiState.value = _uiState.value.copy(
            route = ScreenRoute.PLAYING,
            activeRaceConfig = config,
            hud = physics.buildHudSnapshot(world),
            lastResult = null
        )
    }

    fun pauseRace() {
        if (_uiState.value.route != ScreenRoute.PLAYING) return
        soundEngine.playClick()
        world.paused = true
        world.controls.clear()
        soundEngine.paused = true
        _uiState.value = _uiState.value.copy(route = ScreenRoute.PAUSED)
    }

    fun resumeRace() {
        soundEngine.playClick()
        world.paused = false
        soundEngine.paused = false
        _uiState.value = _uiState.value.copy(route = ScreenRoute.PLAYING)
    }

    fun restartRace() {
        val cfg = _uiState.value.activeRaceConfig ?: return
        soundEngine.playClick()
        startRace(cfg)
    }

    fun openSettings(from: ScreenRoute) {
        soundEngine.playClick()
        _uiState.value = _uiState.value.copy(
            route = ScreenRoute.SETTINGS,
            returnRouteFromSettings = from
        )
    }

    fun closeSettings() {
        soundEngine.playClick()
        val target = _uiState.value.returnRouteFromSettings
        _uiState.value = _uiState.value.copy(route = target)
    }

    fun cycleCamera() {
        soundEngine.playClick()
        val modes = CameraMode.entries
        val next = modes[(world.cameraMode.ordinal + 1) % modes.size]
        world.cameraMode = next
        val updatedSettings = _uiState.value.saveData.settings.copy(cameraMode = next)
        persistSave(_uiState.value.saveData.copy(settings = updatedSettings))
        _uiState.value = _uiState.value.copy(hud = physics.buildHudSnapshot(world))
    }

    fun updateSettings(newSettings: GameSettings) {
        applySettingsToEngine(newSettings)
        persistSave(_uiState.value.saveData.copy(settings = newSettings))
    }

    fun resetAllProgress() {
        soundEngine.playClick()
        val fresh = saveRepo.reset()
        applySettingsToEngine(fresh.settings)
        syncWorldCarVisuals(fresh.selectedCarId, fresh)
        _uiState.value = GameUiState(
            route = ScreenRoute.MAIN_MENU,
            saveData = fresh,
            viewingCarId = fresh.selectedCarId,
            dailyRewardAvailable = true,
            dailyRewardAmount = GameCatalog.dailyRewardCoins(0)
        )
    }

    fun claimDailyReward() {
        val state = _uiState.value
        if (!state.dailyRewardAvailable) return
        val sd = state.saveData
        val today = currentEpochDay()
        val nextStreak = if (sd.lastDailyRewardDay == today - 1L) sd.dailyStreak + 1 else 1
        val reward = GameCatalog.dailyRewardCoins(nextStreak - 1)
        val updated = sd.copy(
            coins = sd.coins + reward,
            lastDailyRewardDay = today,
            dailyStreak = nextStreak
        )
        soundEngine.playPurchase()
        vibrate(45L)
        persistSave(updated)
        _uiState.value = _uiState.value.copy(
            dailyRewardAvailable = false,
            dailyRewardAmount = GameCatalog.dailyRewardCoins(nextStreak)
        )
    }

    // --- Garage Actions ---

    fun browseCarDelta(delta: Int) {
        soundEngine.playClick()
        val cars = GameCatalog.cars
        val idx = cars.indexOfFirst { it.id == _uiState.value.viewingCarId }.coerceAtLeast(0)
        val nextIdx = (idx + delta + cars.size) % cars.size
        val nextCar = cars[nextIdx]
        world.garageAutoSpin = true
        syncWorldCarVisuals(nextCar.id, _uiState.value.saveData)
        _uiState.value = _uiState.value.copy(viewingCarId = nextCar.id, garageStatusMessage = null)
    }

    fun selectOrBuyCar(car: CarSpec) {
        val sd = _uiState.value.saveData
        if (car.id in sd.ownedCarIds) {
            soundEngine.playClick()
            val updated = sd.copy(selectedCarId = car.id)
            persistSave(updated)
            syncWorldCarVisuals(car.id, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "${car.name} equipped!")
            return
        }
        if (sd.level < car.requiredLevel) {
            _uiState.value = _uiState.value.copy(garageStatusMessage = "Reach Level ${car.requiredLevel} to unlock")
            return
        }
        if (sd.coins < car.price) {
            _uiState.value = _uiState.value.copy(garageStatusMessage = "Not enough coins")
            return
        }
        val updated = sd.copy(
            coins = sd.coins - car.price,
            ownedCarIds = sd.ownedCarIds + car.id,
            selectedCarId = car.id
        )
        soundEngine.playPurchase()
        vibrate(50L)
        persistSave(updated)
        syncWorldCarVisuals(car.id, updated)
        _uiState.value = _uiState.value.copy(garageStatusMessage = "Purchased ${car.name}!")
    }

    fun selectOrBuyPaint(paintId: String) {
        val sd = _uiState.value.saveData
        val carId = _uiState.value.viewingCarId
        if (carId !in sd.ownedCarIds) return
        val paint = GameCatalog.paintById(paintId)
        val custom = sd.customizations[carId] ?: GameCatalog.defaultCustomizationFor(GameCatalog.carById(carId))
        if (paintId in custom.unlockedPaints) {
            soundEngine.playClick()
            val newCustom = custom.copy(paintId = paintId)
            val updated = sd.copy(customizations = sd.customizations + (carId to newCustom))
            persistSave(updated)
            syncWorldCarVisuals(carId, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "${paint.name} applied")
        } else {
            if (sd.coins < paint.price) {
                _uiState.value = _uiState.value.copy(garageStatusMessage = "Need ${paint.price} coins for ${paint.name}")
                return
            }
            val newCustom = custom.copy(paintId = paintId, unlockedPaints = custom.unlockedPaints + paintId)
            val updated = sd.copy(coins = sd.coins - paint.price, customizations = sd.customizations + (carId to newCustom))
            soundEngine.playPurchase()
            persistSave(updated)
            syncWorldCarVisuals(carId, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "Unlocked ${paint.name}!")
        }
    }

    fun selectOrBuyWheel(style: WheelStyle) {
        val sd = _uiState.value.saveData
        val carId = _uiState.value.viewingCarId
        if (carId !in sd.ownedCarIds) return
        val custom = sd.customizations[carId] ?: GameCatalog.defaultCustomizationFor(GameCatalog.carById(carId))
        if (style in custom.unlockedWheels) {
            soundEngine.playClick()
            val newCustom = custom.copy(wheelStyle = style)
            val updated = sd.copy(customizations = sd.customizations + (carId to newCustom))
            persistSave(updated)
            syncWorldCarVisuals(carId, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "${style.title} fitted")
        } else {
            if (sd.coins < style.price) {
                _uiState.value = _uiState.value.copy(garageStatusMessage = "Need ${style.price} coins for ${style.title}")
                return
            }
            val newCustom = custom.copy(wheelStyle = style, unlockedWheels = custom.unlockedWheels + style)
            val updated = sd.copy(coins = sd.coins - style.price, customizations = sd.customizations + (carId to newCustom))
            soundEngine.playPurchase()
            persistSave(updated)
            syncWorldCarVisuals(carId, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "Installed ${style.title}!")
        }
    }

    fun selectOrBuySpoiler(style: SpoilerStyle) {
        val sd = _uiState.value.saveData
        val carId = _uiState.value.viewingCarId
        if (carId !in sd.ownedCarIds) return
        val custom = sd.customizations[carId] ?: GameCatalog.defaultCustomizationFor(GameCatalog.carById(carId))
        if (style in custom.unlockedSpoilers) {
            soundEngine.playClick()
            val newCustom = custom.copy(spoilerStyle = style)
            val updated = sd.copy(customizations = sd.customizations + (carId to newCustom))
            persistSave(updated)
            syncWorldCarVisuals(carId, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "${style.title} mounted")
        } else {
            if (sd.coins < style.price) {
                _uiState.value = _uiState.value.copy(garageStatusMessage = "Need ${style.price} coins for ${style.title}")
                return
            }
            val newCustom = custom.copy(spoilerStyle = style, unlockedSpoilers = custom.unlockedSpoilers + style)
            val updated = sd.copy(coins = sd.coins - style.price, customizations = sd.customizations + (carId to newCustom))
            soundEngine.playPurchase()
            persistSave(updated)
            syncWorldCarVisuals(carId, updated)
            _uiState.value = _uiState.value.copy(garageStatusMessage = "Mounted ${style.title}!")
        }
    }

    fun upgradeCar(type: UpgradeType) {
        val sd = _uiState.value.saveData
        val carId = _uiState.value.viewingCarId
        if (carId !in sd.ownedCarIds) return
        val car = GameCatalog.carById(carId)
        val custom = sd.customizations[carId] ?: GameCatalog.defaultCustomizationFor(car)
        val currentLvl = custom.upgrades.levelOf(type)
        if (currentLvl >= type.maxLevel) return
        val cost = GameCatalog.upgradePrice(type, currentLvl, car.price)
        if (sd.coins < cost) {
            _uiState.value = _uiState.value.copy(garageStatusMessage = "Need $cost coins")
            return
        }
        val newCustom = custom.copy(upgrades = custom.upgrades.withLevel(type, currentLvl + 1))
        val updated = sd.copy(coins = sd.coins - cost, customizations = sd.customizations + (carId to newCustom))
        soundEngine.playPurchase()
        vibrate(35L)
        persistSave(updated)
        _uiState.value = _uiState.value.copy(garageStatusMessage = "${type.title} upgraded to Lv ${currentLvl + 1}!")
    }

    fun continueAfterResults() {
        val res = _uiState.value.lastResult
        if (res?.mode == GameMode.CAREER) {
            openMode(GameMode.CAREER)
        } else {
            openMainMenu()
        }
    }

    // --- RaceEventListener (called from GL thread!) ---

    override fun onCoinPickup() {
        soundEngine.playCoin()
        vibrate(20L)
    }

    override fun onOvertake(comboCount: Int) {
        soundEngine.playOvertake()
    }

    override fun onCheckpoint(bonusSec: Float) {
        soundEngine.playCheckpoint()
        vibrate(40L)
    }

    override fun onCollision(severity: Float) {
        soundEngine.playCollision(severity)
        vibrate((45 + severity * 90).toLong())
    }

    override fun onCountdownTick(value: Int) {
        soundEngine.playCountdownBeep(isGo = value == 0)
    }

    override fun onRaceFinished(result: RaceResult) {
        if (result.success) soundEngine.playVictory() else soundEngine.playGameOver()
        world.controls.clear()
        val sd = _uiState.value.saveData
        var newCoins = (sd.coins + result.totalCoinsEarned).coerceAtLeast(0)
        var newXp = sd.xp + result.xpEarned
        var newLevel = sd.level
        var leveledUp: Int? = null
        while (newXp >= GameCatalog.xpRequiredForLevel(newLevel)) {
            newXp -= GameCatalog.xpRequiredForLevel(newLevel)
            newLevel++
            newCoins += 250 // Level-up bonus coins!
            leveledUp = newLevel
        }

        val completed = if (result.success && result.missionId != null) {
            sd.completedMissionIds + result.missionId
        } else {
            sd.completedMissionIds
        }

        var isNewBest = false
        var bestEndlessDist = sd.bestEndlessDistance
        var bestEndlessScore = sd.bestEndlessScore
        val bestTimes = sd.bestTimeTrialSec.toMutableMap()

        when (result.mode) {
            GameMode.ENDLESS -> {
                if (result.distanceMeters > bestEndlessDist) {
                    bestEndlessDist = result.distanceMeters
                    isNewBest = true
                }
                if (result.score > bestEndlessScore) {
                    bestEndlessScore = result.score
                }
            }
            GameMode.TIME_TRIAL -> {
                if (result.success) {
                    val key = result.environment.name
                    val prev = bestTimes[key]
                    if (prev == null || result.elapsedSeconds < prev) {
                        bestTimes[key] = result.elapsedSeconds
                        isNewBest = true
                    }
                }
            }
            else -> {}
        }

        val updatedSave = sd.copy(
            coins = newCoins,
            xp = newXp,
            level = newLevel,
            completedMissionIds = completed,
            bestEndlessDistance = bestEndlessDist,
            bestEndlessScore = bestEndlessScore,
            bestTimeTrialSec = bestTimes,
            totalDistanceMeters = sd.totalDistanceMeters + result.distanceMeters,
            totalRaces = sd.totalRaces + 1
        )
        persistSave(updatedSave)

        _uiState.value = _uiState.value.copy(
            route = ScreenRoute.RESULTS,
            lastResult = result.copy(leveledUpTo = leveledUp, isNewBest = isNewBest)
        )
    }

    // --- Helpers ---

    private fun applySettingsToEngine(settings: GameSettings) {
        soundEngine.sfxVolume = settings.sfxVolume
        soundEngine.musicVolume = settings.musicVolume
        world.graphicsQuality = settings.graphicsQuality
        world.steeringSensitivity = settings.steeringSensitivity
        world.cameraMode = settings.cameraMode
    }

    private fun syncWorldCarVisuals(carId: String, saveData: SaveData) {
        val spec = GameCatalog.carById(carId)
        val custom = saveData.customizations[carId] ?: GameCatalog.defaultCustomizationFor(spec)
        val paint = GameCatalog.paintById(custom.paintId)
        world.carSpec = spec
        world.carPaintRgb = paint.colorRgb
        world.carPaintMetallic = paint.metallic
        world.carWheelStyle = custom.wheelStyle
        world.carSpoilerStyle = custom.spoilerStyle
    }

    private fun persistSave(data: SaveData) {
        saveRepo.save(data)
        _uiState.value = _uiState.value.copy(saveData = data)
    }

    private fun vibrate(ms: Long) {
        if (!_uiState.value.saveData.settings.vibrationEnabled) return
        val v = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    private fun currentEpochDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
}
