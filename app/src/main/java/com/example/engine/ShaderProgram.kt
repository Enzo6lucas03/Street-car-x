package com.example.engine

import android.opengl.GLES20
import android.util.Log

/**
 * Lit Blinn-Phong + rim/Fresnel + exponential atmospheric fog shader for all 3D geometry.
 */
class MainShader {
    val programId: Int

    val uMvp: Int
    val uModel: Int
    val uLightDir: Int
    val uLightColor: Int
    val uAmbientColor: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uCameraPos: Int
    val uTint: Int
    val uUseTexture: Int
    val uMetallic: Int
    val uEmissive: Int
    val uTexture: Int
    val uUvScale: Int

    val aPos: Int
    val aNormal: Int
    val aUv: Int
    val aColor: Int

    init {
        programId = compileProgram(VERTEX_SRC, FRAGMENT_SRC)
        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(programId, "uLightColor")
        uAmbientColor = GLES20.glGetUniformLocation(programId, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uMetallic = GLES20.glGetUniformLocation(programId, "uMetallic")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uTexture = GLES20.glGetUniformLocation(programId, "uTexture")
        uUvScale = GLES20.glGetUniformLocation(programId, "uUvScale")

        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
    }

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    companion object {
        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform vec2 uUvScale;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            attribute vec3 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
                vUv = aUv * uUvScale;
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform vec4 uTint;
            uniform float uUseTexture;
            uniform float uMetallic;
            uniform float uEmissive;
            uniform sampler2D uTexture;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            void main() {
                vec3 baseColor = vColor * uTint.rgb;
                if (uUseTexture > 0.5) {
                    vec4 tex = texture2D(uTexture, vUv);
                    baseColor = tex.rgb * uTint.rgb;
                }
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 H = normalize(L + V);

                float diff = max(dot(N, L), 0.0);
                float specPow = mix(14.0, 56.0, uMetallic);
                float spec = pow(max(dot(N, H), 0.0), specPow) * mix(0.18, 0.92, uMetallic);
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0) * uMetallic * 0.42;

                vec3 lit = baseColor * (uAmbientColor + uLightColor * diff)
                         + uLightColor * spec
                         + mix(uFogColor, vec3(0.75, 0.88, 1.0), 0.5) * fresnel
                         + baseColor * uEmissive;

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-dist * dist * uFogDensity * uFogDensity), 0.0, 1.0);
                vec3 finalColor = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalColor, uTint.a);
            }
        """
    }
}

/**
 * Full-screen procedural sky gradient with sun/moon glow disc.
 */
class SkyShader {
    val programId: Int
    val aPos: Int
    val uTopColor: Int
    val uHorizonColor: Int
    val uGroundColor: Int
    val uSunPos: Int
    val uSunColor: Int

    init {
        programId = compileProgram(VERTEX_SRC, FRAGMENT_SRC)
        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        uTopColor = GLES20.glGetUniformLocation(programId, "uTopColor")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
        uGroundColor = GLES20.glGetUniformLocation(programId, "uGroundColor")
        uSunPos = GLES20.glGetUniformLocation(programId, "uSunPos")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
    }

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    companion object {
        private const val VERTEX_SRC = """
            attribute vec2 aPos;
            varying vec2 vScreen;
            void main() {
                vScreen = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.9999, 1.0);
            }
        """
        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uGroundColor;
            uniform vec2 uSunPos;
            uniform vec3 uSunColor;
            varying vec2 vScreen;
            void main() {
                float h = vScreen.y;
                vec3 col;
                if (h >= 0.48) {
                    float t = clamp((h - 0.48) / 0.52, 0.0, 1.0);
                    col = mix(uHorizonColor, uTopColor, pow(t, 0.65));
                } else {
                    float t = clamp((0.48 - h) / 0.48, 0.0, 1.0);
                    col = mix(uHorizonColor, uGroundColor, pow(t, 0.7));
                }
                vec2 d = vScreen - uSunPos;
                d.x *= 1.6;
                float dist = length(d);
                float halo = exp(-dist * 7.5) * 0.55;
                float disc = smoothstep(0.055, 0.042, dist);
                col += uSunColor * (halo + disc * 0.9);
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}

/**
 * Simple textured alpha-blended shader for soft contact shadows, drift smoke, sparks, and headlight beams.
 */
class SpriteShader {
    val programId: Int
    val aPos: Int
    val aUv: Int
    val uMvp: Int
    val uColor: Int
    val uTexture: Int

    init {
        programId = compileProgram(VERTEX_SRC, FRAGMENT_SRC)
        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uTexture = GLES20.glGetUniformLocation(programId, "uTexture")
    }

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    companion object {
        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """
        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec4 uColor;
            uniform sampler2D uTexture;
            varying vec2 vUv;
            void main() {
                vec4 t = texture2D(uTexture, vUv);
                gl_FragColor = vec4(uColor.rgb * t.rgb, uColor.a * t.a);
            }
        """
    }
}

private fun compileShader(type: Int, src: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    val compiled = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
    if (compiled[0] == 0) {
        Log.e("ShaderProgram", "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
    }
    return shader
}

private fun compileProgram(vsSrc: String, fsSrc: String): Int {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
    val prog = GLES20.glCreateProgram()
    GLES20.glAttachShader(prog, vs)
    GLES20.glAttachShader(prog, fs)
    GLES20.glLinkProgram(prog)
    val linked = IntArray(1)
    GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linked, 0)
    if (linked[0] == 0) {
        Log.e("ShaderProgram", "Program link failed: ${GLES20.glGetProgramInfoLog(prog)}")
    }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)
    return prog
}
