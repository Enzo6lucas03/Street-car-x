package com.example.engine

import com.example.data.CameraMode
import com.example.data.CarSpec
import com.example.data.EnvironmentType
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.GraphicsQuality
import com.example.data.RaceConfig
import com.example.data.RaceResult
import com.example.data.SpoilerStyle
import com.example.data.TimeOfDay
import com.example.data.WheelStyle

enum class SceneMode {
    MENU_SHOWROOM,
    GARAGE_SHOWROOM,
    RACE
}

enum class TrafficType(val halfW: Float, val halfL: Float) {
    SEDAN(0.95f, 2.15f),
    SUV(1.03f, 2.38f),
    TRUCK(1.22f, 3.60f)
}

class TrafficCar(
    var active: Boolean = false,
    var type: TrafficType = TrafficType.SEDAN,
    var lane: Int = 0,
    var lateralOffset: Float = 0f,
    var worldZ: Float = 0f,
    var speedMps: Float = 18f,
    var colorRgb: Int = 0xCCCCCC,
    var overtakenByPlayer: Boolean = false,
    var hitCooldown: Float = 0f,
    var braking: Boolean = false
)

class RoadCoin(
    var active: Boolean = false,
    var lane: Int = 0,
    var lateralOffset: Float = 0f,
    var worldZ: Float = 0f,
    var spin: Float = 0f
)

class Particle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var size: Float = 0.5f,
    var r: Float = 1f,
    var g: Float = 1f,
    var b: Float = 1f,
    var alpha: Float = 0.6f
)

class CheckpointGate(
    var active: Boolean = false,
    var worldZ: Float = 0f,
    var bonusSeconds: Float = 12f
)

class ControlInput {
    @Volatile var steerLeft: Boolean = false
    @Volatile var steerRight: Boolean = false
    @Volatile var throttle: Boolean = false
    @Volatile var brake: Boolean = false
    @Volatile var handbrake: Boolean = false

    fun clear() {
        steerLeft = false
        steerRight = false
        throttle = false
        brake = false
        handbrake = false
    }
}

data class HudSnapshot(
    val speedKmh: Int = 0,
    val gear: Int = 1,
    val rpmNorm: Float = 0f,
    val score: Int = 0,
    val coinsCollected: Int = 0,
    val distanceMeters: Float = 0f,
    val timeRemainingSec: Float? = null,
    val elapsedSec: Float = 0f,
    val overtakes: Int = 0,
    val integrity: Float = 1f,
    val countdownValue: Int = 0,     // 3, 2, 1, 0 = GO
    val showGoFlash: Boolean = false,
    val isDrifting: Boolean = false,
    val isBraking: Boolean = false,
    val objectiveLabel: String = "",
    val objectiveProgress: String = "",
    val eventBanner: String = "",
    val cameraMode: CameraMode = CameraMode.CHASE,
    val maxSpeedNorm: Float = 0f
)

interface RaceEventListener {
    fun onCoinPickup()
    fun onOvertake(comboCount: Int)
    fun onCheckpoint(bonusSec: Float)
    fun onCollision(severity: Float)
    fun onCountdownTick(value: Int)
    fun onRaceFinished(result: RaceResult)
}

/**
 * Shared simulation state owned by PhysicsEngine and read by RacingRenderer on the GL thread.
 */
class RaceWorldState {
    val lock = Any()

    @Volatile var sceneMode: SceneMode = SceneMode.MENU_SHOWROOM
    @Volatile var environment: EnvironmentType = EnvironmentType.CITY
    @Volatile var timeOfDay: TimeOfDay = TimeOfDay.NIGHT
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var steeringSensitivity: Float = 1.0f
    @Volatile var paused: Boolean = false

    // Selected car visuals
    @Volatile var carSpec: CarSpec = GameCatalog.cars.first()
    @Volatile var carPaintRgb: Int = 0xE6283E
    @Volatile var carPaintMetallic: Float = 0.85f
    @Volatile var carWheelStyle: WheelStyle = WheelStyle.STANDARD
    @Volatile var carSpoilerStyle: SpoilerStyle = SpoilerStyle.NONE

    // Garage interactive turntable
    @Volatile var garageYawDeg: Float = -35f
    @Volatile var garageAutoSpin: Boolean = true
    @Volatile var menuOrbitAngle: Float = 0f

    // Player physics state
    var playerLateralOffset: Float = 0f
    var playerZ: Float = 0f
    var playerSpeedMps: Float = 0f
    var playerLateralVel: Float = 0f
    var playerYawRad: Float = 0f
    var playerSlipAngle: Float = 0f
    var playerWheelSpin: Float = 0f
    var playerSteerAngle: Float = 0f
    var playerPitch: Float = 0f
    var playerRoll: Float = 0f
    var playerBumpY: Float = 0f
    var playerBraking: Boolean = false
    var playerDrifting: Boolean = false
    var gear: Int = 1
    var rpmNorm: Float = 0f

    // Race progression
    var activeConfig: RaceConfig? = null
    var elapsedSec: Float = 0f
    var timeRemainingSec: Float = 0f
    var countdownTimer: Float = 0f
    var lastCountdownInt: Int = 4
    var goFlashTimer: Float = 0f
    var raceStarted: Boolean = false
    var raceEnded: Boolean = false
    var distanceMeters: Float = 0f
    var score: Int = 0
    var coinsCollected: Int = 0
    var overtakes: Int = 0
    var maxSpeedKmh: Float = 0f
    var integrity: Float = 1f
    var nextMilestoneMeters: Float = 500f
    var nextCheckpointZ: Float = -360f
    var overtakeCombo: Int = 0
    var overtakeComboTimer: Float = 0f
    var collisionCooldown: Float = 0f
    var cameraShake: Float = 0f
    var eventBanner: String = ""
    var eventBannerTimer: Float = 0f

    // Object pools
    val trafficPool: Array<TrafficCar> = Array(14) { TrafficCar() }
    val coinPool: Array<RoadCoin> = Array(20) { RoadCoin() }
    val particlePool: Array<Particle> = Array(112) { Particle() }
    val checkpointGate: CheckpointGate = CheckpointGate()
    val controls: ControlInput = ControlInput()
}
