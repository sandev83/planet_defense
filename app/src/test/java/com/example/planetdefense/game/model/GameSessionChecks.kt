package com.example.planetdefense.game.model

import kotlin.math.min

object GameSessionChecks {
    @JvmStatic
    fun main(args: Array<String>) {
        verifiesPauseFreezesSimulation()
        verifiesFirstEncounterCanBeCompleted()
        verifiesWaveVictoryAndRewards()
        verifiesPlanetDefeat()
        verifiesEnemyPoolIsReusedAfterRestart()
        println("Core combat checks passed")
    }

    private fun verifiesPauseFreezesSimulation() {
        val session = GameSession()
        session.startWave()
        session.update(0.05f, TEST_ASPECT)
        session.togglePause()
        val paused = session.snapshot(60f)
        session.update(5f, TEST_ASPECT)
        val afterWait = session.snapshot(60f)

        check(afterWait.state == SessionState.PAUSED)
        check(afterWait.activeEnemies == paused.activeEnemies)
        check(afterWait.planetHealth == paused.planetHealth)
        check(afterWait.credits == paused.credits)
    }

    private fun verifiesFirstEncounterCanBeCompleted() {
        val session = GameSession()
        session.startWave()
        advance(session, 30f)

        check(session.state == SessionState.VICTORY)
        check(session.planetHealth > 0)
    }

    private fun verifiesWaveVictoryAndRewards() {
        val defender = DefenderDefinition(
            id = "test_guardian",
            damage = 100f,
            shotsPerSecond = 20f,
            range = 2f,
            projectileSpeed = 10f,
            deploymentCost = 0,
        )
        val enemy = EnemyDefinition(
            id = "test_asteroid",
            health = 10f,
            speed = 0.1f,
            collisionRadius = 0.02f,
            planetDamage = 10,
            reward = 7,
        )
        val wave = WaveDefinition(listOf(SpawnGroup(enemy, amount = 3, intervalSeconds = 0.01f)), 4)
        val session = GameSession(defender, wave, randomSeed = 17L)
        session.startWave()
        advance(session, 5f)

        check(session.state == SessionState.VICTORY)
        check(session.planetHealth == TEST_PLANET_HEALTH)
        check(session.credits == TEST_STARTING_CREDITS + 3 * enemy.reward + wave.completionReward)
        check(session.activeEnemyCount == 0)
        check(session.activeProjectileCount == 0)
    }

    private fun verifiesPlanetDefeat() {
        val defender = DefenderDefinition(
            id = "test_guardian",
            damage = 0f,
            shotsPerSecond = 1f,
            range = 0.01f,
            projectileSpeed = 1f,
            deploymentCost = 0,
        )
        val enemy = EnemyDefinition(
            id = "fast_asteroid",
            health = 100f,
            speed = 1.5f,
            collisionRadius = 0.02f,
            planetDamage = 10,
            reward = 0,
        )
        val session = GameSession(
            defenderDefinition = defender,
            wave = WaveDefinition(listOf(SpawnGroup(enemy, 1, 0f)), 0),
            randomSeed = 29L,
            maxPlanetHealth = 10,
        )
        session.startWave()
        advance(session, 5f)

        check(session.state == SessionState.DEFEAT)
        check(session.planetHealth == 0)
    }

    private fun verifiesEnemyPoolIsReusedAfterRestart() {
        val session = GameSession(
            defenderDefinition = DefenderDefinition("pool_test", 500f, 20f, 2f, 10f, 0),
            wave = WaveDefinition(
                listOf(SpawnGroup(EnemyDefinition("pooled", 1f, 0.1f, 0.02f, 1, 0), 4, 0.01f)),
                completionReward = 0,
            ),
        )
        session.startWave()
        advance(session, 5f)
        check(session.state == SessionState.VICTORY)
        val enemiesCreated = session.createdEnemyCount

        session.restart()
        session.startWave()
        advance(session, 5f)

        check(session.state == SessionState.VICTORY)
        check(session.createdEnemyCount == enemiesCreated)
    }

    private fun advance(session: GameSession, seconds: Float) {
        var elapsed = 0f
        while (elapsed < seconds && session.state == SessionState.WAVE_ACTIVE) {
            val step = min(TEST_STEP_SECONDS, seconds - elapsed)
            session.update(step, TEST_ASPECT)
            elapsed += step
        }
    }

    private const val TEST_ASPECT = 0.48f
    private const val TEST_STEP_SECONDS = 0.02f
    private const val TEST_PLANET_HEALTH = 100
    private const val TEST_STARTING_CREDITS = 50
}
