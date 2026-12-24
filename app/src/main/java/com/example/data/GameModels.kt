package com.example.data

enum class ScreenRoute {
    MAIN_MENU,
    GARAGE,
    CAREER_SELECT,
    MODE_SETUP,
    PLAYING,
    PAUSED,
    SETTINGS,
    RESULTS
}

enum class GameMode(val title: String, val subtitle: String) {
    CAREER("CAREER", "8 progressive racing missions"),
    FREE_DRIVE("FREE DRIVE", "Open road, traffic & coins"),
    TIME_TRIAL("TIME TRIAL", "Beat the clock through gates"),
    ENDLESS("ENDLESS", "Survive escalating traffic")
}

enum class EnvironmentType(val title: String, val description: String, val roadHalfWidth: Float, val laneCount: Int) {
    CITY("MODERN CITY", "Neon towers & urban avenues", 7.8f, 4),
    HIGHWAY("HIGHWAY", "Wide high-speed expressway", 9.6f, 4),
    MOUNTAIN("MOUNTAIN ROAD", "Alpine curves & pine cliffs", 6.6f, 3)
}

enum class TimeOfDay(val title: String) {
    DAY("DAY"),
    NIGHT("NIGHT")
}

enum class CameraMode(val title: String, val shortLabel: String) {
    CHASE("Chase Camera", "CHASE"),
    CLOSE_REAR("Close Rear", "CLOSE"),
    FIRST_PERSON("First Person", "COCKPIT")
}

enum class GraphicsQuality(val title: String, val drawDistance: Float, val maxParticles: Int, val maxScenery: Int, val maxTraffic: Int) {
    LOW("Low", 155f, 36, 28, 7),
    MEDIUM("Medium", 215f, 70, 42, 10),
    HIGH("High", 285f, 110, 58, 13)
}

enum class WheelStyle(val title: String, val price: Int) {
    STANDARD("OEM Alloy", 0),
    SPLIT_FIVE("Split 5-Spoke", 450),
    DEEP_GOLD("Deep Gold", 950),
    CARBON_AERO("Carbon Aero", 1600)
}

enum class SpoilerStyle(val title: String, val price: Int) {
    NONE("Stock Clean", 0),
    LIP("Ducktail Lip", 350),
    GT_WING("GT Wing", 850),
    CARBON_AERO("Carbon Aero", 1500)
}

enum class UpgradeType(val title: String, val maxLevel: Int = 5) {
    ENGINE("Engine"),
    ACCELERATION("Acceleration"),
    HANDLING("Handling"),
    BRAKING("Braking")
}

enum class MissionTier(val title: String) {
    BEGINNER("BEGINNER"),
    INTERMEDIATE("INTERMEDIATE"),
    ADVANCED("ADVANCED"),
    PROFESSIONAL("PROFESSIONAL")
}

enum class MissionObjectiveType {
    DISTANCE_IN_TIME,
    OVERTAKES_TARGET,
    COINS_AND_DISTANCE,
    HIGH_SPEED_RUN
}

data class PaintOption(
    val id: String,
    val name: String,
    val colorRgb: Int,
    val metallic: Float,
    val price: Int
)

data class CarBodyShape(
    val width: Float,
    val length: Float,
    val bodyHeight: Float,
    val cabinHeight: Float,
    val cabinLength: Float,
    val cabinOffsetZ: Float,
    val hoodSlope: Float,
    val noseTaper: Float,
    val wheelRadius: Float,
    val wheelWidth: Float,
    val groundClearance: Float,
    val hasHoodScoop: Boolean = false,
    val hasTwinStripes: Boolean = false,
    val hasSideVents: Boolean = false,
    val hasDiffuserFins: Boolean = false,
    val hasChromeTrim: Boolean = false
)

data class CarSpec(
    val id: String,
    val name: String,
    val category: String,
    val topSpeedKmh: Float,       // Base top speed in km/h
    val accelRating: Float,       // 0..100 display and physics scalar
    val handlingRating: Float,    // 0..100
    val brakingRating: Float,     // 0..100
    val price: Int,
    val requiredLevel: Int,
    val defaultPaintId: String,
    val bodyShape: CarBodyShape
)

data class CarUpgrades(
    val engine: Int = 1,
    val acceleration: Int = 1,
    val handling: Int = 1,
    val braking: Int = 1
) {
    fun levelOf(type: UpgradeType): Int = when (type) {
        UpgradeType.ENGINE -> engine
        UpgradeType.ACCELERATION -> acceleration
        UpgradeType.HANDLING -> handling
        UpgradeType.BRAKING -> braking
    }

    fun withLevel(type: UpgradeType, newLevel: Int): CarUpgrades {
        val clamped = newLevel.coerceIn(1, type.maxLevel)
        return when (type) {
            UpgradeType.ENGINE -> copy(engine = clamped)
            UpgradeType.ACCELERATION -> copy(acceleration = clamped)
            UpgradeType.HANDLING -> copy(handling = clamped)
            UpgradeType.BRAKING -> copy(braking = clamped)
        }
    }
}

data class CarCustomization(
    val paintId: String,
    val wheelStyle: WheelStyle = WheelStyle.STANDARD,
    val spoilerStyle: SpoilerStyle = SpoilerStyle.NONE,
    val unlockedPaints: Set<String> = emptySet(),
    val unlockedWheels: Set<WheelStyle> = setOf(WheelStyle.STANDARD),
    val unlockedSpoilers: Set<SpoilerStyle> = setOf(SpoilerStyle.NONE),
    val upgrades: CarUpgrades = CarUpgrades()
)

data class CareerMission(
    val id: Int,
    val title: String,
    val tier: MissionTier,
    val environment: EnvironmentType,
    val timeOfDay: TimeOfDay,
    val objectiveType: MissionObjectiveType,
    val targetDistanceMeters: Float,
    val targetTimeSeconds: Float,
    val targetOvertakes: Int = 0,
    val targetCoins: Int = 0,
    val targetSpeedKmh: Float = 0f,
    val trafficDensity: Float,
    val rewardCoins: Int,
    val rewardXp: Int,
    val description: String
)

data class ComputedCarStats(
    val topSpeedKmh: Float,
    val accelRating: Float,
    val handlingRating: Float,
    val brakingRating: Float,
    val maxSpeedMps: Float,
    val accelRate: Float,
    val steeringRate: Float,
    val brakeDecel: Float
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val sfxVolume: Float = 0.8f,
    val musicVolume: Float = 0.45f,
    val steeringSensitivity: Float = 1.0f,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val vibrationEnabled: Boolean = true,
    val preferredTimeOfDay: TimeOfDay = TimeOfDay.NIGHT
)

data class RaceConfig(
    val mode: GameMode,
    val environment: EnvironmentType,
    val timeOfDay: TimeOfDay,
    val mission: CareerMission? = null
)

data class RaceResult(
    val mode: GameMode,
    val environment: EnvironmentType,
    val title: String,
    val success: Boolean,
    val score: Int,
    val distanceMeters: Float,
    val elapsedSeconds: Float,
    val maxSpeedKmh: Float,
    val overtakes: Int,
    val coinsCollected: Int,
    val bonusCoins: Int,
    val totalCoinsEarned: Int,
    val xpEarned: Int,
    val leveledUpTo: Int? = null,
    val isNewBest: Boolean = false,
    val bestRecordLabel: String = "",
    val missionId: Int? = null,
    val summaryMessage: String = ""
)

data class SaveData(
    val version: Int = 1,
    val coins: Int = 850,
    val xp: Int = 0,
    val level: Int = 1,
    val ownedCarIds: Set<String> = setOf("street_sport"),
    val selectedCarId: String = "street_sport",
    val customizations: Map<String, CarCustomization> = emptyMap(),
    val completedMissionIds: Set<Int> = emptySet(),
    val bestTimeTrialSec: Map<String, Float> = emptyMap(),
    val bestEndlessDistance: Float = 0f,
    val bestEndlessScore: Int = 0,
    val totalDistanceMeters: Float = 0f,
    val totalRaces: Int = 0,
    val lastDailyRewardDay: Long = -1L,
    val dailyStreak: Int = 0,
    val settings: GameSettings = GameSettings()
)
