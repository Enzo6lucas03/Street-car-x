package com.example.engine

import com.example.data.EnvironmentType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Object-pooled traffic AI supporting lane keeping, headway spacing, progressive density,
 * non-overlapping spawns, and overtake detection.
 */
class TrafficManager {

    private var spawnAccumulator = 0f
    private var coinSpawnTimer = 0f

    private val trafficPalette = intArrayOf(
        0xD9DDE5, 0x3D5A80, 0x2F3640, 0xC44536,
        0x5C80BC, 0xE09F3E, 0x4A7C59, 0x8D99AE, 0x9E2A2B
    )

    fun reset(world: RaceWorldState) {
        spawnAccumulator = 0f
        coinSpawnTimer = 0f
        for (car in world.trafficPool) car.active = false
        for (coin in world.coinPool) coin.active = false
        // Seed initial visible traffic ahead so the road feels alive immediately
        val env = world.environment
        val initialZ = listOf(-46f, -78f, -112f, -148f, -184f)
        initialZ.forEachIndexed { idx, z ->
            val lane = idx % env.laneCount
            spawnTrafficAt(world, lane, z, env)
        }
        // Seed an inviting line of coins
        spawnCoinLine(world, env, world.playerZ - 48f, 4)
    }

    fun update(world: RaceWorldState, dt: Float, density: Float) {
        val env = world.environment
        val maxTraffic = world.graphicsQuality.maxTraffic
        val playerZ = world.playerZ
        val laneCount = env.laneCount

        // Update active traffic vehicles
        for (i in world.trafficPool.indices) {
            val car = world.trafficPool[i]
            if (!car.active) continue
            if (car.hitCooldown > 0f) car.hitCooldown = (car.hitCooldown - dt).coerceAtLeast(0f)

            // Look ahead in the same lane to maintain safe headway spacing
            var targetSpeed = car.speedMps
            var brake = false
            for (j in world.trafficPool.indices) {
                if (i == j) continue
                val other = world.trafficPool[j]
                if (!other.active || other.lane != car.lane) continue
                val dz = car.worldZ - other.worldZ // Positive when other is ahead (-Z)
                if (dz in 1f..22f && other.speedMps < targetSpeed) {
                    targetSpeed = other.speedMps * 0.94f
                    brake = true
                }
            }
            car.braking = brake
            val effectiveSpeed = if (brake) targetSpeed else car.speedMps
            car.worldZ -= effectiveSpeed * dt
            car.lateralOffset = damp(car.lateralOffset, RoadMath.laneOffsetX(car.lane, env), 4.5f, dt)

            // Recycle cars left far behind the player
            if (car.worldZ > playerZ + 28f || car.worldZ < playerZ - 340f) {
                car.active = false
            }
        }

        // Dynamic spawning ahead of player
        val activeCount = world.trafficPool.count { it.active }
        val targetCount = (3 + (maxTraffic - 3) * density.coerceIn(0.1f, 1.0f)).toInt()
        spawnAccumulator += dt
        val spawnInterval = (1.35f - density * 0.85f).coerceIn(0.32f, 1.4f)
        if (spawnAccumulator >= spawnInterval && activeCount < targetCount) {
            spawnAccumulator = 0f
            val lane = Random.nextInt(laneCount)
            val spawnZ = playerZ - (165f + Random.nextFloat() * 70f)
            if (isLaneClear(world, lane, spawnZ, minGap = 24f)) {
                spawnTrafficAt(world, lane, spawnZ, env)
            }
        }

        // Coin spinning & recycling + spawning lines
        coinSpawnTimer += dt
        if (coinSpawnTimer > 2.2f) {
            coinSpawnTimer = 0f
            val activeCoins = world.coinPool.count { it.active }
            if (activeCoins < 12) {
                val baseZ = playerZ - (125f + Random.nextFloat() * 65f)
                spawnCoinLine(world, env, baseZ, Random.nextInt(3, 6))
            }
        }

        for (coin in world.coinPool) {
            if (!coin.active) continue
            coin.spin += dt * 3.8f
            if (coin.worldZ > playerZ + 14f) {
                coin.active = false
            }
        }
    }

    private fun isLaneClear(world: RaceWorldState, lane: Int, z: Float, minGap: Float): Boolean {
        for (car in world.trafficPool) {
            if (!car.active || car.lane != lane) continue
            if (abs(car.worldZ - z) < minGap) return false
        }
        return true
    }

    private fun spawnTrafficAt(world: RaceWorldState, lane: Int, z: Float, env: EnvironmentType) {
        val slot = world.trafficPool.firstOrNull { !it.active } ?: return
        val roll = Random.nextFloat()
        val type = when {
            env == EnvironmentType.MOUNTAIN && roll > 0.72f -> TrafficType.SUV
            roll < 0.56f -> TrafficType.SEDAN
            roll < 0.84f -> TrafficType.SUV
            else -> TrafficType.TRUCK
        }
        val baseSpeed = when (type) {
            TrafficType.SEDAN -> 17f + Random.nextFloat() * 9f
            TrafficType.SUV -> 15.5f + Random.nextFloat() * 8f
            TrafficType.TRUCK -> 12f + Random.nextFloat() * 5.5f
        }
        // Slight lane speed differentiation (inner lanes faster)
        val laneBonus = (lane.toFloat() / (env.laneCount - 1).coerceAtLeast(1)) * 4f
        slot.active = true
        slot.type = type
        slot.lane = lane
        slot.lateralOffset = RoadMath.laneOffsetX(lane, env)
        slot.worldZ = z
        slot.speedMps = baseSpeed + laneBonus
        slot.colorRgb = trafficPalette[Random.nextInt(trafficPalette.size)]
        slot.overtakenByPlayer = false
        slot.hitCooldown = 0f
        slot.braking = false
    }

    private fun spawnCoinLine(world: RaceWorldState, env: EnvironmentType, startZ: Float, count: Int) {
        val lane = Random.nextInt(env.laneCount)
        val offset = RoadMath.laneOffsetX(lane, env)
        var spawned = 0
        for (i in 0 until count) {
            val slot = world.coinPool.firstOrNull { !it.active } ?: break
            slot.active = true
            slot.lane = lane
            slot.lateralOffset = offset
            slot.worldZ = startZ - i * 8.5f
            slot.spin = i * 0.5f
            spawned++
        }
        if (spawned == 0) return
    }
}
