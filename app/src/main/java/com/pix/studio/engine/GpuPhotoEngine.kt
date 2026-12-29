package com.pix.studio.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.GLUtils
import com.pix.studio.model.BokehMode
import com.pix.studio.model.CameraFilterPreset
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.CropAspect
import com.pix.studio.model.EditState
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Offscreen EGL + OpenGL ES 3.0 multi-pass GPU image engine.
 * Runs all shader operations deterministically on a single dedicated GL thread
 * with safe zero-leak FBO management and automatic CPU fallback if EGL fails.
 */
class GpuPhotoEngine {

    private val glExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "PIX-GPU-Engine").apply { isDaemon = true }
    }
    private val glDispatcher = glExecutor.asCoroutineDispatcher()

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var initialized = false
    private var eglFailed = false

    @Volatile
    var lastShaderError: String? = null
        private set

    val isUsingGpu: Boolean
        get() = initialized && !eglFailed

    private var prog1 = 0
    private var prog2 = 0
    private var prog3 = 0
    private var vao = 0
    private var vbo = 0

    // Cached source texture
    private var sourceTex = 0
    private var cachedSourceId = -1
    private var cachedSourceW = 0
    private var cachedSourceH = 0

    // Intermediate FBOs
    private var fbo1 = 0
    private var tex1 = 0
    private var fbo2 = 0
    private var tex2 = 0
    private var fbo3 = 0
    private var tex3 = 0
    private var fboW = 0
    private var fboH = 0

    private var readbackBuffer: ByteBuffer? = null

    suspend fun render(
        source: Bitmap,
        state: EditState,
        maxDimension: Int = 1280
    ): Bitmap = withContext(glDispatcher) {
        if (eglFailed) {
            return@withContext cpuFallback(source, state, maxDimension)
        }
        try {
            if (!initialized) {
                initEglAndPrograms()
            }
            if (!initialized) {
                eglFailed = true
                return@withContext cpuFallback(source, state, maxDimension)
            }
            renderGl(source, state, maxDimension)
        } catch (t: Throwable) {
            lastShaderError = t.message ?: t::class.java.simpleName
            cpuFallback(source, state, maxDimension)
        }
    }

    suspend fun renderThumbnail(
        source: Bitmap,
        preset: CameraFilterPreset,
        size: Int = 168
    ): Bitmap = renderStateThumbnail(
        source,
        EditState(filterId = preset.id, filterStrength = preset.defaultStrength),
        size
    )

    suspend fun renderStateThumbnail(
        source: Bitmap,
        state: EditState,
        size: Int = 180
    ): Bitmap = withContext(glDispatcher) {
        if (eglFailed) {
            return@withContext cpuFallback(source, state, size)
        }
        try {
            if (!initialized) initEglAndPrograms()
            if (!initialized) return@withContext cpuFallback(source, state, size)
            renderGl(source, state, size)
        } catch (t: Throwable) {
            lastShaderError = t.message ?: t::class.java.simpleName
            cpuFallback(source, state, size)
        }
    }

    private fun initEglAndPrograms() {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
            lastShaderError = "eglGetDisplay failed: 0x${EGL14.eglGetError().toString(16)}"
            return
        }
        val version = IntArray(2)
        if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
            lastShaderError = "eglInitialize failed: 0x${EGL14.eglGetError().toString(16)}"
            return
        }

        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        val renderableTypes = intArrayOf(0x0040, EGL14.EGL_OPENGL_ES2_BIT) // ES3_KHR, fallback ES2
        var chosenConfig: EGLConfig? = null
        for (renderType in renderableTypes) {
            val configAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, renderType,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            numConfigs[0] = 0
            configs[0] = null
            if (EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0) &&
                numConfigs[0] > 0 && configs[0] != null
            ) {
                chosenConfig = configs[0]
                break
            }
        }
        if (chosenConfig == null) {
            lastShaderError = "eglChooseConfig failed: 0x${EGL14.eglGetError().toString(16)}"
            return
        }

        val ctxAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
            EGL14.EGL_NONE
        )
        eglContext = EGL14.eglCreateContext(eglDisplay, chosenConfig, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
        if (eglContext == EGL14.EGL_NO_CONTEXT) {
            lastShaderError = "eglCreateContext(ES3) failed: 0x${EGL14.eglGetError().toString(16)}"
            return
        }

        val surfAttribs = intArrayOf(
            EGL14.EGL_WIDTH, 1,
            EGL14.EGL_HEIGHT, 1,
            EGL14.EGL_NONE
        )
        eglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, chosenConfig, surfAttribs, 0)
        if (eglSurface == EGL14.EGL_NO_SURFACE) {
            lastShaderError = "eglCreatePbufferSurface failed: 0x${EGL14.eglGetError().toString(16)}"
            return
        }

        if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
            lastShaderError = "eglMakeCurrent failed: 0x${EGL14.eglGetError().toString(16)}"
            return
        }

        // Setup fullscreen quad VAO/VBO
        val quadData = floatArrayOf(
            // x,    y,    u,   v
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f
        )
        val vb: FloatBuffer = ByteBuffer.allocateDirect(quadData.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(quadData)
        vb.position(0)

        val vaoArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        vao = vaoArr[0]
        GLES30.glBindVertexArray(vao)

        val vboArr = IntArray(1)
        GLES30.glGenBuffers(1, vboArr, 0)
        vbo = vboArr[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quadData.size * 4, vb, GLES30.GL_STATIC_DRAW)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, 8)
        GLES30.glBindVertexArray(0)

        prog1 = buildProgram(PhotoShaders.FULLSCREEN_VERT, PhotoShaders.PASS1_GEOMETRY_DENOISE_FRAG)
        prog2 = buildProgram(PhotoShaders.FULLSCREEN_VERT, PhotoShaders.PASS2_BOKEH_FRAG)
        prog3 = buildProgram(PhotoShaders.FULLSCREEN_VERT, PhotoShaders.PASS3_COLOR_DETAIL_FRAG)

        initialized = prog1 != 0 && prog2 != 0 && prog3 != 0
    }

    private fun renderGl(
        source: Bitmap,
        state: EditState,
        maxDimension: Int
    ): Bitmap {
        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)

        val (outW, outH) = computeOutputSize(source.width, source.height, state, maxDimension)
        ensureSourceTexture(source)
        ensureFbos(outW, outH)

        GLES30.glViewport(0, 0, outW, outH)
        GLES30.glBindVertexArray(vao)

        // --- Pass 1: Geometry, Fisheye & Bilateral Denoise ---
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo1)
        GLES30.glUseProgram(prog1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sourceTex)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(prog1, "uTex"), 0)
        GLES30.glUniform2f(GLES30.glGetUniformLocation(prog1, "uTexSize"), cachedSourceW.toFloat(), cachedSourceH.toFloat())
        GLES30.glUniform2f(GLES30.glGetUniformLocation(prog1, "uOutSize"), outW.toFloat(), outH.toFloat())
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog1, "uQuarterTurns"), ((state.rotationQuarterTurns % 4) + 4).rem(4).toFloat())
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog1, "uFlipX"), if (state.flipHorizontal) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog1, "uStraightenRad"), (state.straightenDegrees * PI / 180.0).toFloat())
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog1, "uFisheyeStrength"), state.fisheyeStrength)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog1, "uFisheyeCircular"), if (state.fisheyeCircular) 1f else 0f)
        GLES30.glUniform2f(GLES30.glGetUniformLocation(prog1, "uFisheyeCenter"), state.fisheyeCenterX, state.fisheyeCenterY)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog1, "uDenoise"), state.denoise)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        // --- Pass 2: Optical Bokeh (Circular / Tilt-Shift) ---
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo2)
        GLES30.glUseProgram(prog2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex1)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(prog2, "uTex"), 0)
        GLES30.glUniform2f(GLES30.glGetUniformLocation(prog2, "uOutSize"), outW.toFloat(), outH.toFloat())
        val bokehModeFloat = when (state.bokehMode) {
            BokehMode.OFF -> 0f
            BokehMode.RADIAL -> 1f
            BokehMode.TILT_SHIFT -> 2f
        }
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog2, "uBokehMode"), bokehModeFloat)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog2, "uBokehStrength"), state.bokehStrength)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog2, "uBokehBloom"), state.bokehHighlightBloom)
        GLES30.glUniform2f(GLES30.glGetUniformLocation(prog2, "uFocusPoint"), state.bokehFocusX, state.bokehFocusY)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog2, "uFocusRadius"), state.bokehFocusRadius)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog2, "uTiltAngleRad"), (state.bokehTiltAngle * PI / 180.0).toFloat())
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        // --- Pass 3: Color Science, HSL, Detail, Grain & Vignette ---
        val preset = CameraFilters.findById(state.filterId)
        val filterStrength = if (preset.id == "none") 0f else state.filterStrength.coerceIn(0f, 1f)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo3)
        GLES30.glUseProgram(prog3)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex2)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(prog3, "uTex"), 0)
        GLES30.glUniform2f(GLES30.glGetUniformLocation(prog3, "uOutSize"), outW.toFloat(), outH.toFloat())

        // Filter uniforms
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterStrength"), filterStrength)
        // Row-major Kotlin array transposed to OpenGL column-major mat3
        val rm = preset.colorMatrix3x3
        val colMajor = floatArrayOf(
            rm[0], rm[3], rm[6],
            rm[1], rm[4], rm[7],
            rm[2], rm[5], rm[8]
        )
        GLES30.glUniformMatrix3fv(GLES30.glGetUniformLocation(prog3, "uFilterMatrix"), 1, false, colMajor, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterWarmth"), preset.warmth)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterTint"), preset.tint)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterContrast"), preset.contrast)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterBlacks"), preset.blacks)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterShadows"), preset.shadows)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterHighlights"), preset.highlights)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterWhites"), preset.whites)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterClarity"), preset.clarity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterSharpness"), preset.sharpness)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterSaturation"), preset.saturation)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterFade"), preset.fade)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterGrain"), preset.grain)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterVignette"), preset.vignette)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterChromatic"), preset.chromaticAberration)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterHalation"), preset.halation)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(prog3, "uFilterShadowTint"), 1, preset.shadowTintRgb, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(prog3, "uFilterHighlightTint"), 1, preset.highlightTintRgb, 0)

        val filterHslFlat = FloatArray(24)
        for (i in 0 until 8) {
            val row = preset.hslOffsets.getOrNull(i)
            filterHslFlat[i * 3] = row?.getOrNull(0) ?: 0f
            filterHslFlat[i * 3 + 1] = row?.getOrNull(1) ?: 0f
            filterHslFlat[i * 3 + 2] = row?.getOrNull(2) ?: 0f
        }
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(prog3, "uFilterHsl"), 8, filterHslFlat, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFilterMono"), if (preset.monochrome) 1f else 0f)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(prog3, "uFilterMonoWeights"), 1, preset.monoWeights, 0)

        // User light
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uExposure"), state.exposure)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uContrast"), state.contrast)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uHighlights"), state.highlights)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uShadows"), state.shadows)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uWhites"), state.whites)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uBlacks"), state.blacks)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uFade"), state.fade)

        // User color
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uTemperature"), state.temperature)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uTint"), state.tint)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uVibrance"), state.vibrance)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uSaturation"), state.saturation)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uSkinTone"), state.skinTone)

        // User detail & optics
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uSharpness"), state.sharpness)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uClarity"), state.clarity)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uGrain"), state.grain)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uVignette"), state.vignette)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uChromatic"), state.chromaticAberration)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uShadowTintHue"), state.shadowTintHue)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uShadowTintStrength"), state.shadowTintStrength)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uHighlightTintHue"), state.highlightTintHue)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog3, "uHighlightTintStrength"), state.highlightTintStrength)

        val userHslFlat = FloatArray(24)
        val channels = state.normalizedHsl()
        for (i in 0 until 8) {
            userHslFlat[i * 3] = channels[i].hue
            userHslFlat[i * 3 + 1] = channels[i].saturation
            userHslFlat[i * 3 + 2] = channels[i].luminance
        }
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(prog3, "uHsl"), 8, userHslFlat, 0)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)

        // Read back pixels into Bitmap
        val needed = outW * outH * 4
        if (readbackBuffer == null || readbackBuffer!!.capacity() < needed) {
            readbackBuffer = ByteBuffer.allocateDirect(needed).order(ByteOrder.nativeOrder())
        }
        val buf = readbackBuffer!!
        buf.position(0)
        GLES30.glReadPixels(0, 0, outW, outH, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        buf.position(0)

        val outBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        outBitmap.copyPixelsFromBuffer(buf)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        return outBitmap
    }

    private fun computeOutputSize(srcW: Int, srcH: Int, state: EditState, maxDim: Int): Pair<Int, Int> {
        val rq = ((state.rotationQuarterTurns % 4) + 4).rem(4)
        val rotW = if (rq == 1 || rq == 3) srcH else srcW
        val rotH = if (rq == 1 || rq == 3) srcW else srcH
        val targetAspect = state.aspectRatio.ratio
        var w = rotW.toFloat()
        var h = rotH.toFloat()
        if (targetAspect != null && state.aspectRatio != CropAspect.ORIGINAL) {
            val curAspect = w / max(h, 1f)
            if (curAspect > targetAspect) {
                w = h * targetAspect
            } else {
                h = w / targetAspect
            }
        }
        val largest = max(w, h)
        if (largest > maxDim) {
            val s = maxDim / largest
            w *= s
            h *= s
        }
        return max(16, w.roundToInt()) to max(16, h.roundToInt())
    }

    private fun ensureSourceTexture(bitmap: Bitmap) {
        val id = System.identityHashCode(bitmap)
        if (sourceTex != 0 && cachedSourceId == id && cachedSourceW == bitmap.width && cachedSourceH == bitmap.height) {
            return
        }
        if (sourceTex == 0) {
            sourceTex = createTexture()
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sourceTex)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        cachedSourceId = id
        cachedSourceW = bitmap.width
        cachedSourceH = bitmap.height
    }

    private fun ensureFbos(w: Int, h: Int) {
        if (fbo1 != 0 && fboW == w && fboH == h) return
        deleteFbos()
        val p1 = createFbo(w, h)
        fbo1 = p1.first; tex1 = p1.second
        val p2 = createFbo(w, h)
        fbo2 = p2.first; tex2 = p2.second
        val p3 = createFbo(w, h)
        fbo3 = p3.first; tex3 = p3.second
        fboW = w
        fboH = h
    }

    private fun createTexture(): Int {
        val arr = IntArray(1)
        GLES30.glGenTextures(1, arr, 0)
        val t = arr[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        return t
    }

    private fun createFbo(w: Int, h: Int): Pair<Int, Int> {
        val tex = createTexture()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)

        val fboArr = IntArray(1)
        GLES30.glGenFramebuffers(1, fboArr, 0)
        val fbo = fboArr[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        return fbo to tex
    }

    private fun deleteFbos() {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        val fbos = intArrayOf(fbo1, fbo2, fbo3).filter { it != 0 }.toIntArray()
        if (fbos.isNotEmpty()) GLES30.glDeleteFramebuffers(fbos.size, fbos, 0)
        val texs = intArrayOf(tex1, tex2, tex3).filter { it != 0 }.toIntArray()
        if (texs.isNotEmpty()) GLES30.glDeleteTextures(texs.size, texs, 0)
        fbo1 = 0; fbo2 = 0; fbo3 = 0
        tex1 = 0; tex2 = 0; tex3 = 0
        fboW = 0; fboH = 0
    }

    private fun buildProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        if (vs == 0 || fs == 0) return 0
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val status = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, status, 0)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        if (status[0] == 0) {
            lastShaderError = "Program link error: ${GLES30.glGetProgramInfoLog(prog)}"
            GLES30.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        val status = IntArray(1)
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val label = if (type == GLES30.GL_VERTEX_SHADER) "Vertex" else "Fragment"
            lastShaderError = "$label shader compile error: ${GLES30.glGetShaderInfoLog(s)}"
            GLES30.glDeleteShader(s)
            return 0
        }
        return s
    }

    private fun cpuFallback(source: Bitmap, state: EditState, maxDim: Int): Bitmap {
        val scale = min(1f, maxDim.toFloat() / max(source.width, source.height).toFloat())
        val w = max(16, (source.width * scale).roundToInt())
        val h = max(16, (source.height * scale).roundToInt())
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val cm = ColorMatrix()
        val preset = CameraFilters.findById(state.filterId)
        val sat = (1f + state.saturation + (if (preset.id != "none") preset.saturation * state.filterStrength else 0f)).coerceIn(0f, 2f)
        cm.setSaturation(if (preset.monochrome) 0f else sat)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        if (scaled !== source) scaled.recycle()
        return out
    }

    fun release() {
        glExecutor.execute {
            try {
                if (initialized && eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
                    deleteFbos()
                    val texs = intArrayOf(sourceTex).filter { it != 0 }.toIntArray()
                    if (texs.isNotEmpty()) GLES30.glDeleteTextures(texs.size, texs, 0)
                    if (vao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
                    if (vbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
                    listOf(prog1, prog2, prog3).filter { it != 0 }.forEach { GLES30.glDeleteProgram(it) }
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                    EGL14.eglTerminate(eglDisplay)
                }
            } catch (_: Exception) {
            }
            initialized = false
        }
        glExecutor.shutdown()
    }
}
