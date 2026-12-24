package com.example.engine

import android.opengl.GLES20
import com.example.data.CarBodyShape
import com.example.data.SpoilerStyle
import com.example.data.WheelStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Packed interleaved vertex buffer:
 * [px, py, pz, nx, ny, nz, u, v, r, g, b] (11 floats per vertex).
 */
class GlMesh(data: FloatArray, val vertexCount: Int) {
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

    fun bindAndDraw(shader: MainShader) {
        val stride = STRIDE_BYTES
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPos)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aUv)
        GLES20.glVertexAttribPointer(shader.aUv, 2, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(8)
        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 11
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(1024)

    fun vert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float
    ) {
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        data.add(x); data.add(y); data.add(z)
        data.add(nx / len); data.add(ny / len); data.add(nz / len)
        data.add(u); data.add(v)
        data.add(r); data.add(g); data.add(b)
    }

    fun tri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Float, g: Float, b: Float,
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 1f, v1: Float = 0f,
        u2: Float = 0.5f, v2: Float = 1f
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        vert(x0, y0, z0, nx, ny, nz, u0, v0, r, g, b)
        vert(x1, y1, z1, nx, ny, nz, u1, v1, r, g, b)
        vert(x2, y2, z2, nx, ny, nz, u2, v2, r, g, b)
    }

    fun quad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 1f, v1: Float = 1f
    ) {
        tri(x0, y0, z0, x1, y1, z1, x2, y2, z2, r, g, b, u0, v0, u1, v0, u1, v1)
        tri(x0, y0, z0, x2, y2, z2, x3, y3, z3, r, g, b, u0, v0, u1, v1, u0, v1)
    }

    fun box(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        topTaperX: Float = 0f,
        topTaperZ: Float = 0f
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val tx = (hx - topTaperX).coerceAtLeast(0.02f)
        val tz = (hz - topTaperZ).coerceAtLeast(0.02f)

        val bx0 = cx - hx; val bx1 = cx + hx
        val tx0 = cx - tx; val tx1 = cx + tx
        val by = cy - hy; val ty = cy + hy
        val bz0 = cz - hz; val bz1 = cz + hz
        val tz0 = cz - tz; val tz1 = cz + tz

        // Front (-Z)
        quad(bx1, by, bz0, bx0, by, bz0, tx0, ty, tz0, tx1, ty, tz0, r, g, b)
        // Back (+Z)
        quad(bx0, by, bz1, bx1, by, bz1, tx1, ty, tz1, tx0, ty, tz1, r, g, b)
        // Left (-X)
        quad(bx0, by, bz0, bx0, by, bz1, tx0, ty, tz1, tx0, ty, tz0, r, g, b)
        // Right (+X)
        quad(bx1, by, bz1, bx1, by, bz0, tx1, ty, tz0, tx1, ty, tz1, r, g, b)
        // Top (+Y)
        quad(tx0, ty, tz1, tx1, ty, tz1, tx1, ty, tz0, tx0, ty, tz0, r, g, b)
        // Bottom (-Y)
        quad(bx0, by, bz0, bx1, by, bz0, bx1, by, bz1, bx0, by, bz1, r * 0.55f, g * 0.55f, b * 0.55f)
    }

    fun cylinderX(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, segs: Int, r: Float, g: Float, b: Float) {
        val hw = width * 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2.0 * PI).toFloat()
            val a1 = ((i + 1).toFloat() / segs) * (2.0 * PI).toFloat()
            val y0 = cy + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val y1 = cy + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            quad(
                cx - hw, y0, z0,
                cx + hw, y0, z0,
                cx + hw, y1, z1,
                cx - hw, y1, z1,
                r, g, b
            )
            // Outer caps
            tri(cx + hw, cy, cz, cx + hw, y0, z0, cx + hw, y1, z1, r * 0.85f, g * 0.85f, b * 0.85f)
            tri(cx - hw, cy, cz, cx - hw, y1, z1, cx - hw, y0, z0, r * 0.85f, g * 0.85f, b * 0.85f)
        }
    }

    fun cylinderY(cx: Float, cy: Float, cz: Float, rBottom: Float, rTop: Float, height: Float, segs: Int, r: Float, g: Float, b: Float) {
        val y0 = cy; val y1 = cy + height
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2.0 * PI).toFloat()
            val a1 = ((i + 1).toFloat() / segs) * (2.0 * PI).toFloat()
            val x0b = cx + cos(a0) * rBottom; val z0b = cz + sin(a0) * rBottom
            val x1b = cx + cos(a1) * rBottom; val z1b = cz + sin(a1) * rBottom
            val x0t = cx + cos(a0) * rTop; val z0t = cz + sin(a0) * rTop
            val x1t = cx + cos(a1) * rTop; val z1t = cz + sin(a1) * rTop
            quad(x0b, y0, z0b, x1b, y0, z1b, x1t, y1, z1t, x0t, y1, z0t, r, g, b)
        }
    }

    fun build(): GlMesh {
        val arr = FloatArray(data.size)
        for (i in data.indices) arr[i] = data[i]
        return GlMesh(arr, data.size / GlMesh.FLOATS_PER_VERTEX)
    }
}

data class CarMeshPack(
    val bodyPaintMesh: GlMesh,     // Tinted dynamically by chosen paint color!
    val trimMesh: GlMesh,          // Glass, grille, vents, diffuser, exhausts, headlights
    val brakeLightsMesh: GlMesh    // Emissive taillights that glow brighter on braking
)

object MeshFactory {

    /**
     * Generates a sleek multi-part 3D sports car oriented toward -Z.
     */
    fun buildCarPack(shape: CarBodyShape): CarMeshPack {
        val paint = MeshBuilder()
        val trim = MeshBuilder()
        val brakes = MeshBuilder()

        val w = shape.width
        val l = shape.length
        val gc = shape.groundClearance
        val bh = shape.bodyHeight
        val ch = shape.cabinHeight

        // Main lower chassis shell (sculpted tapered body)
        paint.box(0f, gc + bh * 0.5f, 0f, w, bh, l, 1f, 1f, 1f, topTaperX = shape.noseTaper * 0.35f, topTaperZ = 0.08f)

        // Tapered sculpted front hood
        val hoodLen = l * 0.36f
        paint.box(
            0f, gc + bh - shape.hoodSlope * 0.25f, -l * 0.29f,
            w * 0.92f, bh * 0.42f, hoodLen,
            0.97f, 0.97f, 0.97f,
            topTaperX = shape.noseTaper * 0.72f, topTaperZ = 0.14f
        )

        // Flared wheel arches / fenders (gives authentic sports-car stance!)
        val fZ = -l * 0.31f
        val rZ = l * 0.31f
        val archW = 0.16f
        paint.box(-w * 0.47f, gc + bh * 0.58f, fZ, archW, bh * 0.62f, shape.wheelRadius * 2.1f, 0.95f, 0.95f, 0.95f, 0.03f, 0.10f)
        paint.box(w * 0.47f, gc + bh * 0.58f, fZ, archW, bh * 0.62f, shape.wheelRadius * 2.1f, 0.95f, 0.95f, 0.95f, 0.03f, 0.10f)
        paint.box(-w * 0.48f, gc + bh * 0.62f, rZ, archW + 0.03f, bh * 0.66f, shape.wheelRadius * 2.2f, 0.95f, 0.95f, 0.95f, 0.03f, 0.10f)
        paint.box(w * 0.48f, gc + bh * 0.62f, rZ, archW + 0.03f, bh * 0.66f, shape.wheelRadius * 2.2f, 0.95f, 0.95f, 0.95f, 0.03f, 0.10f)

        // Rear deck / engine cover
        paint.box(0f, gc + bh + 0.04f, l * 0.31f, w * 0.90f, 0.12f, l * 0.34f, 0.94f, 0.94f, 0.94f, 0.08f, 0.08f)

        // Roof panel (paint-matched)
        val cabY = gc + bh + ch * 0.5f
        val roofW = w * 0.72f
        val roofL = shape.cabinLength * 0.56f
        paint.box(0f, gc + bh + ch - 0.02f, shape.cabinOffsetZ + 0.08f, roofW, 0.07f, roofL, 1f, 1f, 1f, 0.04f, 0.04f)

        // Side mirrors (sport blades)
        paint.box(-w * 0.54f, gc + bh + 0.12f, shape.cabinOffsetZ - shape.cabinLength * 0.25f, 0.16f, 0.08f, 0.14f, 0.92f, 0.92f, 0.92f)
        paint.box(w * 0.54f, gc + bh + 0.12f, shape.cabinOffsetZ - shape.cabinLength * 0.25f, 0.16f, 0.08f, 0.14f, 0.92f, 0.92f, 0.92f)

        // Hood scoop for Muscle GT
        if (shape.hasHoodScoop) {
            trim.box(0f, gc + bh + 0.08f, -l * 0.26f, 0.52f, 0.14f, 0.68f, 0.10f, 0.11f, 0.14f, 0.05f, 0.12f)
            trim.box(0f, gc + bh + 0.09f, -l * 0.35f, 0.44f, 0.08f, 0.08f, 0.03f, 0.03f, 0.04f)
        }

        // Twin racing stripes (dark carbon / silver contrast)
        if (shape.hasTwinStripes) {
            trim.box(-0.18f, gc + bh + 0.03f, -l * 0.29f, 0.14f, 0.03f, l * 0.35f, 0.95f, 0.96f, 0.98f)
            trim.box(0.18f, gc + bh + 0.03f, -l * 0.29f, 0.14f, 0.03f, l * 0.35f, 0.95f, 0.96f, 0.98f)
            trim.box(-0.18f, gc + bh + ch + 0.02f, shape.cabinOffsetZ + 0.08f, 0.13f, 0.02f, roofL * 0.95f, 0.95f, 0.96f, 0.98f)
            trim.box(0.18f, gc + bh + ch + 0.02f, shape.cabinOffsetZ + 0.08f, 0.13f, 0.02f, roofL * 0.95f, 0.95f, 0.96f, 0.98f)
        }

        // Glass cabin greenhouse (dark tinted reflective canopy)
        trim.box(
            0f, cabY - 0.03f, shape.cabinOffsetZ,
            w * 0.80f, ch, shape.cabinLength,
            0.09f, 0.13f, 0.20f,
            topTaperX = 0.14f, topTaperZ = 0.46f
        )

        // Front aerodynamic splitter & side skirts
        trim.box(0f, gc + 0.02f, -l * 0.50f, w * 0.98f, 0.06f, 0.28f, 0.08f, 0.09f, 0.11f)
        trim.box(-w * 0.49f, gc + 0.03f, 0f, 0.08f, 0.07f, l * 0.62f, 0.08f, 0.09f, 0.11f)
        trim.box(w * 0.49f, gc + 0.03f, 0f, 0.08f, 0.07f, l * 0.62f, 0.08f, 0.09f, 0.11f)

        // Front aggressive intake grille
        trim.box(0f, gc + bh * 0.34f, -l * 0.502f, w * 0.62f, bh * 0.36f, 0.06f, 0.05f, 0.06f, 0.08f)

        // Side air intakes (sporty recess)
        if (shape.hasSideVents) {
            trim.box(-w * 0.502f, gc + bh * 0.52f, l * 0.08f, 0.05f, bh * 0.42f, 0.62f, 0.06f, 0.07f, 0.10f)
            trim.box(w * 0.502f, gc + bh * 0.52f, l * 0.08f, 0.05f, bh * 0.42f, 0.62f, 0.06f, 0.07f, 0.10f)
        }

        // Luxury chrome window beltline trim
        if (shape.hasChromeTrim) {
            trim.box(-w * 0.415f, gc + bh + 0.02f, shape.cabinOffsetZ, 0.04f, 0.04f, shape.cabinLength * 0.94f, 0.85f, 0.88f, 0.94f)
            trim.box(w * 0.415f, gc + bh + 0.02f, shape.cabinOffsetZ, 0.04f, 0.04f, shape.cabinLength * 0.94f, 0.85f, 0.88f, 0.94f)
            trim.box(0f, gc + bh * 0.38f, -l * 0.508f, w * 0.66f, 0.04f, 0.04f, 0.86f, 0.89f, 0.95f)
        }

        // Rear diffuser + twin/quad exhaust pipes
        trim.box(0f, gc + 0.07f, l * 0.49f, w * 0.86f, 0.16f, 0.14f, 0.07f, 0.08f, 0.10f)
        if (shape.hasDiffuserFins) {
            for (fx in listOf(-0.42f, -0.14f, 0.14f, 0.42f)) {
                trim.box(fx, gc + 0.09f, l * 0.52f, 0.04f, 0.18f, 0.16f, 0.10f, 0.12f, 0.15f)
            }
        }
        // Exhaust tips
        trim.box(-0.56f, gc + 0.10f, l * 0.52f, 0.13f, 0.09f, 0.12f, 0.72f, 0.76f, 0.82f)
        trim.box(0.56f, gc + 0.10f, l * 0.52f, 0.13f, 0.09f, 0.12f, 0.72f, 0.76f, 0.82f)

        // Bright sharp LED headlights
        trim.box(-w * 0.34f, gc + bh * 0.68f, -l * 0.495f, 0.36f, 0.09f, 0.09f, 0.92f, 0.98f, 1.0f)
        trim.box(w * 0.34f, gc + bh * 0.68f, -l * 0.495f, 0.36f, 0.09f, 0.09f, 0.92f, 0.98f, 1.0f)

        // Full-width cyber LED tail light bar (separate emissive mesh for dynamic brake brightness!)
        brakes.box(-w * 0.32f, gc + bh * 0.72f, l * 0.502f, 0.48f, 0.10f, 0.06f, 1.0f, 0.12f, 0.18f)
        brakes.box(w * 0.32f, gc + bh * 0.72f, l * 0.502f, 0.48f, 0.10f, 0.06f, 1.0f, 0.12f, 0.18f)
        brakes.box(0f, gc + bh * 0.72f, l * 0.504f, w * 0.42f, 0.05f, 0.05f, 0.95f, 0.08f, 0.14f)

        return CarMeshPack(
            bodyPaintMesh = paint.build(),
            trimMesh = trim.build(),
            brakeLightsMesh = brakes.build()
        )
    }

    fun buildWheelMesh(radius: Float, width: Float, style: WheelStyle): GlMesh {
        val b = MeshBuilder()
        // Dark rubber tire
        b.cylinderX(0f, 0f, 0f, radius, width, 16, 0.11f, 0.11f, 0.13f)
        // Metallic rim color per style
        val (rr, rg, rb) = when (style) {
            WheelStyle.STANDARD -> Triple(0.76f, 0.80f, 0.86f)
            WheelStyle.SPLIT_FIVE -> Triple(0.92f, 0.94f, 0.98f)
            WheelStyle.DEEP_GOLD -> Triple(0.92f, 0.74f, 0.28f)
            WheelStyle.CARBON_AERO -> Triple(0.18f, 0.22f, 0.28f)
        }
        val rimR = radius * 0.68f
        b.cylinderX(0f, 0f, 0f, rimR, width + 0.02f, 12, rr * 0.45f, rg * 0.45f, rb * 0.45f)
        // Spokes so wheel rotation is unmistakably crisp!
        val spokeCount = when (style) {
            WheelStyle.STANDARD -> 5
            WheelStyle.SPLIT_FIVE -> 5
            WheelStyle.DEEP_GOLD -> 6
            WheelStyle.CARBON_AERO -> 4
        }
        val spokeThick = if (style == WheelStyle.CARBON_AERO) 0.11f else 0.065f
        for (i in 0 until spokeCount) {
            val ang = (i.toFloat() / spokeCount) * (2f * PI.toFloat())
            val sy = cos(ang) * rimR * 0.45f
            val sz = sin(ang) * rimR * 0.45f
            b.box(width * 0.50f + 0.01f, sy, sz, 0.04f, spokeThick, rimR * 0.82f, rr, rg, rb)
            b.box(-width * 0.50f - 0.01f, sy, sz, 0.04f, spokeThick, rimR * 0.82f, rr, rg, rb)
        }
        // Bright crimson brake caliper accent inside rim
        b.box(width * 0.35f, radius * 0.32f, 0f, 0.07f, 0.12f, 0.14f, 0.95f, 0.16f, 0.22f)
        b.box(-width * 0.35f, radius * 0.32f, 0f, 0.07f, 0.12f, 0.14f, 0.95f, 0.16f, 0.22f)
        return b.build()
    }

    fun buildSpoilerMesh(shape: CarBodyShape, style: SpoilerStyle): GlMesh? {
        if (style == SpoilerStyle.NONE) return null
        val b = MeshBuilder()
        val yBase = shape.groundClearance + shape.bodyHeight + 0.10f
        val zRear = shape.length * 0.45f
        val w = shape.width
        when (style) {
            SpoilerStyle.LIP -> {
                b.box(0f, yBase + 0.04f, zRear + 0.04f, w * 0.84f, 0.09f, 0.18f, 0.16f, 0.18f, 0.22f, 0.06f, 0.05f)
            }
            SpoilerStyle.GT_WING -> {
                b.box(-w * 0.24f, yBase + 0.18f, zRear, 0.05f, 0.34f, 0.18f, 0.12f, 0.13f, 0.16f)
                b.box(w * 0.24f, yBase + 0.18f, zRear, 0.05f, 0.34f, 0.18f, 0.12f, 0.13f, 0.16f)
                b.box(0f, yBase + 0.35f, zRear + 0.04f, w * 0.98f, 0.055f, 0.30f, 0.16f, 0.18f, 0.24f)
                b.box(-w * 0.49f, yBase + 0.35f, zRear + 0.05f, 0.04f, 0.20f, 0.34f, 0.92f, 0.16f, 0.24f)
                b.box(w * 0.49f, yBase + 0.35f, zRear + 0.05f, 0.04f, 0.20f, 0.34f, 0.92f, 0.16f, 0.24f)
            }
            SpoilerStyle.CARBON_AERO -> {
                b.box(-w * 0.22f, yBase + 0.24f, zRear - 0.02f, 0.05f, 0.46f, 0.24f, 0.10f, 0.11f, 0.14f)
                b.box(w * 0.22f, yBase + 0.24f, zRear - 0.02f, 0.05f, 0.46f, 0.24f, 0.10f, 0.11f, 0.14f)
                b.box(0f, yBase + 0.46f, zRear + 0.04f, w * 1.12f, 0.06f, 0.38f, 0.11f, 0.13f, 0.17f)
                b.box(0f, yBase + 0.49f, zRear + 0.18f, w * 1.10f, 0.03f, 0.08f, 0.0f, 0.85f, 1.0f)
                b.box(-w * 0.56f, yBase + 0.46f, zRear + 0.06f, 0.04f, 0.28f, 0.44f, 0.0f, 0.85f, 1.0f)
                b.box(w * 0.56f, yBase + 0.46f, zRear + 0.06f, 0.04f, 0.28f, 0.44f, 0.0f, 0.85f, 1.0f)
            }
            SpoilerStyle.NONE -> {}
        }
        return b.build()
    }

    fun buildTrafficSedan(): CarMeshPack {
        val paint = MeshBuilder()
        val trim = MeshBuilder()
        val brakes = MeshBuilder()
        paint.box(0f, 0.54f, 0f, 1.88f, 0.62f, 4.30f, 1f, 1f, 1f, 0.08f, 0.08f)
        trim.box(0f, 1.04f, 0.12f, 1.56f, 0.46f, 2.25f, 0.10f, 0.14f, 0.20f, 0.14f, 0.34f)
        paint.box(0f, 1.29f, 0.14f, 1.32f, 0.07f, 1.55f, 0.96f, 0.96f, 0.96f)
        // Wheels
        for ((wx, wz) in listOf(-0.88f to -1.32f, 0.88f to -1.32f, -0.88f to 1.32f, 0.88f to 1.32f)) {
            trim.cylinderX(wx, 0.33f, wz, 0.33f, 0.24f, 10, 0.12f, 0.12f, 0.14f)
        }
        trim.box(-0.62f, 0.62f, -2.16f, 0.34f, 0.14f, 0.06f, 0.95f, 0.98f, 1.0f)
        trim.box(0.62f, 0.62f, -2.16f, 0.34f, 0.14f, 0.06f, 0.95f, 0.98f, 1.0f)
        brakes.box(-0.62f, 0.66f, 2.16f, 0.40f, 0.14f, 0.06f, 1.0f, 0.12f, 0.16f)
        brakes.box(0.62f, 0.66f, 2.16f, 0.40f, 0.14f, 0.06f, 1.0f, 0.12f, 0.16f)
        return CarMeshPack(paint.build(), trim.build(), brakes.build())
    }

    fun buildTrafficSuv(): CarMeshPack {
        val paint = MeshBuilder()
        val trim = MeshBuilder()
        val brakes = MeshBuilder()
        paint.box(0f, 0.66f, 0f, 2.04f, 0.78f, 4.72f, 1f, 1f, 1f, 0.05f, 0.05f)
        trim.box(0f, 1.34f, 0.30f, 1.78f, 0.62f, 2.86f, 0.09f, 0.13f, 0.18f, 0.10f, 0.22f)
        paint.box(0f, 1.68f, 0.34f, 1.64f, 0.08f, 2.48f, 0.96f, 0.96f, 0.96f)
        for ((wx, wz) in listOf(-0.96f to -1.48f, 0.96f to -1.48f, -0.96f to 1.48f, 0.96f to 1.48f)) {
            trim.cylinderX(wx, 0.39f, wz, 0.39f, 0.28f, 10, 0.11f, 0.11f, 0.13f)
        }
        trim.box(-0.70f, 0.78f, -2.37f, 0.36f, 0.16f, 0.06f, 0.95f, 0.98f, 1.0f)
        trim.box(0.70f, 0.78f, -2.37f, 0.36f, 0.16f, 0.06f, 0.95f, 0.98f, 1.0f)
        brakes.box(-0.72f, 0.88f, 2.37f, 0.42f, 0.18f, 0.06f, 1.0f, 0.12f, 0.16f)
        brakes.box(0.72f, 0.88f, 2.37f, 0.42f, 0.18f, 0.06f, 1.0f, 0.12f, 0.16f)
        return CarMeshPack(paint.build(), trim.build(), brakes.build())
    }

    fun buildTrafficTruck(): CarMeshPack {
        val paint = MeshBuilder()
        val trim = MeshBuilder()
        val brakes = MeshBuilder()
        // Cab
        paint.box(0f, 1.05f, -2.25f, 2.28f, 1.35f, 2.05f, 1f, 1f, 1f, 0.06f, 0.10f)
        trim.box(0f, 1.42f, -2.55f, 2.06f, 0.56f, 1.25f, 0.10f, 0.14f, 0.20f)
        // Cargo box
        trim.box(0f, 1.68f, 1.10f, 2.40f, 2.30f, 4.95f, 0.86f, 0.88f, 0.92f)
        for ((wx, wz) in listOf(-1.08f to -2.2f, 1.08f to -2.2f, -1.08f to 1.8f, 1.08f to 1.8f)) {
            trim.cylinderX(wx, 0.44f, wz, 0.44f, 0.34f, 10, 0.10f, 0.10f, 0.12f)
        }
        trim.box(-0.78f, 0.72f, -3.28f, 0.36f, 0.16f, 0.06f, 1.0f, 0.96f, 0.84f)
        trim.box(0.78f, 0.72f, -3.28f, 0.36f, 0.16f, 0.06f, 1.0f, 0.96f, 0.84f)
        brakes.box(-0.88f, 0.84f, 3.58f, 0.44f, 0.18f, 0.06f, 1.0f, 0.14f, 0.16f)
        brakes.box(0.88f, 0.84f, 3.58f, 0.44f, 0.18f, 0.06f, 1.0f, 0.14f, 0.16f)
        return CarMeshPack(paint.build(), trim.build(), brakes.build())
    }

    fun buildTexturedBox(): GlMesh {
        val b = MeshBuilder()
        val hx = 0.5f; val hy = 1.0f; val hz = 0.5f
        // Front (-Z)
        b.quad(hx, 0f, -hz, -hx, 0f, -hz, -hx, hy, -hz, hx, hy, -hz, 1f, 1f, 1f, 0f, 0f, 1f, 1f)
        // Back (+Z)
        b.quad(-hx, 0f, hz, hx, 0f, hz, hx, hy, hz, -hx, hy, hz, 1f, 1f, 1f, 0f, 0f, 1f, 1f)
        // Left (-X)
        b.quad(-hx, 0f, -hz, -hx, 0f, hz, -hx, hy, hz, -hx, hy, -hz, 1f, 1f, 1f, 0f, 0f, 1f, 1f)
        // Right (+X)
        b.quad(hx, 0f, hz, hx, 0f, -hz, hx, hy, -hz, hx, hy, hz, 1f, 1f, 1f, 0f, 0f, 1f, 1f)
        // Roof
        b.quad(-hx, hy, hz, hx, hy, hz, hx, hy, -hz, -hx, hy, -hz, 0.25f, 0.28f, 0.36f, 0f, 0f, 0.05f, 0.05f)
        return b.build()
    }

    fun buildPineTree(): GlMesh {
        val b = MeshBuilder()
        b.cylinderY(0f, 0f, 0f, 0.32f, 0.20f, 2.2f, 6, 0.38f, 0.24f, 0.14f)
        b.cylinderY(0f, 1.8f, 0f, 1.95f, 0.10f, 3.0f, 7, 0.10f, 0.36f, 0.20f)
        b.cylinderY(0f, 3.4f, 0f, 1.48f, 0.08f, 2.6f, 7, 0.13f, 0.44f, 0.24f)
        b.cylinderY(0f, 4.9f, 0f, 0.98f, 0.04f, 2.1f, 7, 0.17f, 0.52f, 0.28f)
        return b.build()
    }

    fun buildStreetLight(): GlMesh {
        val b = MeshBuilder()
        b.box(0f, 3.6f, 0f, 0.22f, 7.2f, 0.22f, 0.24f, 0.27f, 0.34f)
        b.box(1.1f, 7.1f, 0f, 2.3f, 0.18f, 0.24f, 0.26f, 0.30f, 0.38f)
        b.box(1.9f, 6.95f, 0f, 0.65f, 0.14f, 0.42f, 1.0f, 0.92f, 0.72f)
        return b.build()
    }

    fun buildMountainRock(): GlMesh {
        val b = MeshBuilder()
        b.cylinderY(0f, 0f, 0f, 4.2f, 1.2f, 6.5f, 6, 0.34f, 0.36f, 0.40f)
        b.cylinderY(1.8f, 0f, -0.6f, 2.8f, 0.6f, 4.4f, 6, 0.40f, 0.42f, 0.46f)
        return b.build()
    }

    fun buildCoinMesh(): GlMesh {
        val b = MeshBuilder()
        b.cylinderX(0f, 0f, 0f, 0.62f, 0.16f, 14, 1.0f, 0.80f, 0.14f)
        b.cylinderX(0f, 0f, 0f, 0.42f, 0.20f, 10, 1.0f, 0.92f, 0.45f)
        return b.build()
    }

    fun buildArchPillar(): GlMesh {
        val b = MeshBuilder()
        b.box(0f, 4.2f, 0f, 0.65f, 8.4f, 0.65f, 0.18f, 0.22f, 0.30f)
        b.box(0f, 4.2f, 0.34f, 0.28f, 7.6f, 0.08f, 0.0f, 0.88f, 1.0f)
        return b.build()
    }

    fun buildUnitQuad(): GlMesh {
        val b = MeshBuilder()
        b.quad(-0.5f, 0f, -0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 1f, 1f, 1f, 0f, 0f, 1f, 1f)
        return b.build()
    }

    fun buildBillboardQuad(): GlMesh {
        val b = MeshBuilder()
        b.quad(-0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 1f, 1f, 1f, 0f, 0f, 1f, 1f)
        return b.build()
    }
}
