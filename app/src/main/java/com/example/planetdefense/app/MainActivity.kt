package com.example.planetdefense.app

import android.app.Activity
import android.os.Bundle
import com.example.planetdefense.game.GameSurfaceView

class MainActivity : Activity() {
    private lateinit var gameSurface: GameSurfaceView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gameSurface = GameSurfaceView(this)
        setContentView(gameSurface)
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
}
