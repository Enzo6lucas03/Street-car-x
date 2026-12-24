package com.example

import com.example.data.EnvironmentType
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.RaceConfig
import com.example.data.RaceResult
import com.example.data.SpoilerStyle
import com.example.data.TimeOfDay
import com.example.data.UpgradeType
import com.example.data.WheelStyle
import com.example.engine.PhysicsEngine
import com.example.engine.RaceEventListener
import com.example.engine.RaceWorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreetRacingUnitTest {

    @Test
    fun catalogContainsRequiredVehiclesPaintsAndMissions() {
        assertTrue(GameCatalog.cars.size >= 6)
        assertTrue(GameCatalog.paints.size >= 10)
        assertTrue(GameCatalog.careerMissions.size >= 8)
        assertEquals(4, WheelStyle.entries.size)
        assertEquals(4, SpoilerStyle.entries.size)
        assertEquals(4, UpgradeType.entries.size)
    }

    @Test
    fun upgradesMeasurablyImproveVehiclePerformance() {
        val car = GameCatalog.cars.first()
        val baseCustom = GameCatalog.defaultCustomizationFor(car)
        val upgradedCustom = baseCustom.copy(
            upgrades = baseCustom.upgrades
                .withLevel(UpgradeType.ENGINE, 5)
                .withLevel(UpgradeType.ACCELERATION, 5)
                .withLevel(UpgradeType.HANDLING, 5)
                .withLevel(UpgradeType.BRAKING, 5),
            spoilerStyle = SpoilerStyle.CARBON_AERO,
            wheelStyle = WheelStyle.CARBON_AERO
        )
        val base = GameCatalog.computeStats(car, baseCustom)
        val up = GameCatalog.computeStats(car, upgradedCustom)

        assertTrue(up.topSpeedKmh > base.topSpeedKmh)
        assertTrue(up.maxSpeedMps > base.maxSpeedMps)
        assertTrue(up.accelRate > base.accelRate)
        assertTrue(up.steeringRate > base.steeringRate)
        assertTrue(up.brakeDecel > base.brakeDecel)
    }

    @Test
    fun throttleAcceleratesBrakeSlowsAndSteeringMovesCar() {
        val world = RaceWorldState()
        val physics = PhysicsEngine()
        val car = GameCatalog.cars.first()
        val stats = GameCatalog.computeStats(car, GameCatalog.defaultCustomizationFor(car))
        physics.startRace(world, RaceConfig(GameMode.FREE_DRIVE, EnvironmentType.CITY, TimeOfDay.NIGHT), stats)

        val startX = world.playerLateralOffset
        world.controls.throttle = true
        repeat(90) { physics.step(world, 0.016f) }
        val peakSpeed = world.playerSpeedMps
        assertTrue("Expected car to accelerate above 12 m/s, got $peakSpeed", peakSpeed > 12f)
        assertTrue(world.distanceMeters > 5f)

        world.controls.steerRight = true
        repeat(45) { physics.step(world, 0.016f) }
        assertTrue("Expected right steering to move offset right", world.playerLateralOffset > startX)

        world.controls.steerRight = false
        world.controls.throttle = false
        world.controls.brake = true
        repeat(60) { physics.step(world, 0.016f) }
        assertTrue("Expected braking to reduce speed", world.playerSpeedMps < peakSpeed)
    }

    @Test
    fun coinPickupAndCheckpointGateRewardProgress() {
        val world = RaceWorldState()
        val physics = PhysicsEngine()
        var coinPicked = false
        var checkpointHit = false
        physics.listener = object : RaceEventListener {
            override fun onCoinPickup() { coinPicked = true }
            override fun onOvertake(comboCount: Int) {}
            override fun onCheckpoint(bonusSec: Float) { checkpointHit = true }
            override fun onCollision(severity: Float) {}
            override fun onCountdownTick(value: Int) {}
            override fun onRaceFinished(result: RaceResult) {}
        }
        val car = GameCatalog.cars.first()
        val stats = GameCatalog.computeStats(car, GameCatalog.defaultCustomizationFor(car))
        physics.startRace(world, RaceConfig(GameMode.TIME_TRIAL, EnvironmentType.HIGHWAY, TimeOfDay.DAY), stats)
        world.raceStarted = true

        // Place a coin directly ahead
        val coin = world.coinPool[0]
        coin.active = true
        coin.lateralOffset = world.playerLateralOffset
        coin.worldZ = world.playerZ - 1f
        physics.step(world, 0.016f)
        assertTrue("Coin pickup should trigger", coinPicked)
        assertEquals(1, world.coinsCollected)

        // Place checkpoint gate directly at player
        val prevTime = world.timeRemainingSec
        world.checkpointGate.active = true
        world.checkpointGate.worldZ = world.playerZ + 0.5f
        physics.step(world, 0.016f)
        assertTrue("Checkpoint should trigger", checkpointHit)
        assertTrue("Checkpoint should grant bonus time", world.timeRemainingSec > prevTime)
    }

    @Test
    fun careerMissionCompletionFiresResult() {
        val world = RaceWorldState()
        val physics = PhysicsEngine()
        var finishedResult: RaceResult? = null
        physics.listener = object : RaceEventListener {
            override fun onCoinPickup() {}
            override fun onOvertake(comboCount: Int) {}
            override fun onCheckpoint(bonusSec: Float) {}
            override fun onCollision(severity: Float) {}
            override fun onCountdownTick(value: Int) {}
            override fun onRaceFinished(result: RaceResult) { finishedResult = result }
        }
        val mission = GameCatalog.careerMissions.first()
        val car = GameCatalog.cars.first()
        val stats = GameCatalog.computeStats(car, GameCatalog.defaultCustomizationFor(car))
        physics.startRace(world, RaceConfig(GameMode.CAREER, mission.environment, mission.timeOfDay, mission), stats)
        world.raceStarted = true
        world.distanceMeters = mission.targetDistanceMeters + 10f
        physics.step(world, 0.016f)

        assertNotNull(finishedResult)
        assertTrue(finishedResult!!.success)
        assertTrue(finishedResult!!.totalCoinsEarned >= mission.rewardCoins)
    }
}
