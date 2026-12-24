package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.data.EnvironmentType
import kotlin.random.Random

/**
 * Generates high-contrast procedural OpenGL textures (asphalt roads, skyscraper glass facades,
 * showroom tiled floor, and soft radial shadow/smoke sprites) so the game runs 100% offline.
 */
class TextureFactory {
    val cityRoadTex: Int
    val highwayRoadTex: Int
    val mountainRoadTex: Int
    val buildingNightTex: Int
    val buildingDayTex: Int
    val showroomFloorTex: Int
    val softBlobTex: Int
    val checkpointTex: Int

    init {
        cityRoadTex = uploadBitmap(createRoadBitmap(EnvironmentType.CITY))
        highwayRoadTex = uploadBitmap(createRoadBitmap(EnvironmentType.HIGHWAY))
        mountainRoadTex = uploadBitmap(createRoadBitmap(EnvironmentType.MOUNTAIN))
        buildingNightTex = uploadBitmap(createBuildingBitmap(night = true))
        buildingDayTex = uploadBitmap(createBuildingBitmap(night = false))
        showroomFloorTex = uploadBitmap(createShowroomBitmap())
        softBlobTex = uploadBitmap(createSoftBlobBitmap(), clamp = true)
        checkpointTex = uploadBitmap(createCheckpointBitmap())
    }

    fun roadTextureFor(env: EnvironmentType): Int = when (env) {
        EnvironmentType.CITY -> cityRoadTex
        EnvironmentType.HIGHWAY -> highwayRoadTex
        EnvironmentType.MOUNTAIN -> mountainRoadTex
    }

    fun release() {
        val ids = intArrayOf(
            cityRoadTex, highwayRoadTex, mountainRoadTex,
            buildingNightTex, buildingDayTex, showroomFloorTex,
            softBlobTex, checkpointTex
        )
        GLES20.glDeleteTextures(ids.size, ids, 0)
    }

    private fun uploadBitmap(bmp: Bitmap, clamp: Boolean = false): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (clamp) GLES20.GL_CLAMP_TO_EDGE else GLES20.GL_REPEAT
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun createRoadBitmap(env: EnvironmentType): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val base = when (env) {
            EnvironmentType.CITY -> Color.rgb(34, 38, 48)
            EnvironmentType.HIGHWAY -> Color.rgb(46, 49, 56)
            EnvironmentType.MOUNTAIN -> Color.rgb(52, 54, 58)
        }
        canvas.drawColor(base)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(env.ordinal * 919 + 42)
        // Subtle asphalt grain + tire wear tracks
        for (i in 0 until 2600) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val tone = rng.nextInt(-18, 19)
            paint.color = Color.rgb(
                (Color.red(base) + tone).coerceIn(0, 255),
                (Color.green(base) + tone).coerceIn(0, 255),
                (Color.blue(base) + tone).coerceIn(0, 255)
            )
            canvas.drawRect(x, y, x + 2.5f, y + 4.5f, paint)
        }

        // Shoulder bands
        val shoulderWidth = size * 0.085f
        paint.color = when (env) {
            EnvironmentType.CITY -> Color.rgb(72, 78, 92)
            EnvironmentType.HIGHWAY -> Color.rgb(92, 92, 96)
            EnvironmentType.MOUNTAIN -> Color.rgb(106, 98, 88)
        }
        canvas.drawRect(0f, 0f, shoulderWidth, size.toFloat(), paint)
        canvas.drawRect(size - shoulderWidth, 0f, size.toFloat(), size.toFloat(), paint)

        // Rumble strips for racing feedback
        val stripCount = 8
        val stripH = size.toFloat() / stripCount
        for (s in 0 until stripCount) {
            paint.color = if (s % 2 == 0) {
                if (env == EnvironmentType.CITY) Color.rgb(230, 42, 62) else Color.rgb(225, 225, 225)
            } else {
                Color.rgb(238, 240, 244)
            }
            if (env == EnvironmentType.HIGHWAY && s % 2 == 1) {
                paint.color = Color.rgb(230, 155, 28)
            }
            canvas.drawRect(shoulderWidth - 10f, s * stripH, shoulderWidth + 2f, (s + 1) * stripH, paint)
            canvas.drawRect(size - shoulderWidth - 2f, s * stripH, size - shoulderWidth + 10f, (s + 1) * stripH, paint)
        }

        // Crisp lane markings
        val usable = size - shoulderWidth * 2f
        val laneW = usable / env.laneCount
        val center = size * 0.5f

        // Center double line
        paint.color = Color.rgb(248, 198, 48)
        if (env == EnvironmentType.MOUNTAIN) {
            canvas.drawRect(center - 6f, 0f, center - 2f, size.toFloat(), paint)
            canvas.drawRect(center + 2f, 0f, center + 6f, size.toFloat(), paint)
        } else {
            canvas.drawRect(center - 9f, 0f, center - 3.5f, size.toFloat(), paint)
            canvas.drawRect(center + 3.5f, 0f, center + 9f, size.toFloat(), paint)
        }

        // Dashed lane dividers
        paint.color = Color.rgb(234, 240, 248)
        for (i in 1 until env.laneCount) {
            val lx = shoulderWidth + laneW * i
            if (kotlin.math.abs(lx - center) < 12f) continue
            for (d in 0 until 4) {
                val y0 = d * (size / 4f) + 22f
                canvas.drawRect(lx - 4f, y0, lx + 4f, y0 + 68f, paint)
            }
        }
        return bmp
    }

    private fun createBuildingBitmap(night: Boolean): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (night) Color.rgb(18, 22, 34) else Color.rgb(92, 108, 128))
        val paint = Paint()
        val rng = Random(if (night) 777 else 333)
        val cols = 6
        val rows = 10
        val padX = 10f
        val padY = 8f
        val cellW = size.toFloat() / cols
        val cellH = size.toFloat() / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val lit = rng.nextFloat() < (if (night) 0.56f else 0.72f)
                paint.color = if (night) {
                    if (lit) {
                        when (rng.nextInt(4)) {
                            0 -> Color.rgb(255, 222, 150)
                            1 -> Color.rgb(120, 226, 255)
                            2 -> Color.rgb(255, 195, 130)
                            else -> Color.rgb(210, 235, 255)
                        }
                    } else {
                        Color.rgb(28, 36, 52)
                    }
                } else {
                    if (lit) Color.rgb(182, 212, 238) else Color.rgb(122, 146, 172)
                }
                canvas.drawRect(
                    c * cellW + padX * 0.6f,
                    r * cellH + padY * 0.6f,
                    (c + 1) * cellW - padX * 0.6f,
                    (r + 1) * cellH - padY * 0.6f,
                    paint
                )
            }
        }
        return bmp
    }

    private fun createShowroomBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(17, 21, 32))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(28, 36, 54)
        paint.strokeWidth = 3f
        val step = 32f
        var p = 0f
        while (p <= size) {
            canvas.drawLine(p, 0f, p, size.toFloat(), paint)
            canvas.drawLine(0f, p, size.toFloat(), p, paint)
            p += step
        }
        paint.color = Color.argb(65, 0, 216, 255)
        paint.strokeWidth = 2f
        canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, paint)
        canvas.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), paint)
        return bmp
    }

    private fun createSoftBlobBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(
                Color.argb(255, 255, 255, 255),
                Color.argb(175, 255, 255, 255),
                Color.argb(45, 255, 255, 255),
                Color.argb(0, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        return bmp
    }

    private fun createCheckpointBitmap(): Bitmap {
        val w = 256
        val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(12, 18, 30))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 8) {
            paint.color = if (i % 2 == 0) Color.rgb(0, 224, 255) else Color.rgb(235, 38, 64)
            canvas.drawRect(i * 32f, 0f, i * 32f + 16f, h.toFloat(), paint)
        }
        return bmp
    }
}
