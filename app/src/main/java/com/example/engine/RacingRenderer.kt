package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.CameraMode
import com.example.data.EnvironmentType
import com.example.data.GameCatalog
import com.example.data.SpoilerStyle
import com.example.data.TimeOfDay
import com.example.data.WheelStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Real-time OpenGL ES 2.0 3D renderer powering:
 * - Animated Main Menu Showroom
 * - Interactive 360° Garage Turntable
 * - Full 3D Racing World (City, Highway, Mountain, Day/Night, Dynamic Curved Road,
 *   Pooled Traffic, Spinning Coins, Checkpoint Arches, Contact Shadows, Drift Smoke & Sparks)
 */
class RacingRenderer(
    private val world: RaceWorldState,
    private val physics: PhysicsEngine,
    private val onHudFrame: (Float) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var mainShader: MainShader
    private lateinit var skyShader: SkyShader
    private lateinit var spriteShader: SpriteShader
    private lateinit var textures: TextureFactory

    // Reusable 3D mesh caches
    private val carPacks = HashMap<String, CarMeshPack>()
    private val wheelMeshes = HashMap<WheelStyle, GlMesh>()
    private val spoilerMeshes = HashMap<String, GlMesh?>()
    private lateinit var sedanPack: CarMeshPack
    private lateinit var suvPack: CarMeshPack
    private lateinit var truckPack: CarMeshPack
    private lateinit var buildingMesh: GlMesh
    private lateinit var pineMesh: GlMesh
    private lateinit var streetLightMesh: GlMesh
    private lateinit var rockMesh: GlMesh
    private lateinit var coinMesh: GlMesh
    private lateinit var archPillarMesh: GlMesh
    private lateinit var unitQuad: GlMesh
    private lateinit var billboardQuad: GlMesh
    private lateinit var skyQuadBuf: FloatBuffer

    // Dynamic road ribbon buffers
    private val roadSegments = 68
    private val roadVertBuf: FloatBuffer = ByteBuffer
        .allocateDirect(roadSegments * 6 * GlMesh.FLOATS_PER_VERTEX * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val railVertBuf: FloatBuffer = ByteBuffer
        .allocateDirect(roadSegments * 12 * GlMesh.FLOATS_PER_VERTEX * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val groundVertBuf: FloatBuffer = ByteBuffer
        .allocateDirect(roadSegments * 12 * GlMesh.FLOATS_PER_VERTEX * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    // Reusable scratch matrices (zero per-frame GC allocations!)
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val subMat = FloatArray(16)
    private val tmpMat = FloatArray(16)

    // Smooth camera state
    private var camX = 0f
    private var camY = 3.5f
    private var camZ = 9f
    private var camLookX = 0f
    private var camLookY = 1.2f
    private var camLookZ = -10f
    private var aspectRatio = 1.77f
    private var lastFrameNs = 0L
    private var hudAccum = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glClearColor(0.04f, 0.06f, 0.11f, 1f)

        mainShader = MainShader()
        skyShader = SkyShader()
        spriteShader = SpriteShader()
        textures = TextureFactory()

        // Pre-build all 6 distinct sports car meshes
        for (car in GameCatalog.cars) {
            carPacks[car.id] = MeshFactory.buildCarPack(car.bodyShape)
            for (sp in SpoilerStyle.entries) {
                spoilerMeshes["${car.id}_${sp.name}"] = MeshFactory.buildSpoilerMesh(car.bodyShape, sp)
            }
        }
        // Pre-build wheel styles using standard radius/width scaled per car
        for (ws in WheelStyle.entries) {
            wheelMeshes[ws] = MeshFactory.buildWheelMesh(0.35f, 0.29f, ws)
        }

        sedanPack = MeshFactory.buildTrafficSedan()
        suvPack = MeshFactory.buildTrafficSuv()
        truckPack = MeshFactory.buildTrafficTruck()
        buildingMesh = MeshFactory.buildTexturedBox()
        pineMesh = MeshFactory.buildPineTree()
        streetLightMesh = MeshFactory.buildStreetLight()
        rockMesh = MeshFactory.buildMountainRock()
        coinMesh = MeshFactory.buildCoinMesh()
        archPillarMesh = MeshFactory.buildArchPillar()
        unitQuad = MeshFactory.buildUnitQuad()
        billboardQuad = MeshFactory.buildBillboardQuad()

        val skyQuad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f, 1f)
        skyQuadBuf = ByteBuffer.allocateDirect(skyQuad.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        skyQuadBuf.put(skyQuad).position(0)

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height.coerceAtLeast(1))
        aspectRatio = width.toFloat() / height.coerceAtLeast(1)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        // Step simulation
        physics.step(world, dt)
        hudAccum += dt
        if (hudAccum >= 0.05f) {
            val passed = hudAccum
            hudAccum = 0f
            onHudFrame(passed)
        }

        val mode = world.sceneMode
        val env = world.environment
        val tod = if (mode == SceneMode.RACE) world.timeOfDay else TimeOfDay.NIGHT

        // Draw sky dome first (depth write off)
        drawSky(env, tod, mode)

        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        val fovBoost = if (mode == SceneMode.RACE) (world.playerSpeedMps / 85f).coerceIn(0f, 1f) * 14f else 0f
        val fov = when {
            mode == SceneMode.GARAGE_SHOWROOM -> 40f
            mode == SceneMode.MENU_SHOWROOM -> 42f
            world.cameraMode == CameraMode.FIRST_PERSON -> 68f + fovBoost
            else -> 58f + fovBoost
        }
        val farPlane = if (mode == SceneMode.RACE) world.graphicsQuality.drawDistance else 120f
        Matrix.perspectiveM(projMat, 0, fov, aspectRatio, 0.25f, farPlane)

        when (mode) {
            SceneMode.MENU_SHOWROOM -> renderShowroom(isGarage = false)
            SceneMode.GARAGE_SHOWROOM -> renderShowroom(isGarage = true)
            SceneMode.RACE -> renderRace(env, tod, dt)
        }
    }

    private fun drawSky(env: EnvironmentType, tod: TimeOfDay, mode: SceneMode) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyShader.programId)

        val (top, hor, gnd, sunCol, sunPos) = when {
            mode != SceneMode.RACE -> SkyPalette(
                floatArrayOf(0.03f, 0.05f, 0.12f),
                floatArrayOf(0.11f, 0.17f, 0.30f),
                floatArrayOf(0.03f, 0.04f, 0.08f),
                floatArrayOf(0.0f, 0.85f, 1.0f),
                floatArrayOf(0.76f, 0.68f)
            )
            tod == TimeOfDay.NIGHT -> when (env) {
                EnvironmentType.CITY -> SkyPalette(
                    floatArrayOf(0.02f, 0.03f, 0.10f),
                    floatArrayOf(0.12f, 0.10f, 0.28f),
                    floatArrayOf(0.04f, 0.04f, 0.09f),
                    floatArrayOf(0.95f, 0.35f, 0.52f),
                    floatArrayOf(0.55f, 0.68f)
                )
                EnvironmentType.HIGHWAY -> SkyPalette(
                    floatArrayOf(0.02f, 0.05f, 0.13f),
                    floatArrayOf(0.09f, 0.18f, 0.30f),
                    floatArrayOf(0.03f, 0.05f, 0.09f),
                    floatArrayOf(0.78f, 0.90f, 1.0f),
                    floatArrayOf(0.68f, 0.78f)
                )
                EnvironmentType.MOUNTAIN -> SkyPalette(
                    floatArrayOf(0.03f, 0.05f, 0.12f),
                    floatArrayOf(0.11f, 0.16f, 0.26f),
                    floatArrayOf(0.04f, 0.06f, 0.10f),
                    floatArrayOf(0.84f, 0.92f, 1.0f),
                    floatArrayOf(0.32f, 0.80f)
                )
            }
            else -> when (env) {
                EnvironmentType.CITY -> SkyPalette(
                    floatArrayOf(0.18f, 0.44f, 0.82f),
                    floatArrayOf(0.70f, 0.82f, 0.96f),
                    floatArrayOf(0.28f, 0.32f, 0.38f),
                    floatArrayOf(1.0f, 0.94f, 0.78f),
                    floatArrayOf(0.66f, 0.78f)
                )
                EnvironmentType.HIGHWAY -> SkyPalette(
                    floatArrayOf(0.22f, 0.42f, 0.74f),
                    floatArrayOf(0.95f, 0.70f, 0.46f),
                    floatArrayOf(0.36f, 0.30f, 0.26f),
                    floatArrayOf(1.0f, 0.82f, 0.46f),
                    floatArrayOf(0.52f, 0.62f)
                )
                EnvironmentType.MOUNTAIN -> SkyPalette(
                    floatArrayOf(0.14f, 0.46f, 0.82f),
                    floatArrayOf(0.72f, 0.88f, 0.98f),
                    floatArrayOf(0.22f, 0.34f, 0.26f),
                    floatArrayOf(1.0f, 0.96f, 0.84f),
                    floatArrayOf(0.38f, 0.82f)
                )
            }
        }

        GLES20.glUniform3fv(skyShader.uTopColor, 1, top, 0)
        GLES20.glUniform3fv(skyShader.uHorizonColor, 1, hor, 0)
        GLES20.glUniform3fv(skyShader.uGroundColor, 1, gnd, 0)
        GLES20.glUniform2fv(skyShader.uSunPos, 1, sunPos, 0)
        GLES20.glUniform3fv(skyShader.uSunColor, 1, sunCol, 0)

        skyQuadBuf.position(0)
        GLES20.glEnableVertexAttribArray(skyShader.aPos)
        GLES20.glVertexAttribPointer(skyShader.aPos, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(skyShader.aPos)
    }

    private fun renderShowroom(isGarage: Boolean) {
        val angleDeg = if (isGarage) world.garageYawDeg else world.menuOrbitAngle
        val rad = Math.toRadians(angleDeg.toDouble())
        val dist = if (isGarage) 6.3f else 6.8f
        val eyeX = (sin(rad) * dist).toFloat()
        val eyeZ = (cos(rad) * dist).toFloat()
        val eyeY = if (isGarage) 1.95f else 1.75f
        val targetX = if (isGarage) 0.55f else -0.45f
        Matrix.setLookAtM(viewMat, 0, eyeX, eyeY, eyeZ, targetX, 0.65f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        bindMainShader(
            eyeX, eyeY, eyeZ,
            lightX = 0.45f, lightY = 0.90f, lightZ = 0.55f,
            lightR = 0.95f, lightG = 0.96f, lightB = 1.0f,
            ambR = 0.34f, ambG = 0.38f, ambB = 0.48f,
            fogR = 0.06f, fogG = 0.09f, fogB = 0.16f,
            fogDensity = 0.018f
        )

        // Showroom floor
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, 38f, 1f, 38f)
        drawMesh(unitQuad, modelMat, useTex = true, texId = textures.showroomFloorTex, metallic = 0.55f, uvScaleX = 6f, uvScaleY = 6f)

        // Circular turntable plinth accent
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 0.02f, 0f)
        Matrix.scaleM(modelMat, 0, 7.2f, 1f, 7.2f)
        drawSprite(unitQuad, modelMat, textures.softBlobTex, 0.0f, 0.72f, 1.0f, 0.18f)

        // Subtle dark contact shadow directly under car
        drawCarShadow(0f, 0.03f, 0f, world.carSpec.bodyShape.width * 1.32f, world.carSpec.bodyShape.length * 1.24f, 0f)

        // Draw dramatic backdrop skyscrapers far away
        for (i in -5..5) {
            val bx = i * 9f
            val bz = -28f - (i % 2) * 8f
            val bh = 14f + (kotlin.math.abs(i * 7) % 16)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, -0.2f, bz)
            Matrix.scaleM(modelMat, 0, 6.2f, bh, 6.2f)
            drawMesh(buildingMesh, modelMat, useTex = true, texId = textures.buildingNightTex, emissive = 0.25f)
        }

        // Draw the player's customized car!
        drawPlayerCar(0f, 0f, 0f, yawDeg = 0f, pitchDeg = 0f, rollDeg = 0f, brakeGlow = if (isGarage) 0.55f else 0.75f)
    }

    private fun renderRace(env: EnvironmentType, tod: TimeOfDay, dt: Float) {
        val pZ = world.playerZ
        val pRoadX = RoadMath.centerX(pZ, env)
        val pRoadY = RoadMath.elevationY(pZ, env)
        val pX = pRoadX + world.playerLateralOffset
        val pY = pRoadY + world.playerBumpY
        val yawDeg = Math.toDegrees(world.playerYawRad.toDouble()).toFloat()

        // Smooth camera tracking for all 3 camera modes
        val targetCamX: Float
        val targetCamY: Float
        val targetCamZ: Float
        val targetLookX: Float
        val targetLookY: Float
        val targetLookZ: Float
        when (world.cameraMode) {
            CameraMode.CHASE -> {
                targetCamX = pX * 0.88f + pRoadX * 0.12f
                targetCamY = pY + 3.25f
                targetCamZ = pZ + 7.9f
                targetLookX = pX + RoadMath.centerX(pZ - 26f, env) * 0.18f - pRoadX * 0.18f
                targetLookY = pY + 1.25f
                targetLookZ = pZ - 22f
            }
            CameraMode.CLOSE_REAR -> {
                targetCamX = pX
                targetCamY = pY + 2.05f
                targetCamZ = pZ + 5.2f
                targetLookX = pX + (RoadMath.centerX(pZ - 22f, env) - pRoadX) * 0.22f
                targetLookY = pY + 0.95f
                targetLookZ = pZ - 26f
            }
            CameraMode.FIRST_PERSON -> {
                targetCamX = pX
                targetCamY = pY + world.carSpec.bodyShape.groundClearance + world.carSpec.bodyShape.bodyHeight + 0.34f
                targetCamZ = pZ - 0.15f
                targetLookX = pX + (RoadMath.centerX(pZ - 35f, env) - pRoadX) * 0.45f
                targetLookY = pY + 1.12f
                targetLookZ = pZ - 38f
            }
        }

        val camLambda = if (world.cameraMode == CameraMode.FIRST_PERSON) 24f else 11f
        camX = damp(camX, targetCamX, camLambda, dt)
        camY = damp(camY, targetCamY, camLambda, dt)
        camZ = targetCamZ // Lock Z tightly so car never jumps ahead/behind
        camLookX = damp(camLookX, targetLookX, 12f, dt)
        camLookY = damp(camLookY, targetLookY, 12f, dt)
        camLookZ = targetLookZ

        val shakeX = if (world.cameraShake > 0.01f) (sin(System.nanoTime() * 0.00018).toFloat() * world.cameraShake * 0.45f) else 0f
        val shakeY = if (world.cameraShake > 0.01f) (cos(System.nanoTime() * 0.00024).toFloat() * world.cameraShake * 0.32f) else 0f

        Matrix.setLookAtM(
            viewMat, 0,
            camX + shakeX, camY + shakeY, camZ,
            camLookX, camLookY, camLookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        // Lighting per environment & time of day
        if (tod == TimeOfDay.NIGHT) {
            val (fogR, fogG, fogB) = when (env) {
                EnvironmentType.CITY -> Triple(0.08f, 0.08f, 0.20f)
                EnvironmentType.HIGHWAY -> Triple(0.05f, 0.10f, 0.20f)
                EnvironmentType.MOUNTAIN -> Triple(0.07f, 0.10f, 0.18f)
            }
            bindMainShader(
                camX, camY, camZ,
                0.35f, 0.85f, 0.42f,
                0.68f, 0.78f, 1.0f,
                0.26f, 0.30f, 0.44f,
                fogR, fogG, fogB,
                fogDensity = if (env == EnvironmentType.MOUNTAIN) 0.0075f else 0.0056f
            )
        } else {
            val (fogR, fogG, fogB) = when (env) {
                EnvironmentType.CITY -> Triple(0.66f, 0.78f, 0.92f)
                EnvironmentType.HIGHWAY -> Triple(0.90f, 0.68f, 0.48f)
                EnvironmentType.MOUNTAIN -> Triple(0.68f, 0.84f, 0.96f)
            }
            bindMainShader(
                camX, camY, camZ,
                0.55f, 0.92f, 0.36f,
                1.0f, 0.96f, 0.86f,
                0.42f, 0.46f, 0.54f,
                fogR, fogG, fogB,
                fogDensity = if (env == EnvironmentType.MOUNTAIN) 0.0060f else 0.0044f
            )
        }

        // Dynamic curved road + ground skirts + guardrails
        drawCurvedRoadAndGround(env, tod, pZ)

        // Roadside scenery (buildings, trees, streetlights, rocks)
        drawScenery(env, tod, pZ)

        // Time trial checkpoint arch
        if (world.checkpointGate.active) {
            drawCheckpointArch(world.checkpointGate.worldZ, env)
        }

        // Collectible spinning coins
        drawCoins(env)

        // Traffic cars + shadows
        drawTraffic(env, tod)

        // Player car (hide main body in cockpit mode, showing only front hood!)
        if (world.cameraMode != CameraMode.FIRST_PERSON) {
            drawCarShadow(pX, pRoadY + 0.03f, pZ, world.carSpec.bodyShape.width * 1.28f, world.carSpec.bodyShape.length * 1.20f, yawDeg)
            if (tod == TimeOfDay.NIGHT) {
                // Soft headlight illumination pool ahead on asphalt
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, pX, pRoadY + 0.04f, pZ - 11.5f)
                Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, 5.2f, 1f, 19f)
                drawSprite(unitQuad, modelMat, textures.softBlobTex, 0.85f, 0.95f, 1.0f, 0.24f)
            }
            val pitchDeg = Math.toDegrees(world.playerPitch.toDouble()).toFloat()
            val rollDeg = Math.toDegrees(world.playerRoll.toDouble()).toFloat()
            drawPlayerCar(
                pX, pY, pZ,
                yawDeg = yawDeg,
                pitchDeg = pitchDeg,
                rollDeg = rollDeg,
                brakeGlow = if (world.playerBraking) 1.6f else 0.45f
            )
        } else {
            // Draw minimal hood strip at bottom of first-person camera for strong driving presence
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pX, pY + world.carSpec.bodyShape.groundClearance + world.carSpec.bodyShape.bodyHeight - 0.10f, pZ - 1.45f)
            Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, world.carSpec.bodyShape.width * 0.95f, 0.12f, 1.55f)
            drawMesh(
                buildingMesh, modelMat,
                tintR = rgbToR(world.carPaintRgb),
                tintG = rgbToG(world.carPaintRgb),
                tintB = rgbToB(world.carPaintRgb),
                metallic = world.carPaintMetallic
            )
        }

        // Particles (drift smoke & collision sparks)
        drawParticles()
    }

    private fun drawCurvedRoadAndGround(env: EnvironmentType, tod: TimeOfDay, playerZ: Float) {
        val segLen = 5.5f
        val baseZ = floor(playerZ / segLen) * segLen + 20f
        val halfW = env.roadHalfWidth
        val groundSpan = 95f

        val (gR, gG, gB) = when (env) {
            EnvironmentType.CITY -> if (tod == TimeOfDay.NIGHT) Triple(0.08f, 0.09f, 0.14f) else Triple(0.32f, 0.34f, 0.38f)
            EnvironmentType.HIGHWAY -> if (tod == TimeOfDay.NIGHT) Triple(0.07f, 0.10f, 0.12f) else Triple(0.46f, 0.44f, 0.30f)
            EnvironmentType.MOUNTAIN -> if (tod == TimeOfDay.NIGHT) Triple(0.06f, 0.11f, 0.10f) else Triple(0.20f, 0.36f, 0.22f)
        }
        val railR = if (env == EnvironmentType.CITY) 0.32f else 0.72f
        val railG = if (env == EnvironmentType.CITY) 0.36f else 0.74f
        val railB = if (env == EnvironmentType.CITY) 0.44f else 0.78f

        roadVertBuf.clear()
        railVertBuf.clear()
        groundVertBuf.clear()

        for (i in 0 until roadSegments) {
            val z0 = baseZ - i * segLen
            val z1 = z0 - segLen
            val cx0 = RoadMath.centerX(z0, env)
            val cy0 = RoadMath.elevationY(z0, env)
            val cx1 = RoadMath.centerX(z1, env)
            val cy1 = RoadMath.elevationY(z1, env)
            val v0 = (z0 / 11f)
            val v1 = (z1 / 11f)

            // Road surface quad (2 tris)
            pushVert(roadVertBuf, cx0 - halfW, cy0, z0, 0f, 1f, 0f, 0f, v0, 1f, 1f, 1f)
            pushVert(roadVertBuf, cx0 + halfW, cy0, z0, 0f, 1f, 0f, 1f, v0, 1f, 1f, 1f)
            pushVert(roadVertBuf, cx1 + halfW, cy1, z1, 0f, 1f, 0f, 1f, v1, 1f, 1f, 1f)
            pushVert(roadVertBuf, cx0 - halfW, cy0, z0, 0f, 1f, 0f, 0f, v0, 1f, 1f, 1f)
            pushVert(roadVertBuf, cx1 + halfW, cy1, z1, 0f, 1f, 0f, 1f, v1, 1f, 1f, 1f)
            pushVert(roadVertBuf, cx1 - halfW, cy1, z1, 0f, 1f, 0f, 0f, v1, 1f, 1f, 1f)

            // Left & right terrain skirts
            pushVert(groundVertBuf, cx0 - groundSpan, cy0 - 0.12f, z0, 0f, 1f, 0f, 0f, 0f, gR, gG, gB)
            pushVert(groundVertBuf, cx0 - halfW, cy0 - 0.04f, z0, 0f, 1f, 0f, 1f, 0f, gR * 1.1f, gG * 1.1f, gB * 1.1f)
            pushVert(groundVertBuf, cx1 - halfW, cy1 - 0.04f, z1, 0f, 1f, 0f, 1f, 1f, gR * 1.1f, gG * 1.1f, gB * 1.1f)
            pushVert(groundVertBuf, cx0 - groundSpan, cy0 - 0.12f, z0, 0f, 1f, 0f, 0f, 0f, gR, gG, gB)
            pushVert(groundVertBuf, cx1 - halfW, cy1 - 0.04f, z1, 0f, 1f, 0f, 1f, 1f, gR * 1.1f, gG * 1.1f, gB * 1.1f)
            pushVert(groundVertBuf, cx1 - groundSpan, cy1 - 0.12f, z1, 0f, 1f, 0f, 0f, 1f, gR, gG, gB)

            pushVert(groundVertBuf, cx0 + halfW, cy0 - 0.04f, z0, 0f, 1f, 0f, 0f, 0f, gR * 1.1f, gG * 1.1f, gB * 1.1f)
            pushVert(groundVertBuf, cx0 + groundSpan, cy0 - 0.12f, z0, 0f, 1f, 0f, 1f, 0f, gR, gG, gB)
            pushVert(groundVertBuf, cx1 + groundSpan, cy1 - 0.12f, z1, 0f, 1f, 0f, 1f, 1f, gR, gG, gB)
            pushVert(groundVertBuf, cx0 + halfW, cy0 - 0.04f, z0, 0f, 1f, 0f, 0f, 0f, gR * 1.1f, gG * 1.1f, gB * 1.1f)
            pushVert(groundVertBuf, cx1 + groundSpan, cy1 - 0.12f, z1, 0f, 1f, 0f, 1f, 1f, gR, gG, gB)
            pushVert(groundVertBuf, cx1 + halfW, cy1 - 0.04f, z1, 0f, 1f, 0f, 0f, 1f, gR * 1.1f, gG * 1.1f, gB * 1.1f)

            // Guardrails (facing inward so visible)
            val rH = 0.72f
            val stripe = if (i % 2 == 0) 1.0f else 0.75f
            // Left rail
            pushVert(railVertBuf, cx0 - halfW, cy0, z0, 1f, 0.2f, 0f, 0f, 0f, railR * stripe, railG * stripe, railB * stripe)
            pushVert(railVertBuf, cx1 - halfW, cy1, z1, 1f, 0.2f, 0f, 1f, 0f, railR * stripe, railG * stripe, railB * stripe)
            pushVert(railVertBuf, cx1 - halfW, cy1 + rH, z1, 1f, 0.2f, 0f, 1f, 1f, railR, railG, railB)
            pushVert(railVertBuf, cx0 - halfW, cy0, z0, 1f, 0.2f, 0f, 0f, 0f, railR * stripe, railG * stripe, railB * stripe)
            pushVert(railVertBuf, cx1 - halfW, cy1 + rH, z1, 1f, 0.2f, 0f, 1f, 1f, railR, railG, railB)
            pushVert(railVertBuf, cx0 - halfW, cy0 + rH, z0, 1f, 0.2f, 0f, 0f, 1f, railR, railG, railB)

            // Right rail
            pushVert(railVertBuf, cx1 + halfW, cy1, z1, -1f, 0.2f, 0f, 0f, 0f, railR * stripe, railG * stripe, railB * stripe)
            pushVert(railVertBuf, cx0 + halfW, cy0, z0, -1f, 0.2f, 0f, 1f, 0f, railR * stripe, railG * stripe, railB * stripe)
            pushVert(railVertBuf, cx0 + halfW, cy0 + rH, z0, -1f, 0.2f, 0f, 1f, 1f, railR, railG, railB)
            pushVert(railVertBuf, cx1 + halfW, cy1, z1, -1f, 0.2f, 0f, 0f, 0f, railR * stripe, railG * stripe, railB * stripe)
            pushVert(railVertBuf, cx0 + halfW, cy0 + rH, z0, -1f, 0.2f, 0f, 1f, 1f, railR, railG, railB)
            pushVert(railVertBuf, cx1 + halfW, cy1 + rH, z1, -1f, 0.2f, 0f, 0f, 1f, railR, railG, railB)
        }

        Matrix.setIdentityM(modelMat, 0)
        // Draw road
        drawBuffer(roadVertBuf, roadSegments * 6, modelMat, useTex = true, texId = textures.roadTextureFor(env), metallic = 0.22f)
        // Draw terrain skirts
        drawBuffer(groundVertBuf, roadSegments * 12, modelMat, useTex = false, metallic = 0.0f)
        // Draw guardrails
        drawBuffer(railVertBuf, roadSegments * 12, modelMat, useTex = false, metallic = 0.35f)
    }

    private fun drawScenery(env: EnvironmentType, tod: TimeOfDay, playerZ: Float) {
        val spacing = 16f
        val count = (world.graphicsQuality.maxScenery / 2).coerceIn(10, 26)
        val firstIndex = floor((playerZ + 12f) / spacing).toInt()
        val halfW = env.roadHalfWidth
        val bTex = if (tod == TimeOfDay.NIGHT) textures.buildingNightTex else textures.buildingDayTex

        for (step in 0 until count) {
            val idx = firstIndex - step
            val z = idx * spacing
            val cx = RoadMath.centerX(z, env)
            val cy = RoadMath.elevationY(z, env)
            val hash = kotlin.math.abs(idx * 73 + 17)

            // Streetlights along both sides every segment (city & highway)
            if (env != EnvironmentType.MOUNTAIN && (idx % 2 == 0)) {
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, cx - halfW - 0.8f, cy, z)
                drawMesh(streetLightMesh, modelMat, emissive = if (tod == TimeOfDay.NIGHT) 0.14f else 0f)

                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, cx + halfW + 0.8f, cy, z)
                Matrix.rotateM(modelMat, 0, 180f, 0f, 1f, 0f)
                drawMesh(streetLightMesh, modelMat, emissive = if (tod == TimeOfDay.NIGHT) 0.14f else 0f)
            }

            when (env) {
                EnvironmentType.CITY -> {
                    val bW = 7.5f + (hash % 5)
                    val bH = 14f + (hash % 24)
                    val distOut = halfW + 7.2f + (hash % 4) * 1.4f
                    // Left tower
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, cx - distOut, cy, z)
                    Matrix.scaleM(modelMat, 0, bW, bH, 10f)
                    drawMesh(buildingMesh, modelMat, useTex = true, texId = bTex, emissive = if (tod == TimeOfDay.NIGHT) 0.24f else 0f)
                    // Right tower
                    val bH2 = 12f + ((hash * 3) % 26)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, cx + distOut, cy, z)
                    Matrix.scaleM(modelMat, 0, bW, bH2, 10f)
                    drawMesh(buildingMesh, modelMat, useTex = true, texId = bTex, emissive = if (tod == TimeOfDay.NIGHT) 0.24f else 0f)
                }
                EnvironmentType.HIGHWAY -> {
                    // Sparse pines & distant rolling blocks + occasional overhead gantry
                    if (hash % 2 == 0) {
                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, cx - halfW - 5.5f - (hash % 6), cy, z)
                        Matrix.scaleM(modelMat, 0, 1.15f, 1.25f, 1.15f)
                        drawMesh(pineMesh, modelMat)
                    } else {
                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, cx + halfW + 6.0f + (hash % 6), cy, z)
                        Matrix.scaleM(modelMat, 0, 1.2f, 1.3f, 1.2f)
                        drawMesh(pineMesh, modelMat)
                    }
                    if (kotlin.math.abs(idx) % 7 == 0) {
                        drawOverheadGantry(cx, cy, z, halfW + 0.8f)
                    }
                }
                EnvironmentType.MOUNTAIN -> {
                    // Dramatic alpine pine trees & rocky cliffs
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, cx - halfW - 4.2f - (hash % 3), cy - 0.3f, z)
                    val s1 = 1.0f + (hash % 4) * 0.18f
                    Matrix.scaleM(modelMat, 0, s1, s1 * 1.15f, s1)
                    drawMesh(pineMesh, modelMat)

                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, cx + halfW + 4.4f + ((hash + 1) % 3), cy - 0.3f, z)
                    Matrix.scaleM(modelMat, 0, 1.1f, 1.25f, 1.1f)
                    drawMesh(pineMesh, modelMat)

                    if (hash % 3 == 0) {
                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, cx - halfW - 11.5f, cy - 0.5f, z)
                        Matrix.scaleM(modelMat, 0, 1.8f, 1.7f + (hash % 3) * 0.4f, 1.8f)
                        drawMesh(rockMesh, modelMat)

                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, cx + halfW + 12f, cy - 0.5f, z)
                        Matrix.scaleM(modelMat, 0, 1.7f, 1.9f, 1.7f)
                        drawMesh(rockMesh, modelMat)
                    }
                }
            }
        }
    }

    private fun drawOverheadGantry(cx: Float, cy: Float, z: Float, spanHalf: Float) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx - spanHalf, cy, z)
        drawMesh(archPillarMesh, modelMat)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx + spanHalf, cy, z)
        drawMesh(archPillarMesh, modelMat)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx, cy + 7.4f, z)
        Matrix.scaleM(modelMat, 0, spanHalf * 2.1f, 1.1f, 0.5f)
        drawMesh(buildingMesh, modelMat, tintR = 0.08f, tintG = 0.42f, tintB = 0.32f, emissive = 0.12f)
    }

    private fun drawCheckpointArch(z: Float, env: EnvironmentType) {
        val cx = RoadMath.centerX(z, env)
        val cy = RoadMath.elevationY(z, env)
        val spanHalf = env.roadHalfWidth + 0.6f
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx - spanHalf, cy, z)
        drawMesh(archPillarMesh, modelMat, emissive = 0.38f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx + spanHalf, cy, z)
        drawMesh(archPillarMesh, modelMat, emissive = 0.38f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx, cy + 7.2f, z)
        Matrix.scaleM(modelMat, 0, spanHalf * 2.1f, 1.5f, 0.45f)
        drawMesh(buildingMesh, modelMat, useTex = true, texId = textures.checkpointTex, emissive = 0.55f)
    }

    private fun drawCoins(env: EnvironmentType) {
        for (coin in world.coinPool) {
            if (!coin.active) continue
            val cx = RoadMath.centerX(coin.worldZ, env) + coin.lateralOffset
            val cy = RoadMath.elevationY(coin.worldZ, env) + 1.05f + sin(coin.spin * 0.7f) * 0.18f
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, cx, cy, coin.worldZ)
            Matrix.rotateM(modelMat, 0, Math.toDegrees(coin.spin.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, 90f, 0f, 1f, 0f)
            drawMesh(coinMesh, modelMat, metallic = 0.96f, emissive = 0.25f)
        }
    }

    private fun drawTraffic(env: EnvironmentType, tod: TimeOfDay) {
        for (car in world.trafficPool) {
            if (!car.active) continue
            val wx = RoadMath.centerX(car.worldZ, env) + car.lateralOffset
            val wy = RoadMath.elevationY(car.worldZ, env)
            val slopeYaw = -Math.toDegrees(kotlin.math.atan(RoadMath.slopeDxDz(car.worldZ, env).toDouble())).toFloat()

            drawCarShadow(wx, wy + 0.03f, car.worldZ, car.type.halfW * 2.5f, car.type.halfL * 2.3f, slopeYaw)

            val pack = when (car.type) {
                TrafficType.SEDAN -> sedanPack
                TrafficType.SUV -> suvPack
                TrafficType.TRUCK -> truckPack
            }
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, wx, wy, car.worldZ)
            Matrix.rotateM(modelMat, 0, slopeYaw, 0f, 1f, 0f)

            drawMesh(
                pack.bodyPaintMesh, modelMat,
                tintR = rgbToR(car.colorRgb),
                tintG = rgbToG(car.colorRgb),
                tintB = rgbToB(car.colorRgb),
                metallic = 0.55f
            )
            drawMesh(pack.trimMesh, modelMat, metallic = 0.45f)
            val tailGlow = if (car.braking) 1.55f else if (tod == TimeOfDay.NIGHT) 0.72f else 0.25f
            drawMesh(pack.brakeLightsMesh, modelMat, emissive = tailGlow)
        }
    }

    private fun drawPlayerCar(
        x: Float, y: Float, z: Float,
        yawDeg: Float, pitchDeg: Float, rollDeg: Float,
        brakeGlow: Float
    ) {
        val spec = world.carSpec
        val shape = spec.bodyShape
        val pack = carPacks[spec.id] ?: return

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, rollDeg, 0f, 0f, 1f)

        // Painted body
        drawMesh(
            pack.bodyPaintMesh, modelMat,
            tintR = rgbToR(world.carPaintRgb),
            tintG = rgbToG(world.carPaintRgb),
            tintB = rgbToB(world.carPaintRgb),
            metallic = world.carPaintMetallic
        )
        // Trim, glass, headlights, grille, exhaust
        drawMesh(pack.trimMesh, modelMat, metallic = 0.72f)
        // Dynamic LED taillights
        drawMesh(pack.brakeLightsMesh, modelMat, emissive = brakeGlow)
        // Selected spoiler
        spoilerMeshes["${spec.id}_${world.carSpoilerStyle.name}"]?.let { spMesh ->
            drawMesh(spMesh, modelMat, metallic = 0.65f)
        }

        // 4 animated wheels (spinning + front wheels turning!)
        val wMesh = wheelMeshes[world.carWheelStyle] ?: return
        val wheelScaleR = shape.wheelRadius / 0.35f
        val wheelScaleW = shape.wheelWidth / 0.29f
        val halfTrack = shape.width * 0.46f
        val frontZ = -shape.length * 0.31f
        val rearZ = shape.length * 0.31f
        val spinDeg = Math.toDegrees(-world.playerWheelSpin.toDouble()).toFloat()
        val steerDeg = Math.toDegrees(-world.playerSteerAngle.toDouble()).toFloat()

        val wheelCoords = arrayOf(
            floatArrayOf(-halfTrack, shape.wheelRadius, frontZ, 1f),
            floatArrayOf(halfTrack, shape.wheelRadius, frontZ, 1f),
            floatArrayOf(-halfTrack, shape.wheelRadius, rearZ, 0f),
            floatArrayOf(halfTrack, shape.wheelRadius, rearZ, 0f)
        )
        for (wc in wheelCoords) {
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, wc[0], wc[1], wc[2])
            if (wc[3] > 0.5f) Matrix.rotateM(tmpMat, 0, steerDeg, 0f, 1f, 0f)
            Matrix.rotateM(tmpMat, 0, spinDeg, 1f, 0f, 0f)
            Matrix.scaleM(tmpMat, 0, wheelScaleW, wheelScaleR, wheelScaleR)
            Matrix.multiplyMM(subMat, 0, modelMat, 0, tmpMat, 0)
            drawMesh(wMesh, subMat, metallic = 0.78f)
        }
    }

    private fun drawCarShadow(x: Float, y: Float, z: Float, sx: Float, sz: Float, yawDeg: Float) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, sx, 1f, sz)
        drawSprite(unitQuad, modelMat, textures.softBlobTex, 0.0f, 0.0f, 0.0f, 0.62f)
    }

    private fun drawParticles() {
        val limit = world.graphicsQuality.maxParticles.coerceAtMost(world.particlePool.size)
        for (i in 0 until limit) {
            val p = world.particlePool[i]
            if (!p.active) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            val a = p.alpha * (1f - t)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMat, 0, p.size, p.size, p.size)
            drawSprite(billboardQuad, modelMat, textures.softBlobTex, p.r, p.g, p.b, a)
        }
    }

    private fun bindMainShader(
        eyeX: Float, eyeY: Float, eyeZ: Float,
        lightX: Float, lightY: Float, lightZ: Float,
        lightR: Float, lightG: Float, lightB: Float,
        ambR: Float, ambG: Float, ambB: Float,
        fogR: Float, fogG: Float, fogB: Float,
        fogDensity: Float
    ) {
        GLES20.glUseProgram(mainShader.programId)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUniform3f(mainShader.uCameraPos, eyeX, eyeY, eyeZ)
        GLES20.glUniform3f(mainShader.uLightDir, lightX, lightY, lightZ)
        GLES20.glUniform3f(mainShader.uLightColor, lightR, lightG, lightB)
        GLES20.glUniform3f(mainShader.uAmbientColor, ambR, ambG, ambB)
        GLES20.glUniform3f(mainShader.uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(mainShader.uFogDensity, fogDensity)
    }

    private fun drawMesh(
        mesh: GlMesh,
        mMat: FloatArray,
        tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f,
        useTex: Boolean = false,
        texId: Int = 0,
        metallic: Float = 0.25f,
        emissive: Float = 0f,
        uvScaleX: Float = 1f,
        uvScaleY: Float = 1f
    ) {
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, mMat, 0)
        GLES20.glUniformMatrix4fv(mainShader.uMvp, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(mainShader.uModel, 1, false, mMat, 0)
        GLES20.glUniform4f(mainShader.uTint, tintR, tintG, tintB, 1f)
        GLES20.glUniform1f(mainShader.uUseTexture, if (useTex) 1f else 0f)
        GLES20.glUniform1f(mainShader.uMetallic, metallic)
        GLES20.glUniform1f(mainShader.uEmissive, emissive)
        GLES20.glUniform2f(mainShader.uUvScale, uvScaleX, uvScaleY)
        if (useTex && texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(mainShader.uTexture, 0)
        }
        mesh.bindAndDraw(mainShader)
    }

    private fun drawBuffer(
        buf: FloatBuffer,
        vertexCount: Int,
        mMat: FloatArray,
        useTex: Boolean,
        texId: Int = 0,
        metallic: Float = 0.1f
    ) {
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, mMat, 0)
        GLES20.glUniformMatrix4fv(mainShader.uMvp, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(mainShader.uModel, 1, false, mMat, 0)
        GLES20.glUniform4f(mainShader.uTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(mainShader.uUseTexture, if (useTex) 1f else 0f)
        GLES20.glUniform1f(mainShader.uMetallic, metallic)
        GLES20.glUniform1f(mainShader.uEmissive, 0f)
        GLES20.glUniform2f(mainShader.uUvScale, 1f, 1f)
        if (useTex && texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(mainShader.uTexture, 0)
        }

        val stride = GlMesh.STRIDE_BYTES
        buf.position(0)
        GLES20.glEnableVertexAttribArray(mainShader.aPos)
        GLES20.glVertexAttribPointer(mainShader.aPos, 3, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(3)
        GLES20.glEnableVertexAttribArray(mainShader.aNormal)
        GLES20.glVertexAttribPointer(mainShader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(6)
        GLES20.glEnableVertexAttribArray(mainShader.aUv)
        GLES20.glVertexAttribPointer(mainShader.aUv, 2, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(8)
        GLES20.glEnableVertexAttribArray(mainShader.aColor)
        GLES20.glVertexAttribPointer(mainShader.aColor, 3, GLES20.GL_FLOAT, false, stride, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun drawSprite(mesh: GlMesh, mMat: FloatArray, texId: Int, r: Float, g: Float, b: Float, a: Float) {
        GLES20.glUseProgram(spriteShader.programId)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, mMat, 0)
        GLES20.glUniformMatrix4fv(spriteShader.uMvp, 1, false, mvpMat, 0)
        GLES20.glUniform4f(spriteShader.uColor, r, g, b, a)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(spriteShader.uTexture, 0)

        val buf = mesh.buffer
        val stride = GlMesh.STRIDE_BYTES
        buf.position(0)
        GLES20.glEnableVertexAttribArray(spriteShader.aPos)
        GLES20.glVertexAttribPointer(spriteShader.aPos, 3, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(6)
        GLES20.glEnableVertexAttribArray(spriteShader.aUv)
        GLES20.glVertexAttribPointer(spriteShader.aUv, 2, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(spriteShader.aPos)
        GLES20.glDisableVertexAttribArray(spriteShader.aUv)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        // Restore main shader
        GLES20.glUseProgram(mainShader.programId)
    }

    private fun pushVert(
        buf: FloatBuffer,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float
    ) {
        buf.put(x); buf.put(y); buf.put(z)
        buf.put(nx); buf.put(ny); buf.put(nz)
        buf.put(u); buf.put(v)
        buf.put(r); buf.put(g); buf.put(b)
    }

    private data class SkyPalette(
        val top: FloatArray,
        val horizon: FloatArray,
        val ground: FloatArray,
        val sunColor: FloatArray,
        val sunPos: FloatArray
    )
}
