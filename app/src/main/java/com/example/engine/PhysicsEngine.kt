package com.example.engine

import com.example.data.ComputedCarStats
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.MissionObjectiveType
import com.example.data.RaceConfig
import com.example.data.RaceResult
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Delta-time racing physics engine driving acceleration curves, automatic gear shifts,
 * speed-dependent steering, drifting, suspension pitch/roll, collisions, particles,
 * coins, checkpoints, and all 4 game mode win/loss rules.
 */
class PhysicsEngine(
    private val trafficManager: TrafficManager = TrafficManager()
) {
    var listener: RaceEventListener? = null
    private var currentStats: ComputedCarStats =
        GameCatalog.computeStats(GameCatalog.cars.first(), GameCatalog.defaultCustomizationFor(GameCatalog.cars.first()))

    private var driftSmokeAccum = 0f

    fun startRace(world: RaceWorldState, config: RaceConfig, stats: ComputedCarStats) {
        synchronized(world.lock) {
            currentStats = stats
            world.activeConfig = config
            world.environment = config.environment
            world.timeOfDay = config.timeOfDay
            world.sceneMode = SceneMode.RACE
            world.paused = false

            world.playerLateralOffset = RoadMath.laneOffsetX(config.environment.laneCount / 2, config.environment)
            world.playerZ = 0f
            world.playerSpeedMps = 0f
            world.playerLateralVel = 0f
            world.playerYawRad = 0f
            world.playerSlipAngle = 0f
            world.playerWheelSpin = 0f
            world.playerSteerAngle = 0f
            world.playerPitch = 0f
            world.playerRoll = 0f
            world.playerBumpY = 0f
            world.playerBraking = false
            world.playerDrifting = false
            world.gear = 1
            world.rpmNorm = 0.14f

            world.elapsedSec = 0f
            world.timeRemainingSec = when (config.mode) {
                GameMode.CAREER -> config.mission?.targetTimeSeconds ?: 45f
                GameMode.TIME_TRIAL -> 34f
                GameMode.FREE_DRIVE -> 0f
                GameMode.ENDLESS -> 0f
            }
            world.countdownTimer = if (config.mode == GameMode.FREE_DRIVE) 0f else 3.2f
            world.lastCountdownInt = 4
            world.goFlashTimer = 0f
            world.raceStarted = config.mode == GameMode.FREE_DRIVE
            world.raceEnded = false
            world.distanceMeters = 0f
            world.score = 0
            world.coinsCollected = 0
            world.overtakes = 0
            world.maxSpeedKmh = 0f
            world.integrity = 1f
            world.nextMilestoneMeters = 500f
            world.overtakeCombo = 0
            world.overtakeComboTimer = 0f
            world.collisionCooldown = 0f
            world.cameraShake = 0f
            world.eventBanner = ""
            world.eventBannerTimer = 0f
            world.controls.clear()

            for (p in world.particlePool) p.active = false
            if (config.mode == GameMode.TIME_TRIAL) {
                world.nextCheckpointZ = -420f
                world.checkpointGate.active = true
                world.checkpointGate.worldZ = world.nextCheckpointZ
                world.checkpointGate.bonusSeconds = 18f
            } else {
                world.checkpointGate.active = false
            }
            trafficManager.reset(world)
        }
    }

    fun step(world: RaceWorldState, rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(world.lock) {
            when (world.sceneMode) {
                SceneMode.MENU_SHOWROOM -> {
                    world.menuOrbitAngle += dt * 16f
                    world.playerWheelSpin += dt * 1.4f
                    return
                }
                SceneMode.GARAGE_SHOWROOM -> {
                    if (world.garageAutoSpin) {
                        world.garageYawDeg += dt * 22f
                    }
                    return
                }
                SceneMode.RACE -> {
                    if (world.paused || world.raceEnded) return
                    stepRace(world, dt)
                }
            }
        }
    }

    private fun stepRace(world: RaceWorldState, dt: Float) {
        val config = world.activeConfig ?: return
        val env = world.environment

        if (world.eventBannerTimer > 0f) {
            world.eventBannerTimer = (world.eventBannerTimer - dt).coerceAtLeast(0f)
            if (world.eventBannerTimer == 0f) world.eventBanner = ""
        }
        if (world.goFlashTimer > 0f) world.goFlashTimer = (world.goFlashTimer - dt).coerceAtLeast(0f)
        if (world.collisionCooldown > 0f) world.collisionCooldown = (world.collisionCooldown - dt).coerceAtLeast(0f)
        if (world.overtakeComboTimer > 0f) {
            world.overtakeComboTimer = (world.overtakeComboTimer - dt).coerceAtLeast(0f)
            if (world.overtakeComboTimer == 0f) world.overtakeCombo = 0
        }
        world.cameraShake = damp(world.cameraShake, 0f, 7f, dt)

        // Pre-race countdown
        if (!world.raceStarted) {
            world.countdownTimer -= dt
            val countInt = kotlin.math.ceil(world.countdownTimer).toInt().coerceAtLeast(0)
            if (countInt in 1..3 && countInt < world.lastCountdownInt) {
                world.lastCountdownInt = countInt
                listener?.onCountdownTick(countInt)
            }
            if (world.countdownTimer <= 0f) {
                world.raceStarted = true
                world.goFlashTimer = 1.0f
                listener?.onCountdownTick(0)
            }
            // Idle engine rev if player holds throttle during countdown
            world.rpmNorm = damp(world.rpmNorm, if (world.controls.throttle) 0.72f else 0.16f, 8f, dt)
            trafficManager.update(world, dt * 0.45f, 0.25f)
            return
        }

        world.elapsedSec += dt

        // Read multi-touch / keyboard input
        val accelIn = if (world.controls.throttle) 1f else 0f
        val brakeIn = if (world.controls.brake) 1f else 0f
        val handbrake = world.controls.handbrake
        val steerIn = (if (world.controls.steerRight) 1f else 0f) - (if (world.controls.steerLeft) 1f else 0f)

        val stats = currentStats
        val endlessBoost = if (config.mode == GameMode.ENDLESS) (world.distanceMeters / 6500f).coerceAtMost(0.28f) else 0f
        val maxSpeed = stats.maxSpeedMps * (1f + endlessBoost)

        // Forward speed & acceleration curve
        val prevSpeed = world.playerSpeedMps
        var speed = prevSpeed
        if (accelIn > 0f && brakeIn == 0f) {
            val speedRatio = (speed / maxSpeed).coerceIn(0f, 1.2f)
            val curveFactor = (1.12f - speedRatio * 0.78f).coerceAtLeast(0.22f)
            speed += stats.accelRate * curveFactor * accelIn * dt
        } else if (brakeIn > 0f) {
            if (speed > 0.6f) {
                speed -= stats.brakeDecel * brakeIn * dt
            } else {
                // Reverse gear
                speed -= 12f * brakeIn * dt
            }
        } else {
            // Natural rolling resistance + aero drag
            val drag = 3.2f + (speed * speed) * 0.0028f
            if (speed > 0f) speed = (speed - drag * dt).coerceAtLeast(0f)
            else if (speed < 0f) speed = (speed + 6f * dt).coerceAtMost(0f)
        }

        // Handbrake slows slightly and unlocks drift slip
        if (handbrake && speed > 4f) {
            speed -= 14.5f * dt
        }

        // Shoulder / off-road friction
        val roadLimit = env.roadHalfWidth - 1.15f
        val offRoad = abs(world.playerLateralOffset) > roadLimit
        if (offRoad && speed > 18f) {
            speed -= 11f * dt
        }
        speed = speed.coerceIn(-14f, maxSpeed)
        world.playerSpeedMps = speed

        // Compute automatic 6-speed transmission + RPM
        val speedKmh = abs(speed) * 3.6f
        if (speedKmh > world.maxSpeedKmh) world.maxSpeedKmh = speedKmh
        val maxKmh = maxSpeed * 3.6f
        val gearFloat = (speedKmh / (maxKmh / 6f)).coerceIn(0f, 5.99f)
        world.gear = (gearFloat.toInt() + 1).coerceIn(1, 6)
        val gearFrac = gearFloat - gearFloat.toInt()
        val targetRpm = (0.18f + gearFrac * 0.76f + accelIn * 0.08f).coerceIn(0.14f, 1.0f)
        world.rpmNorm = damp(world.rpmNorm, targetRpm, 9f, dt)

        // Speed-dependent steering & drift slip angle physics
        val speedFactor = (abs(speed) / 22f).coerceIn(0.18f, 1.0f)
        val dirSign = if (speed >= -0.1f) 1f else -1f
        val drifting = handbrake && abs(speed) > 10f && abs(steerIn) > 0.05f
        world.playerDrifting = drifting
        world.playerBraking = brakeIn > 0f && speed > 0.5f

        val sens = world.steeringSensitivity.coerceIn(0.6f, 1.5f)
        val lateralTargetVel = steerIn * dirSign * stats.steeringRate * sens * 6.4f * speedFactor *
            (if (drifting) 1.32f else 1.0f)
        val gripLambda = if (drifting) 3.4f else 8.8f
        world.playerLateralVel = damp(world.playerLateralVel, lateralTargetVel, gripLambda, dt)
        world.playerLateralOffset += world.playerLateralVel * dt

        // Guardrail containment & soft spark bounce
        val hardWall = env.roadHalfWidth - 0.85f
        if (world.playerLateralOffset > hardWall) {
            world.playerLateralOffset = hardWall
            if (world.playerLateralVel > 2.5f) {
                emitSparks(world, hardWall + 0.5f, world.playerZ, 6)
                world.cameraShake = 0.25f
                listener?.onCollision(0.28f)
            }
            world.playerLateralVel = -world.playerLateralVel * 0.35f
            world.playerSpeedMps *= 0.96f
        } else if (world.playerLateralOffset < -hardWall) {
            world.playerLateralOffset = -hardWall
            if (world.playerLateralVel < -2.5f) {
                emitSparks(world, -hardWall - 0.5f, world.playerZ, 6)
                world.cameraShake = 0.25f
                listener?.onCollision(0.28f)
            }
            world.playerLateralVel = -world.playerLateralVel * 0.35f
            world.playerSpeedMps *= 0.96f
        }

        // Visual body dynamics (wheel spin, steering angle, yaw/slip, suspension pitch/roll)
        world.playerZ -= speed * dt
        if (speed > 0f) {
            world.distanceMeters += speed * dt
            world.score += (speed * dt * (1.2f + if (drifting) 0.9f else 0f)).toInt()
        }
        world.playerWheelSpin += (speed / world.carSpec.bodyShape.wheelRadius) * dt
        world.playerSteerAngle = damp(world.playerSteerAngle, steerIn * 0.42f, 12f, dt)
        val targetSlip = if (drifting) steerIn * 0.26f else steerIn * 0.07f * speedFactor
        world.playerSlipAngle = damp(world.playerSlipAngle, targetSlip, 6.5f, dt)
        world.playerYawRad = damp(world.playerYawRad, -world.playerLateralVel * 0.025f - world.playerSlipAngle, 8f, dt)

        val accelDelta = (speed - prevSpeed) / dt
        world.playerPitch = damp(world.playerPitch, (accelDelta * 0.0024f).coerceIn(-0.045f, 0.042f), 8f, dt)
        world.playerRoll = damp(world.playerRoll, (world.playerLateralVel * 0.008f).coerceIn(-0.075f, 0.075f), 9f, dt)
        world.playerBumpY = if (offRoad && abs(speed) > 4f) {
            sin(world.playerZ * 2.6f) * 0.055f
        } else {
            sin(world.playerZ * 0.8f) * 0.012f * (abs(speed) / 60f)
        }

        // Tire drift smoke particles
        if ((drifting || (world.playerBraking && abs(speed) > 18f)) && world.graphicsQuality.maxParticles > 0) {
            driftSmokeAccum += dt
            if (driftSmokeAccum > 0.035f) {
                driftSmokeAccum = 0f
                val roadX = RoadMath.centerX(world.playerZ, env) + world.playerLateralOffset
                val roadY = RoadMath.elevationY(world.playerZ, env) + 0.16f
                spawnParticle(world, roadX - 0.72f, roadY, world.playerZ + 1.6f, -0.4f + Random.nextFloat() * 0.8f, 0.8f, 2.2f, 0.75f, 0.85f, 0.88f, 0.92f, 0.42f, 0.55f)
                spawnParticle(world, roadX + 0.72f, roadY, world.playerZ + 1.6f, -0.4f + Random.nextFloat() * 0.8f, 0.8f, 2.2f, 0.75f, 0.85f, 0.88f, 0.92f, 0.42f, 0.55f)
            }
        }
        updateParticles(world, dt)

        // Update traffic AI
        val trafficDensity = when (config.mode) {
            GameMode.CAREER -> config.mission?.trafficDensity ?: 0.5f
            GameMode.FREE_DRIVE -> 0.45f
            GameMode.TIME_TRIAL -> 0.42f
            GameMode.ENDLESS -> (0.38f + world.distanceMeters / 4500f).coerceAtMost(1.0f)
        }
        trafficManager.update(world, dt, trafficDensity)

        // Traffic collision & near-miss overtake detection
        checkTrafficInteractions(world)

        // Coin pickup
        checkCoinPickups(world)

        // Distance milestone bonus
        if (world.distanceMeters >= world.nextMilestoneMeters) {
            world.nextMilestoneMeters += 500f
            world.score += 250
            showBanner(world, "500m MILESTONE  +250")
        }

        // Check game mode objectives & timers
        evaluateModeRules(world, config, dt)
    }

    private fun checkTrafficInteractions(world: RaceWorldState) {
        val playerHalfW = world.carSpec.bodyShape.width * 0.44f
        val playerHalfL = world.carSpec.bodyShape.length * 0.46f

        for (car in world.trafficPool) {
            if (!car.active) continue
            val dz = car.worldZ - world.playerZ
            val dx = car.lateralOffset - world.playerLateralOffset
            val sumW = playerHalfW + car.type.halfW
            val sumL = playerHalfL + car.type.halfL

            // Collision
            if (abs(dx) < sumW && abs(dz) < sumL && car.hitCooldown <= 0f) {
                car.hitCooldown = 0.65f
                val impactSpeed = abs(world.playerSpeedMps - car.speedMps)
                val severity = (impactSpeed / 36f).coerceIn(0.25f, 1.0f)
                world.playerSpeedMps = (world.playerSpeedMps * 0.46f).coerceAtLeast(4f)
                world.playerLateralVel = if (dx >= 0f) -6.5f else 6.5f
                world.playerLateralOffset -= if (dx >= 0f) 0.55f else -0.55f
                car.worldZ -= 2.2f
                world.cameraShake = 0.55f * severity
                world.overtakeCombo = 0
                world.overtakeComboTimer = 0f

                if (world.activeConfig?.mode == GameMode.ENDLESS) {
                    world.integrity = (world.integrity - (0.18f + severity * 0.24f)).coerceAtLeast(0f)
                }
                emitSparks(world, (world.playerLateralOffset + car.lateralOffset) * 0.5f, (world.playerZ + car.worldZ) * 0.5f, 14)
                showBanner(world, "COLLISION!")
                listener?.onCollision(severity)
                continue
            }

            // Clean overtake / near-miss bonus
            if (!car.overtakenByPlayer && world.playerZ < car.worldZ - sumL * 0.8f && world.playerSpeedMps > 14f) {
                car.overtakenByPlayer = true
                if (abs(dx) < sumW + 2.8f) {
                    world.overtakes++
                    world.overtakeCombo++
                    world.overtakeComboTimer = 3.2f
                    val pts = 120 * world.overtakeCombo.coerceAtMost(5)
                    world.score += pts
                    showBanner(
                        world,
                        if (world.overtakeCombo >= 2) "CLOSE PASS x${world.overtakeCombo}  +$pts" else "OVERTAKE  +$pts"
                    )
                    listener?.onOvertake(world.overtakeCombo)
                }
            }
        }
    }

    private fun checkCoinPickups(world: RaceWorldState) {
        for (coin in world.coinPool) {
            if (!coin.active) continue
            val dz = abs(coin.worldZ - world.playerZ)
            val dx = abs(coin.lateralOffset - world.playerLateralOffset)
            if (dz < 2.9f && dx < 1.95f) {
                coin.active = false
                world.coinsCollected++
                world.score += 50
                val rx = RoadMath.centerX(coin.worldZ, world.environment) + coin.lateralOffset
                val ry = RoadMath.elevationY(coin.worldZ, world.environment) + 0.9f
                for (k in 0 until 5) {
                    spawnParticle(
                        world, rx, ry, coin.worldZ,
                        (Random.nextFloat() - 0.5f) * 4f,
                        1.5f + Random.nextFloat() * 2.5f,
                        (Random.nextFloat() - 0.5f) * 4f,
                        0.45f, 1.0f, 0.86f, 0.22f, 0.95f, 0.36f
                    )
                }
                listener?.onCoinPickup()
            }
        }
    }

    private fun evaluateModeRules(world: RaceWorldState, config: RaceConfig, dt: Float) {
        when (config.mode) {
            GameMode.FREE_DRIVE -> {
                // Endless open driving until player pauses & exits
            }
            GameMode.ENDLESS -> {
                if (world.integrity <= 0f) {
                    finishRace(world, config, success = false, summary = "Vehicle integrity depleted in endless traffic.")
                }
            }
            GameMode.TIME_TRIAL -> {
                world.timeRemainingSec = (world.timeRemainingSec - dt).coerceAtLeast(0f)
                if (world.checkpointGate.active && world.playerZ <= world.checkpointGate.worldZ) {
                    val bonus = world.checkpointGate.bonusSeconds
                    world.timeRemainingSec += bonus
                    world.score += 400
                    world.nextCheckpointZ -= 420f
                    world.checkpointGate.worldZ = world.nextCheckpointZ
                    world.checkpointGate.bonusSeconds = (bonus - 1.0f).coerceAtLeast(10f)
                    showBanner(world, "CHECKPOINT  +${bonus.toInt()}s")
                    listener?.onCheckpoint(bonus)
                }
                if (world.timeRemainingSec <= 0f) {
                    val success = world.distanceMeters >= 800f
                    finishRace(
                        world,
                        config,
                        success = success,
                        summary = if (success) "Time Trial run completed!" else "Time ran out before the first checkpoint."
                    )
                }
            }
            GameMode.CAREER -> {
                val m = config.mission ?: return
                world.timeRemainingSec = (world.timeRemainingSec - dt).coerceAtLeast(0f)
                if (world.distanceMeters >= m.targetDistanceMeters) {
                    val met = when (m.objectiveType) {
                        MissionObjectiveType.DISTANCE_IN_TIME -> true
                        MissionObjectiveType.OVERTAKES_TARGET -> world.overtakes >= m.targetOvertakes
                        MissionObjectiveType.COINS_AND_DISTANCE -> world.coinsCollected >= m.targetCoins
                        MissionObjectiveType.HIGH_SPEED_RUN -> world.maxSpeedKmh >= m.targetSpeedKmh
                    }
                    val summary = if (met) {
                        "Objective cleared: ${m.title}"
                    } else {
                        when (m.objectiveType) {
                            MissionObjectiveType.OVERTAKES_TARGET -> "Reached finish with ${world.overtakes}/${m.targetOvertakes} overtakes."
                            MissionObjectiveType.COINS_AND_DISTANCE -> "Reached finish with ${world.coinsCollected}/${m.targetCoins} coins."
                            MissionObjectiveType.HIGH_SPEED_RUN -> "Peak speed ${world.maxSpeedKmh.toInt()} / ${m.targetSpeedKmh.toInt()} km/h."
                            MissionObjectiveType.DISTANCE_IN_TIME -> "Time expired."
                        }
                    }
                    finishRace(world, config, success = met, summary = summary)
                } else if (world.timeRemainingSec <= 0f) {
                    finishRace(world, config, success = false, summary = "Time ran out before reaching ${m.targetDistanceMeters.toInt()} m.")
                }
            }
        }
    }

    private fun finishRace(world: RaceWorldState, config: RaceConfig, success: Boolean, summary: String) {
        world.raceEnded = true
        val roadCoinBonus = world.coinsCollected * 15
        val overtakeBonus = world.overtakes * 12
        val distanceBonus = (world.distanceMeters / 25f).toInt()
        val missionBonus = if (success && config.mode == GameMode.CAREER) config.mission?.rewardCoins ?: 0 else 0
        val bonusCoins = overtakeBonus + distanceBonus + missionBonus
        val totalEarned = roadCoinBonus + bonusCoins
        val xpEarned = if (success && config.mode == GameMode.CAREER) {
            (config.mission?.rewardXp ?: 150) + world.overtakes * 10
        } else {
            (world.distanceMeters / 10f).toInt() + world.overtakes * 14
        }.coerceAtLeast(35)

        val result = RaceResult(
            mode = config.mode,
            environment = config.environment,
            title = config.mission?.title ?: config.mode.title,
            success = success,
            score = world.score,
            distanceMeters = world.distanceMeters,
            elapsedSeconds = world.elapsedSec,
            maxSpeedKmh = world.maxSpeedKmh,
            overtakes = world.overtakes,
            coinsCollected = world.coinsCollected,
            bonusCoins = bonusCoins,
            totalCoinsEarned = totalEarned,
            xpEarned = xpEarned,
            missionId = config.mission?.id,
            summaryMessage = summary
        )
        listener?.onRaceFinished(result)
    }

    private fun emitSparks(world: RaceWorldState, lateralOffset: Float, z: Float, count: Int) {
        val wx = RoadMath.centerX(z, world.environment) + lateralOffset
        val wy = RoadMath.elevationY(z, world.environment) + 0.65f
        for (i in 0 until count) {
            spawnParticle(
                world, wx, wy, z,
                (Random.nextFloat() - 0.5f) * 9f,
                2f + Random.nextFloat() * 5f,
                (Random.nextFloat() - 0.5f) * 8f,
                0.35f + Random.nextFloat() * 0.25f,
                1.0f, 0.78f, 0.24f, 0.95f, 0.22f
            )
        }
    }

    private fun spawnParticle(
        world: RaceWorldState,
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        maxLife: Float,
        r: Float, g: Float, b: Float, alpha: Float, size: Float
    ) {
        val limit = world.graphicsQuality.maxParticles
        for (i in 0 until limit.coerceAtMost(world.particlePool.size)) {
            val p = world.particlePool[i]
            if (!p.active) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = vx; p.vy = vy; p.vz = vz
                p.life = 0f; p.maxLife = maxLife
                p.r = r; p.g = g; p.b = b; p.alpha = alpha; p.size = size
                return
            }
        }
    }

    private fun updateParticles(world: RaceWorldState, dt: Float) {
        for (p in world.particlePool) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.size += dt * 0.65f
        }
    }

    private fun showBanner(world: RaceWorldState, text: String) {
        world.eventBanner = text
        world.eventBannerTimer = 1.6f
    }

    fun buildHudSnapshot(world: RaceWorldState): HudSnapshot {
        synchronized(world.lock) {
            val cfg = world.activeConfig
            val objLabel: String
            val objProgress: String
            when (cfg?.mode) {
                GameMode.CAREER -> {
                    val m = cfg.mission
                    if (m != null) {
                        when (m.objectiveType) {
                            MissionObjectiveType.DISTANCE_IN_TIME -> {
                                objLabel = "FINISH"
                                objProgress = "${world.distanceMeters.toInt()} / ${m.targetDistanceMeters.toInt()} m"
                            }
                            MissionObjectiveType.OVERTAKES_TARGET -> {
                                objLabel = "OVERTAKES"
                                objProgress = "${world.overtakes}/${m.targetOvertakes}  •  ${world.distanceMeters.toInt()}/${m.targetDistanceMeters.toInt()}m"
                            }
                            MissionObjectiveType.COINS_AND_DISTANCE -> {
                                objLabel = "COINS"
                                objProgress = "${world.coinsCollected}/${m.targetCoins}  •  ${world.distanceMeters.toInt()}/${m.targetDistanceMeters.toInt()}m"
                            }
                            MissionObjectiveType.HIGH_SPEED_RUN -> {
                                objLabel = "TOP ${m.targetSpeedKmh.toInt()}"
                                objProgress = "${world.maxSpeedKmh.toInt()} km/h  •  ${world.distanceMeters.toInt()}/${m.targetDistanceMeters.toInt()}m"
                            }
                        }
                    } else {
                        objLabel = ""; objProgress = ""
                    }
                }
                GameMode.TIME_TRIAL -> {
                    val toGate = (world.playerZ - world.checkpointGate.worldZ).coerceAtLeast(0f).toInt()
                    objLabel = "NEXT GATE"
                    objProgress = "$toGate m"
                }
                GameMode.FREE_DRIVE -> {
                    objLabel = "FREE DRIVE"
                    objProgress = world.environment.title
                }
                GameMode.ENDLESS -> {
                    objLabel = "ENDLESS"
                    objProgress = "${(world.integrity * 100).toInt()}% ARMOR"
                }
                null -> {
                    objLabel = ""; objProgress = ""
                }
            }

            val timeRem = if (cfg?.mode == GameMode.CAREER || cfg?.mode == GameMode.TIME_TRIAL) {
                world.timeRemainingSec
            } else null

            return HudSnapshot(
                speedKmh = (abs(world.playerSpeedMps) * 3.6f).toInt(),
                gear = world.gear,
                rpmNorm = world.rpmNorm,
                score = world.score,
                coinsCollected = world.coinsCollected,
                distanceMeters = world.distanceMeters,
                timeRemainingSec = timeRem,
                elapsedSec = world.elapsedSec,
                overtakes = world.overtakes,
                integrity = world.integrity,
                countdownValue = if (!world.raceStarted) kotlin.math.ceil(world.countdownTimer).toInt().coerceIn(0, 3) else 0,
                showGoFlash = world.goFlashTimer > 0f,
                isDrifting = world.playerDrifting,
                isBraking = world.playerBraking,
                objectiveLabel = objLabel,
                objectiveProgress = objProgress,
                eventBanner = world.eventBanner,
                cameraMode = world.cameraMode,
                maxSpeedNorm = (abs(world.playerSpeedMps) / currentStats.maxSpeedMps.coerceAtLeast(1f)).coerceIn(0f, 1.1f)
            )
        }
    }
}
