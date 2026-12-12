package com.example.planetdefense.game

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.planetdefense.game.model.CombatHudSnapshot

class GameSurfaceView(context: Context) : GLSurfaceView(context) {
    private val gameRenderer = GameRenderer(context)
    private var hudListener: ((CombatHudSnapshot) -> Unit)? = null

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(gameRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
        isFocusableInTouchMode = true
        gameRenderer.onHudChanged = { snapshot ->
            post { hudListener?.invoke(snapshot) }
        }
    }

    fun setHudListener(listener: (CombatHudSnapshot) -> Unit) {
        hudListener = listener
    }

    fun startWave() {
        queueEvent { gameRenderer.startWave() }
    }

    fun togglePause() {
        queueEvent { gameRenderer.togglePause() }
    }

    fun restartEncounter() {
        queueEvent { gameRenderer.restart() }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_UP -> {
                val touchX = event.x
                val touchY = event.y
                val surfaceWidth = width
                val surfaceHeight = height
                queueEvent {
                    gameRenderer.onTap(touchX, touchY, surfaceWidth, surfaceHeight)
                }
                performClick()
                return true
            }

            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_CANCEL -> return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
