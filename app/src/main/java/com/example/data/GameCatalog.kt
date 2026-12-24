package com.example.data

object GameCatalog {

    val paints: List<PaintOption> = listOf(
        PaintOption("crimson_fury", "Crimson Fury", 0xE6283E, 0.85f, 0),
        PaintOption("arctic_white", "Arctic White", 0xEEF2F7, 0.55f, 0),
        PaintOption("obsidian_black", "Obsidian", 0x1A1E28, 0.90f, 150),
        PaintOption("cobalt_pulse", "Cobalt Pulse", 0x1E6FFF, 0.88f, 200),
        PaintOption("cyber_cyan", "Cyber Cyan", 0x00D8FF, 0.92f, 280),
        PaintOption("solar_amber", "Solar Amber", 0xFF9F1C, 0.86f, 280),
        PaintOption("emerald_gt", "Emerald GT", 0x00B87C, 0.85f, 320),
        PaintOption("amethyst_velvet", "Amethyst", 0x9B4DFF, 0.90f, 400),
        PaintOption("titanium_silver", "Titanium", 0x9AA6B8, 0.95f, 350),
        PaintOption("rose_gold", "Sunset Gold", 0xE5A852, 0.96f, 550)
    )

    val cars: List<CarSpec> = listOf(
        CarSpec(
            id = "street_sport",
            name = "Apex RS",
            category = "Street Sport",
            topSpeedKmh = 218f,
            accelRating = 62f,
            handlingRating = 72f,
            brakingRating = 68f,
            price = 0,
            requiredLevel = 1,
            defaultPaintId = "crimson_fury",
            bodyShape = CarBodyShape(
                width = 1.92f, length = 4.35f, bodyHeight = 0.54f,
                cabinHeight = 0.44f, cabinLength = 2.05f, cabinOffsetZ = 0.15f,
                hoodSlope = 0.18f, noseTaper = 0.14f, wheelRadius = 0.34f,
                wheelWidth = 0.28f, groundClearance = 0.20f, hasSideVents = true
            )
        ),
        CarSpec(
            id = "muscle_gt",
            name = "Viperon GT",
            category = "Muscle GT",
            topSpeedKmh = 242f,
            accelRating = 74f,
            handlingRating = 60f,
            brakingRating = 65f,
            price = 1800,
            requiredLevel = 2,
            defaultPaintId = "solar_amber",
            bodyShape = CarBodyShape(
                width = 2.04f, length = 4.62f, bodyHeight = 0.58f,
                cabinHeight = 0.42f, cabinLength = 1.85f, cabinOffsetZ = 0.42f,
                hoodSlope = 0.10f, noseTaper = 0.08f, wheelRadius = 0.36f,
                wheelWidth = 0.32f, groundClearance = 0.22f,
                hasHoodScoop = true, hasTwinStripes = true
            )
        ),
        CarSpec(
            id = "luxury_sedan",
            name = "Monarch S8",
            category = "Luxury Sedan",
            topSpeedKmh = 236f,
            accelRating = 68f,
            handlingRating = 78f,
            brakingRating = 82f,
            price = 2600,
            requiredLevel = 2,
            defaultPaintId = "titanium_silver",
            bodyShape = CarBodyShape(
                width = 1.98f, length = 4.92f, bodyHeight = 0.58f,
                cabinHeight = 0.46f, cabinLength = 2.60f, cabinOffsetZ = 0.12f,
                hoodSlope = 0.12f, noseTaper = 0.10f, wheelRadius = 0.35f,
                wheelWidth = 0.27f, groundClearance = 0.23f, hasChromeTrim = true
            )
        ),
        CarSpec(
            id = "racing_coupe",
            name = "Stradale R",
            category = "Racing Coupe",
            topSpeedKmh = 268f,
            accelRating = 80f,
            handlingRating = 86f,
            brakingRating = 84f,
            price = 4200,
            requiredLevel = 3,
            defaultPaintId = "cobalt_pulse",
            bodyShape = CarBodyShape(
                width = 2.06f, length = 4.48f, bodyHeight = 0.48f,
                cabinHeight = 0.40f, cabinLength = 1.92f, cabinOffsetZ = 0.16f,
                hoodSlope = 0.22f, noseTaper = 0.18f, wheelRadius = 0.34f,
                wheelWidth = 0.32f, groundClearance = 0.17f,
                hasSideVents = true, hasDiffuserFins = true
            )
        ),
        CarSpec(
            id = "supercar",
            name = "Valkyrie V10",
            category = "Supercar",
            topSpeedKmh = 296f,
            accelRating = 89f,
            handlingRating = 90f,
            brakingRating = 88f,
            price = 6800,
            requiredLevel = 4,
            defaultPaintId = "cyber_cyan",
            bodyShape = CarBodyShape(
                width = 2.12f, length = 4.54f, bodyHeight = 0.43f,
                cabinHeight = 0.38f, cabinLength = 1.88f, cabinOffsetZ = -0.05f,
                hoodSlope = 0.28f, noseTaper = 0.24f, wheelRadius = 0.35f,
                wheelWidth = 0.34f, groundClearance = 0.15f,
                hasSideVents = true, hasDiffuserFins = true
            )
        ),
        CarSpec(
            id = "hypercar",
            name = "Solstice X1",
            category = "Hypercar",
            topSpeedKmh = 335f,
            accelRating = 96f,
            handlingRating = 94f,
            brakingRating = 95f,
            price = 11500,
            requiredLevel = 6,
            defaultPaintId = "emerald_gt",
            bodyShape = CarBodyShape(
                width = 2.16f, length = 4.68f, bodyHeight = 0.40f,
                cabinHeight = 0.36f, cabinLength = 1.96f, cabinOffsetZ = -0.10f,
                hoodSlope = 0.32f, noseTaper = 0.28f, wheelRadius = 0.35f,
                wheelWidth = 0.35f, groundClearance = 0.14f,
                hasTwinStripes = true, hasSideVents = true, hasDiffuserFins = true
            )
        )
    )

    val careerMissions: List<CareerMission> = listOf(
        CareerMission(
            id = 1,
            title = "Midnight Warmup",
            tier = MissionTier.BEGINNER,
            environment = EnvironmentType.CITY,
            timeOfDay = TimeOfDay.NIGHT,
            objectiveType = MissionObjectiveType.DISTANCE_IN_TIME,
            targetDistanceMeters = 1000f,
            targetTimeSeconds = 36f,
            trafficDensity = 0.38f,
            rewardCoins = 420,
            rewardXp = 180,
            description = "Cover 1,000 m through neon city streets before time expires."
        ),
        CareerMission(
            id = 2,
            title = "Clean Overtake",
            tier = MissionTier.BEGINNER,
            environment = EnvironmentType.HIGHWAY,
            timeOfDay = TimeOfDay.DAY,
            objectiveType = MissionObjectiveType.OVERTAKES_TARGET,
            targetDistanceMeters = 1400f,
            targetTimeSeconds = 52f,
            targetOvertakes = 6,
            trafficDensity = 0.50f,
            rewardCoins = 550,
            rewardXp = 220,
            description = "Pass 6 vehicles closely within 1,400 m on the sunlit highway."
        ),
        CareerMission(
            id = 3,
            title = "Alpine Run",
            tier = MissionTier.INTERMEDIATE,
            environment = EnvironmentType.MOUNTAIN,
            timeOfDay = TimeOfDay.DAY,
            objectiveType = MissionObjectiveType.DISTANCE_IN_TIME,
            targetDistanceMeters = 1450f,
            targetTimeSeconds = 42f,
            trafficDensity = 0.45f,
            rewardCoins = 750,
            rewardXp = 300,
            description = "Carve 1,450 m along winding mountain roads under 42 seconds."
        ),
        CareerMission(
            id = 4,
            title = "Coin Rush",
            tier = MissionTier.INTERMEDIATE,
            environment = EnvironmentType.CITY,
            timeOfDay = TimeOfDay.DAY,
            objectiveType = MissionObjectiveType.COINS_AND_DISTANCE,
            targetDistanceMeters = 1600f,
            targetTimeSeconds = 55f,
            targetCoins = 10,
            trafficDensity = 0.55f,
            rewardCoins = 900,
            rewardXp = 340,
            description = "Grab 10 road coins while completing a 1,600 m city sprint."
        ),
        CareerMission(
            id = 5,
            title = "Redline Express",
            tier = MissionTier.ADVANCED,
            environment = EnvironmentType.HIGHWAY,
            timeOfDay = TimeOfDay.NIGHT,
            objectiveType = MissionObjectiveType.HIGH_SPEED_RUN,
            targetDistanceMeters = 1800f,
            targetTimeSeconds = 44f,
            targetSpeedKmh = 215f,
            trafficDensity = 0.65f,
            rewardCoins = 1200,
            rewardXp = 440,
            description = "Hit 215 km/h and finish 1,800 m on the midnight expressway."
        ),
        CareerMission(
            id = 6,
            title = "Canyon Phantom",
            tier = MissionTier.ADVANCED,
            environment = EnvironmentType.MOUNTAIN,
            timeOfDay = TimeOfDay.NIGHT,
            objectiveType = MissionObjectiveType.OVERTAKES_TARGET,
            targetDistanceMeters = 2000f,
            targetTimeSeconds = 58f,
            targetOvertakes = 10,
            trafficDensity = 0.66f,
            rewardCoins = 1450,
            rewardXp = 520,
            description = "Weave past 10 cars at night across the twisting ridge."
        ),
        CareerMission(
            id = 7,
            title = "Metro Grand Prix",
            tier = MissionTier.PROFESSIONAL,
            environment = EnvironmentType.CITY,
            timeOfDay = TimeOfDay.NIGHT,
            objectiveType = MissionObjectiveType.DISTANCE_IN_TIME,
            targetDistanceMeters = 2500f,
            targetTimeSeconds = 50f,
            trafficDensity = 0.78f,
            rewardCoins = 2100,
            rewardXp = 680,
            description = "Blaze 2,500 m through heavy downtown traffic in 50 seconds."
        ),
        CareerMission(
            id = 8,
            title = "Apex Legend",
            tier = MissionTier.PROFESSIONAL,
            environment = EnvironmentType.HIGHWAY,
            timeOfDay = TimeOfDay.DAY,
            objectiveType = MissionObjectiveType.OVERTAKES_TARGET,
            targetDistanceMeters = 3000f,
            targetTimeSeconds = 66f,
            targetOvertakes = 16,
            trafficDensity = 0.85f,
            rewardCoins = 3200,
            rewardXp = 950,
            description = "The ultimate sprint: overtake 16 vehicles over 3,000 m."
        )
    )

    fun carById(id: String): CarSpec = cars.find { it.id == id } ?: cars.first()

    fun paintById(id: String): PaintOption = paints.find { it.id == id } ?: paints.first()

    fun defaultCustomizationFor(car: CarSpec): CarCustomization = CarCustomization(
        paintId = car.defaultPaintId,
        wheelStyle = WheelStyle.STANDARD,
        spoilerStyle = SpoilerStyle.NONE,
        unlockedPaints = setOf(car.defaultPaintId, "crimson_fury", "arctic_white"),
        unlockedWheels = setOf(WheelStyle.STANDARD),
        unlockedSpoilers = setOf(SpoilerStyle.NONE),
        upgrades = CarUpgrades()
    )

    fun upgradePrice(type: UpgradeType, currentLevel: Int, carBasePrice: Int): Int {
        if (currentLevel >= type.maxLevel) return 0
        val carFactor = 1f + (carBasePrice / 6000f)
        val base = when (type) {
            UpgradeType.ENGINE -> 300
            UpgradeType.ACCELERATION -> 260
            UpgradeType.HANDLING -> 240
            UpgradeType.BRAKING -> 220
        }
        return (base * currentLevel * carFactor).toInt()
    }

    fun computeStats(car: CarSpec, customization: CarCustomization): ComputedCarStats {
        val u = customization.upgrades
        val aeroBonus = when (customization.spoilerStyle) {
            SpoilerStyle.NONE -> 0f
            SpoilerStyle.LIP -> 1.5f
            SpoilerStyle.GT_WING -> 3.5f
            SpoilerStyle.CARBON_AERO -> 5.5f
        }
        val wheelGripBonus = when (customization.wheelStyle) {
            WheelStyle.STANDARD -> 0f
            WheelStyle.SPLIT_FIVE -> 1.5f
            WheelStyle.DEEP_GOLD -> 2.5f
            WheelStyle.CARBON_AERO -> 4.0f
        }
        val topSpeedKmh = car.topSpeedKmh + (u.engine - 1) * 14f
        val accelRating = (car.accelRating + (u.acceleration - 1) * 6.5f).coerceAtMost(100f)
        val handlingRating = (car.handlingRating + (u.handling - 1) * 6f + aeroBonus + wheelGripBonus).coerceAtMost(100f)
        val brakingRating = (car.brakingRating + (u.braking - 1) * 6.5f).coerceAtMost(100f)

        val maxSpeedMps = topSpeedKmh / 3.6f
        val accelRate = 10.5f + (accelRating / 100f) * 16.5f
        val steeringRate = 1.65f + (handlingRating / 100f) * 1.15f
        val brakeDecel = 22f + (brakingRating / 100f) * 24f

        return ComputedCarStats(
            topSpeedKmh = topSpeedKmh,
            accelRating = accelRating,
            handlingRating = handlingRating,
            brakingRating = brakingRating,
            maxSpeedMps = maxSpeedMps,
            accelRate = accelRate,
            steeringRate = steeringRate,
            brakeDecel = brakeDecel
        )
    }

    fun xpRequiredForLevel(level: Int): Int = 350 + (level - 1) * 220

    fun dailyRewardCoins(streak: Int): Int = 250 + (streak.coerceAtMost(6)) * 75
}
