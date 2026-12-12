package com.example.planetdefense.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import com.example.planetdefense.R
import com.example.planetdefense.game.model.CombatHudSnapshot
import com.example.planetdefense.game.model.GameSession
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Random
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class GameRenderer(context: Context) : GLSurfaceView.Renderer {
    private val appContext = context.applicationContext
    private val gameSession = GameSession()
    private val vertexShaderSource = appContext.resources.openRawResource(R.raw.scene_vertex)
        .bufferedReader().use { it.readText() }
    private val fragmentShaderSource = appContext.resources.openRawResource(R.raw.scene_fragment)
        .bufferedReader().use { it.readText() }

    private val projectionMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private var program = 0
    private var positionAttribute = 0
    private var phaseAttribute = 0
    private var mvpUniform = 0
    private var colorUniform = 0
    private var timeUniform = 0
    private var pointSizeUniform = 0
    private var effectUniform = 0
    private var circleBuffer: FloatBuffer? = null
    private var ringBuffer: FloatBuffer? = null
    private var starBuffer: FloatBuffer? = null
    private var starCount = 0
    private var surfaceWidth = 1
    private var surfaceHeight = 1
    private var aspect = 1f
    private var elapsedSeconds = 0f
    private var lastFrameNanos = 0L
    private var touchX = 0f
    private var touchY = 0f
    private var touchAge = TOUCH_DURATION_SECONDS
    private var hudElapsedSeconds = 0f
    private var fpsElapsedSeconds = 0f
    private var framesSinceFpsUpdate = 0
    private var framesPerSecond = 0f

    var onHudChanged: ((CombatHudSnapshot) -> Unit)? = null

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = createProgram(vertexShaderSource, fragmentShaderSource)
        positionAttribute = GLES20.glGetAttribLocation(program, "aPosition")
        phaseAttribute = GLES20.glGetAttribLocation(program, "aPhase")
        mvpUniform = GLES20.glGetUniformLocation(program, "uMvp")
        colorUniform = GLES20.glGetUniformLocation(program, "uColor")
        timeUniform = GLES20.glGetUniformLocation(program, "uTime")
        pointSizeUniform = GLES20.glGetUniformLocation(program, "uPointSize")
        effectUniform = GLES20.glGetUniformLocation(program, "uEffect")
        circleBuffer = createCircleBuffer(CIRCLE_SEGMENTS)
        ringBuffer = createRingBuffer(RING_SEGMENTS)
        createStars()
        GLES20.glClearColor(0.018f, 0.027f, 0.065f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        lastFrameNanos = 0L
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        Matrix.orthoM(projectionMatrix, 0, -aspect, aspect, -1f, 1f, -1f, 1f)
        createStars()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val deltaSeconds = if (lastFrameNanos == 0L) {
            0f
        } else {
            ((now - lastFrameNanos) / NANOS_PER_SECOND).coerceIn(0f, MAX_FRAME_DELTA_SECONDS)
        }
        lastFrameNanos = now
        elapsedSeconds += deltaSeconds
        touchAge = (touchAge + deltaSeconds).coerceAtMost(TOUCH_DURATION_SECONDS)
        gameSession.update(deltaSeconds, aspect)
        updatePerformanceMetrics(deltaSeconds)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glUniform1f(timeUniform, elapsedSeconds)
        drawStars()
        drawOrbits()
        drawPlanet()
        drawCombatEntities()
        drawOrbitingMarkers()
        drawTouchPulse()
        publishHudIfNeeded(deltaSeconds)
    }

    fun startWave() = gameSession.startWave()

    fun togglePause() = gameSession.togglePause()

    fun restart() = gameSession.restart()

    fun onTap(pixelX: Float, pixelY: Float, width: Int, height: Int) {
        if (width <= 0 || height <= 0) {
            return
        }
        val viewAspect = width.toFloat() / height.toFloat()
        touchX = (pixelX / width.toFloat() * 2f - 1f) * viewAspect
        touchY = 1f - pixelY / height.toFloat() * 2f
        touchAge = 0f
    }

    private fun drawStars() {
        val buffer = starBuffer ?: return
        setTransform(0f, 0f, 1f, 1f)
        GLES20.glUniform4f(colorUniform, 0.66f, 0.82f, 1f, 0.92f)
        GLES20.glUniform1i(effectUniform, EFFECT_STAR)
        GLES20.glUniform1f(pointSizeUniform, 2.6f)
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT, false, STAR_STRIDE_BYTES, buffer)
        buffer.position(2)
        GLES20.glEnableVertexAttribArray(phaseAttribute)
        GLES20.glVertexAttribPointer(phaseAttribute, 1, GLES20.GL_FLOAT, false, STAR_STRIDE_BYTES, buffer)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)
        GLES20.glDisableVertexAttribArray(positionAttribute)
        GLES20.glDisableVertexAttribArray(phaseAttribute)
        buffer.position(0)
    }

    private fun drawOrbits() {
        val rings = ringBuffer ?: return
        GLES20.glUniform1f(pointSizeUniform, 1f)
        drawRing(rings, 0f, 0f, aspect * 0.37f, 0.27f, 0.24f, 0.5f, 0.75f, 0.46f)
        drawRing(rings, 0f, 0f, aspect * 0.73f, 0.49f, 0.21f, 0.43f, 0.74f, 0.42f)
        drawRing(rings, 0f, 0f, aspect * 0.94f, 0.68f, 0.16f, 0.32f, 0.65f, 0.35f)
    }

    private fun drawRing(
        buffer: FloatBuffer,
        x: Float,
        y: Float,
        radiusX: Float,
        radiusY: Float,
        red: Float,
        green: Float,
        blue: Float,
        alpha: Float,
    ) {
        setTransform(x, y, radiusX, radiusY)
        GLES20.glUniform4f(colorUniform, red, green, blue, alpha)
        GLES20.glUniform1i(effectUniform, EFFECT_SOLID)
        GLES20.glLineWidth(1f)
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, buffer)
        buffer.position(2)
        GLES20.glEnableVertexAttribArray(phaseAttribute)
        GLES20.glVertexAttribPointer(phaseAttribute, 1, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, buffer)
        GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, RING_SEGMENTS)
        GLES20.glDisableVertexAttribArray(positionAttribute)
        GLES20.glDisableVertexAttribArray(phaseAttribute)
        buffer.position(0)
    }

    private fun drawPlanet() {
        val planetRadius = 0.19f
        drawCircle(0f, 0f, planetRadius * 1.48f, planetRadius * 1.48f, 0.22f, 0.67f, 1f, 0.42f, EFFECT_GLOW)
        drawCircle(0f, 0f, planetRadius * 1.18f, planetRadius * 1.18f, 0.19f, 0.73f, 1f, 0.48f, EFFECT_GLOW)
        drawCircle(0f, 0f, planetRadius, planetRadius, 0.14f, 0.46f, 0.79f, 1f, EFFECT_PLANET)
        drawCircle(-planetRadius * 0.38f, planetRadius * 0.28f, planetRadius * 0.16f, planetRadius * 0.16f, 0.72f, 0.93f, 1f, 0.75f, EFFECT_GLOW)
    }

    private fun drawOrbitingMarkers() {
        val orbitX = aspect * 0.73f
        val orbitY = 0.49f
        for (index in 0 until ORBITER_COUNT) {
            val angle = elapsedSeconds * (0.32f + index * 0.045f) + index * TWO_PI / ORBITER_COUNT
            val markerX = cos(angle) * orbitX
            val markerY = sin(angle) * orbitY
            val markerRadius = if (index == 0) 0.022f else 0.014f
            drawCircle(markerX, markerY, markerRadius, markerRadius, 0.45f, 0.84f, 1f, 0.9f, EFFECT_SOLID)
        }
    }

    private fun drawCombatEntities() {
        val defenderX = gameSession.defenderX
        val defenderY = gameSession.defenderY
        drawCircle(defenderX, defenderY, 0.065f, 0.065f, 0.18f, 0.68f, 1f, 0.34f, EFFECT_GLOW)
        drawCircle(defenderX, defenderY, 0.034f, 0.046f, 0.36f, 0.86f, 1f, 1f, EFFECT_SOLID)
        drawCircle(defenderX - 0.035f, defenderY - 0.01f, 0.014f, 0.022f, 0.2f, 0.68f, 1f, 1f, EFFECT_SOLID)
        drawCircle(defenderX + 0.035f, defenderY - 0.01f, 0.014f, 0.022f, 0.2f, 0.68f, 1f, 1f, EFFECT_SOLID)

        gameSession.enemies.forEach { enemy ->
            val radius = enemy.definition.collisionRadius
            drawCircle(enemy.x, enemy.y, radius, radius, 0.7f, 0.47f, 0.31f, 1f, EFFECT_SOLID)
            drawCircle(
                enemy.x - radius * 0.25f,
                enemy.y + radius * 0.2f,
                radius * 0.22f,
                radius * 0.22f,
                0.36f,
                0.28f,
                0.24f,
                0.85f,
                EFFECT_SOLID,
            )
        }

        gameSession.projectiles.forEach { projectile ->
            drawCircle(projectile.x, projectile.y, 0.012f, 0.012f, 1f, 0.81f, 0.38f, 1f, EFFECT_GLOW)
            drawCircle(projectile.x, projectile.y, 0.006f, 0.006f, 1f, 0.95f, 0.72f, 1f, EFFECT_SOLID)
        }
    }

    private fun drawTouchPulse() {
        if (touchAge >= TOUCH_DURATION_SECONDS) {
            return
        }
        val progress = touchAge / TOUCH_DURATION_SECONDS
        val radius = 0.035f + progress * 0.19f
        val alpha = (1f - progress) * 0.85f
        val rings = ringBuffer ?: return
        drawRing(rings, touchX, touchY, radius, radius, 0.43f, 0.86f, 1f, alpha)
    }

    private fun drawCircle(
        x: Float,
        y: Float,
        radiusX: Float,
        radiusY: Float,
        red: Float,
        green: Float,
        blue: Float,
        alpha: Float,
        effect: Int,
    ) {
        val buffer = circleBuffer ?: return
        setTransform(x, y, radiusX, radiusY)
        GLES20.glUniform4f(colorUniform, red, green, blue, alpha)
        GLES20.glUniform1i(effectUniform, effect)
        GLES20.glUniform1f(pointSizeUniform, 1f)
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, buffer)
        buffer.position(2)
        GLES20.glEnableVertexAttribArray(phaseAttribute)
        GLES20.glVertexAttribPointer(phaseAttribute, 1, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, CIRCLE_VERTEX_COUNT)
        GLES20.glDisableVertexAttribArray(positionAttribute)
        GLES20.glDisableVertexAttribArray(phaseAttribute)
        buffer.position(0)
    }

    private fun setTransform(x: Float, y: Float, scaleX: Float, scaleY: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, 0f)
        Matrix.scaleM(modelMatrix, 0, scaleX, scaleY, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(mvpUniform, 1, false, mvpMatrix, 0)
    }

    private fun createStars() {
        val random = Random(STAR_SEED)
        val starCountForSurface = (surfaceWidth * surfaceHeight / PIXELS_PER_STAR).coerceIn(MIN_STARS, MAX_STARS)
        val data = FloatArray(starCountForSurface * STAR_COMPONENTS)
        var index = 0
        repeat(starCountForSurface) {
            data[index++] = (random.nextFloat() * 2f - 1f) * aspect
            data[index++] = random.nextFloat() * 2f - 1f
            data[index++] = random.nextFloat() * TWO_PI
        }
        starBuffer = createFloatBuffer(data)
        starCount = starCountForSurface
    }

    private fun updatePerformanceMetrics(deltaSeconds: Float) {
        if (deltaSeconds > 0f) {
            fpsElapsedSeconds += deltaSeconds
            framesSinceFpsUpdate++
            if (fpsElapsedSeconds >= FPS_SAMPLE_SECONDS) {
                framesPerSecond = framesSinceFpsUpdate / fpsElapsedSeconds
                fpsElapsedSeconds = 0f
                framesSinceFpsUpdate = 0
            }
        }
    }

    private fun publishHudIfNeeded(deltaSeconds: Float) {
        hudElapsedSeconds += deltaSeconds
        if (hudElapsedSeconds >= HUD_UPDATE_INTERVAL_SECONDS) {
            hudElapsedSeconds %= HUD_UPDATE_INTERVAL_SECONDS
            onHudChanged?.invoke(gameSession.snapshot(framesPerSecond))
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val linkedProgram = GLES20.glCreateProgram()
        check(linkedProgram != 0) { "Unable to create OpenGL shader program" }
        GLES20.glAttachShader(linkedProgram, vertexShader)
        GLES20.glAttachShader(linkedProgram, fragmentShader)
        GLES20.glLinkProgram(linkedProgram)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(linkedProgram, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)
        if (linkStatus[0] == 0) {
            val error = GLES20.glGetProgramInfoLog(linkedProgram)
            GLES20.glDeleteProgram(linkedProgram)
            Log.e(TAG, "Shader program link failed: $error")
            throw IllegalStateException("Shader program link failed: $error")
        }
        return linkedProgram
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        check(shader != 0) { "Unable to create OpenGL shader type $type" }
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compileStatus = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val error = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            Log.e(TAG, "Shader compilation failed for type $type: $error")
            throw IllegalStateException("Shader compilation failed for type $type: $error")
        }
        return shader
    }

    private fun createCircleBuffer(segments: Int): FloatBuffer {
        val data = FloatArray((segments + 2) * VERTEX_COMPONENTS)
        var index = 0
        data[index++] = 0f
        data[index++] = 0f
        data[index++] = 0f
        for (step in 0..segments) {
            val angle = step.toFloat() / segments.toFloat() * TWO_PI
            data[index++] = cos(angle)
            data[index++] = sin(angle)
            data[index++] = 0f
        }
        return createFloatBuffer(data)
    }

    private fun createRingBuffer(segments: Int): FloatBuffer {
        val data = FloatArray(segments * VERTEX_COMPONENTS)
        for (step in 0 until segments) {
            val angle = step.toFloat() / segments.toFloat() * TWO_PI
            val index = step * VERTEX_COMPONENTS
            data[index] = cos(angle)
            data[index + 1] = sin(angle)
            data[index + 2] = 0f
        }
        return createFloatBuffer(data)
    }

    private fun createFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * FLOAT_BYTES)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }

    companion object {
        private const val TAG = "PlanetDefenseGL"
        private const val NANOS_PER_SECOND = 1_000_000_000f
        private const val MAX_FRAME_DELTA_SECONDS = 0.05f
        private const val TOUCH_DURATION_SECONDS = 1.1f
        private const val STAR_SEED = 5081L
        private const val PIXELS_PER_STAR = 950
        private const val MIN_STARS = 100
        private const val MAX_STARS = 420
        private const val STAR_COMPONENTS = 3
        private const val VERTEX_COMPONENTS = 3
        private const val FLOAT_BYTES = 4
        private const val VERTEX_STRIDE_BYTES = VERTEX_COMPONENTS * FLOAT_BYTES
        private const val STAR_STRIDE_BYTES = STAR_COMPONENTS * FLOAT_BYTES
        private const val CIRCLE_SEGMENTS = 64
        private const val CIRCLE_VERTEX_COUNT = CIRCLE_SEGMENTS + 2
        private const val RING_SEGMENTS = 128
        private const val ORBITER_COUNT = 4
        private const val FPS_SAMPLE_SECONDS = 1f
        private const val HUD_UPDATE_INTERVAL_SECONDS = 0.2f
        private const val TWO_PI = (Math.PI * 2.0).toFloat()
        private const val EFFECT_SOLID = 0
        private const val EFFECT_STAR = 1
        private const val EFFECT_PLANET = 2
        private const val EFFECT_GLOW = 3
    }
}
