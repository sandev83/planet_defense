package com.example.planetdefense.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.planetdefense.R
import com.example.planetdefense.game.GameSurfaceView
import com.example.planetdefense.game.model.CombatHudSnapshot
import com.example.planetdefense.game.model.SessionState

class MainActivity : Activity() {
    private lateinit var gameSurface: GameSurfaceView
    private lateinit var statsLabel: TextView
    private lateinit var statusLabel: TextView
    private lateinit var startButton: Button
    private lateinit var pauseButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gameSurface = GameSurfaceView(this)
        setContentView(createGameLayout())
        gameSurface.setHudListener(::renderHud)
    }

    override fun onResume() {
        super.onResume()
        if (::gameSurface.isInitialized) {
            gameSurface.onResume()
        }
    }

    override fun onPause() {
        if (::gameSurface.isInitialized) {
            gameSurface.onPause()
        }
        super.onPause()
    }

    private fun createGameLayout(): View {
        val root = FrameLayout(this)
        root.addView(
            gameSurface,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val topPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = panelBackground()
        }
        statsLabel = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            text = getString(R.string.hud_initial_stats)
        }
        statusLabel = TextView(this).apply {
            setTextColor(Color.rgb(190, 222, 244))
            textSize = 14f
            text = getString(R.string.status_deployment)
        }
        topPanel.addView(statsLabel)
        topPanel.addView(statusLabel)
        root.addView(
            topPanel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP,
            ).apply {
                setMargins(dp(12), dp(12), dp(12), 0)
            },
        )

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = panelBackground()
        }
        startButton = Button(this).apply {
            text = getString(R.string.action_start_wave)
            isAllCaps = false
            setOnClickListener { gameSurface.startWave() }
        }
        pauseButton = Button(this).apply {
            text = getString(R.string.action_pause)
            isAllCaps = false
            visibility = View.GONE
            setOnClickListener { gameSurface.togglePause() }
        }
        val restartButton = Button(this).apply {
            text = getString(R.string.action_restart)
            isAllCaps = false
            setOnClickListener { gameSurface.restartEncounter() }
        }
        listOf(startButton, pauseButton, restartButton).forEach { button ->
            controls.addView(
                button,
                LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                },
            )
        }
        root.addView(
            controls,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply {
                setMargins(dp(12), 0, dp(12), dp(16))
            },
        )
        return root
    }

    private fun renderHud(snapshot: CombatHudSnapshot) {
        statsLabel.text = getString(
            R.string.hud_stats,
            snapshot.planetHealth,
            snapshot.maxPlanetHealth,
            snapshot.credits,
            snapshot.activeEnemies,
            snapshot.framesPerSecond,
        )
        statusLabel.text = when (snapshot.state) {
            SessionState.DEPLOYMENT -> getString(R.string.status_deployment)
            SessionState.WAVE_ACTIVE -> getString(R.string.status_wave_active)
            SessionState.PAUSED -> getString(R.string.status_paused)
            SessionState.VICTORY -> getString(R.string.status_victory)
            SessionState.DEFEAT -> getString(R.string.status_defeat)
        }
        startButton.visibility = if (snapshot.state == SessionState.DEPLOYMENT) View.VISIBLE else View.GONE
        pauseButton.visibility = when (snapshot.state) {
            SessionState.WAVE_ACTIVE, SessionState.PAUSED -> View.VISIBLE
            else -> View.GONE
        }
        pauseButton.text = getString(
            if (snapshot.state == SessionState.PAUSED) R.string.action_resume else R.string.action_pause,
        )
    }

    private fun panelBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.argb(205, 5, 12, 29))
        cornerRadius = dp(14).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
