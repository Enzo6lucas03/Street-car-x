package com.example.engine

import com.example.data.EnvironmentType
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Single source of truth for procedural road geometry so physics, traffic AI,
 * collectibles, scenery, and rendered road strips stay perfectly synchronized.
 * Forward travel direction is -Z.
 */
object RoadMath {

    fun centerX(z: Float, env: EnvironmentType): Float {
        return when (env) {
            EnvironmentType.CITY -> {
                sin(z * 0.0042f) * 8.5f + sin(z * 0.0017f) * 5.0f
            }
            EnvironmentType.HIGHWAY -> {
                sin(z * 0.0030f) * 14.0f + cos(z * 0.0013f) * 6.5f
            }
            EnvironmentType.MOUNTAIN -> {
                sin(z * 0.0085f) * 16.5f + sin(z * 0.0038f) * 10.0f
            }
        }
    }

    fun elevationY(z: Float, env: EnvironmentType): Float {
        return when (env) {
            EnvironmentType.CITY -> 0f
            EnvironmentType.HIGHWAY -> {
                (sin(z * 0.0045f) * 1.4f + sin(z * 0.0019f) * 0.9f)
            }
            EnvironmentType.MOUNTAIN -> {
                (sin(z * 0.0062f) * 3.8f + cos(z * 0.0029f) * 2.2f)
            }
        }
    }

    fun slopeDxDz(z: Float, env: EnvironmentType): Float {
        val dz = 0.5f
        return (centerX(z - dz, env) - centerX(z + dz, env)) / (2f * dz)
    }

    fun slopeDyDz(z: Float, env: EnvironmentType): Float {
        val dz = 0.5f
        return (elevationY(z - dz, env) - elevationY(z + dz, env)) / (2f * dz)
    }

    fun laneOffsetX(laneIndex: Int, env: EnvironmentType): Float {
        val usable = env.roadHalfWidth * 1.66f
        val laneWidth = usable / env.laneCount
        val start = -usable * 0.5f + laneWidth * 0.5f
        return start + laneIndex.coerceIn(0, env.laneCount - 1) * laneWidth
    }

    fun laneWidth(env: EnvironmentType): Float = (env.roadHalfWidth * 1.66f) / env.laneCount
}

fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

fun damp(current: Float, target: Float, lambda: Float, dt: Float): Float {
    return lerp(current, target, 1f - exp(-lambda * dt.coerceIn(0f, 0.2f)))
}

fun rgbToR(rgb: Int): Float = ((rgb shr 16) and 0xFF) / 255f
fun rgbToG(rgb: Int): Float = ((rgb shr 8) and 0xFF) / 255f
fun rgbToB(rgb: Int): Float = (rgb and 0xFF) / 255f
