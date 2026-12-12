package com.example.planetdefense.game.model

import java.util.ArrayDeque
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

enum class SessionState {
    DEPLOYMENT,
    WAVE_ACTIVE,
    PAUSED,
    VICTORY,
    DEFEAT,
}

data class CombatHudSnapshot(
    val state: SessionState,
    val planetHealth: Int,
    val maxPlanetHealth: Int,
    val credits: Int,
    val activeEnemies: Int,
    val activeProjectiles: Int,
    val framesPerSecond: Float,
)

internal class Enemy {
    var definition: EnemyDefinition = FirstEncounter.smallAsteroid
    var x = 0f
    var y = 0f
    var health = 0f
    var generation = 0
    var active = false
}

internal class Projectile {
    var x = 0f
    var y = 0f
    var damage = 0f
    var speed = 0f
    var target: Enemy? = null
    var targetGeneration = 0
    var active = false
}

class GameSession(
    val defenderDefinition: DefenderDefinition = FirstEncounter.guardian,
    private val wave: WaveDefinition = FirstEncounter.wave,
    private val randomSeed: Long = DEFAULT_RANDOM_SEED,
    private val maxPlanetHealth: Int = DEFAULT_PLANET_HEALTH,
) {
    internal val enemies = ArrayList<Enemy>()
    internal val projectiles = ArrayList<Projectile>()
    private val enemyPool = EnemyPool()
    private val projectilePool = ProjectilePool()
    private val spawnedCounts = IntArray(wave.groups.size)
    private val nextSpawnTimes = FloatArray(wave.groups.size)
    private val random = Random(randomSeed)
    val defenderX = 0f
    val defenderY = DEFENDER_ORBIT_RADIUS
    private val initialCredits = STARTING_CREDITS - defenderDefinition.deploymentCost
    private var waveElapsedSeconds = 0f
    private var weaponCooldownSeconds = 0f
    private var planetHealthValue = maxPlanetHealth
    private var creditsValue = initialCredits
    private var completionRewardGranted = false
    private var worldAspect = DEFAULT_ASPECT

    var state: SessionState = SessionState.DEPLOYMENT
        private set

    val planetHealth: Int
        get() = planetHealthValue

    val credits: Int
        get() = creditsValue

    val activeEnemyCount: Int
        get() = enemies.size

    val activeProjectileCount: Int
        get() = projectiles.size

    val createdEnemyCount: Int
        get() = enemyPool.createdCount

    val createdProjectileCount: Int
        get() = projectilePool.createdCount

    init {
        require(maxPlanetHealth > 0)
        require(initialCredits >= 0) { "Starting credits must cover the pre-deployed defender" }
    }

    fun startWave() {
        if (state == SessionState.DEPLOYMENT) {
            state = SessionState.WAVE_ACTIVE
        }
    }

    fun togglePause() {
        state = when (state) {
            SessionState.WAVE_ACTIVE -> SessionState.PAUSED
            SessionState.PAUSED -> SessionState.WAVE_ACTIVE
            else -> state
        }
    }

    fun restart() {
        enemies.forEach(enemyPool::release)
        enemies.clear()
        projectiles.forEach(projectilePool::release)
        projectiles.clear()
        spawnedCounts.fill(0)
        nextSpawnTimes.fill(0f)
        waveElapsedSeconds = 0f
        weaponCooldownSeconds = 0f
        planetHealthValue = maxPlanetHealth
        creditsValue = initialCredits
        completionRewardGranted = false
        state = SessionState.DEPLOYMENT
        random.setSeed(randomSeed)
    }

    fun update(deltaSeconds: Float, aspect: Float) {
        if (state != SessionState.WAVE_ACTIVE || deltaSeconds <= 0f) {
            return
        }
        val delta = deltaSeconds.coerceAtMost(MAX_DELTA_SECONDS)
        worldAspect = aspect.coerceAtLeast(MIN_ASPECT)
        waveElapsedSeconds += delta

        spawnWaveEnemies()
        moveEnemies(delta)
        if (state != SessionState.WAVE_ACTIVE) {
            return
        }
        fireDefenderWeapon(delta)
        moveProjectiles(delta)
        resolveWaveCompletion()
    }

    fun snapshot(framesPerSecond: Float): CombatHudSnapshot = CombatHudSnapshot(
        state = state,
        planetHealth = planetHealthValue,
        maxPlanetHealth = maxPlanetHealth,
        credits = creditsValue,
        activeEnemies = enemies.size,
        activeProjectiles = projectiles.size,
        framesPerSecond = framesPerSecond,
    )

    private fun spawnWaveEnemies() {
        wave.groups.forEachIndexed { index, group ->
            while (
                spawnedCounts[index] < group.amount &&
                waveElapsedSeconds >= nextSpawnTimes[index]
            ) {
                spawnEnemy(group.enemy)
                spawnedCounts[index]++
                nextSpawnTimes[index] += group.intervalSeconds
                if (group.intervalSeconds == 0f) {
                    nextSpawnTimes[index] = Float.POSITIVE_INFINITY
                }
            }
        }
    }

    private fun spawnEnemy(definition: EnemyDefinition) {
        val angle = random.nextFloat() * TWO_PI
        var x = cos(angle) * SPAWN_RADIUS
        var y = sin(angle) * SPAWN_RADIUS
        val horizontalLimit = worldAspect * SPAWN_RADIUS
        if (abs(x) > horizontalLimit) {
            x = sign(x) * horizontalLimit
            y = (if (y < 0f) -1f else 1f) * sqrt(SPAWN_RADIUS * SPAWN_RADIUS - x * x)
        }
        val enemy = enemyPool.obtain(definition).apply {
            this.x = x
            this.y = y
        }
        enemies.add(enemy)
    }

    private fun moveEnemies(delta: Float) {
        var index = enemies.lastIndex
        while (index >= 0) {
            val enemy = enemies[index]
            val distance = sqrt(enemy.x * enemy.x + enemy.y * enemy.y)
            val contactDistance = PLANET_COLLISION_RADIUS + enemy.definition.collisionRadius
            if (distance <= contactDistance || distance - enemy.definition.speed * delta <= contactDistance) {
                planetHealthValue = (planetHealthValue - enemy.definition.planetDamage).coerceAtLeast(0)
                removeEnemyAt(index)
                if (planetHealthValue == 0) {
                    state = SessionState.DEFEAT
                    return
                }
            } else {
                val travel = enemy.definition.speed * delta
                val inverseDistance = 1f / distance
                enemy.x -= enemy.x * inverseDistance * travel
                enemy.y -= enemy.y * inverseDistance * travel
            }
            index--
        }
    }

    private fun fireDefenderWeapon(delta: Float) {
        weaponCooldownSeconds = (weaponCooldownSeconds - delta).coerceAtLeast(0f)
        if (weaponCooldownSeconds > 0f) {
            return
        }
        var target: Enemy? = null
        var nearestDistanceSquared = defenderDefinition.range * defenderDefinition.range
        enemies.forEach { enemy ->
            val dx = enemy.x - defenderX
            val dy = enemy.y - defenderY
            val distanceSquared = dx * dx + dy * dy
            if (distanceSquared <= nearestDistanceSquared) {
                target = enemy
                nearestDistanceSquared = distanceSquared
            }
        }
        val selectedTarget = target ?: return
        projectiles.add(
            projectilePool.obtain(
                x = defenderX,
                y = defenderY,
                damage = defenderDefinition.damage,
                speed = defenderDefinition.projectileSpeed,
                target = selectedTarget,
            ),
        )
        weaponCooldownSeconds = 1f / defenderDefinition.shotsPerSecond
    }

    private fun moveProjectiles(delta: Float) {
        var index = projectiles.lastIndex
        while (index >= 0) {
            val projectile = projectiles[index]
            val target = projectile.target
            if (target == null || !target.active || target.generation != projectile.targetGeneration) {
                removeProjectileAt(index)
                index--
                continue
            }
            val dx = target.x - projectile.x
            val dy = target.y - projectile.y
            val distance = sqrt(dx * dx + dy * dy)
            val travel = projectile.speed * delta
            if (distance <= travel + target.definition.collisionRadius) {
                target.health -= projectile.damage
                removeProjectileAt(index)
                if (target.health <= 0f) {
                    creditsValue += target.definition.reward
                    removeEnemy(target)
                }
            } else {
                val inverseDistance = 1f / distance
                projectile.x += dx * inverseDistance * travel
                projectile.y += dy * inverseDistance * travel
            }
            index--
        }
    }

    private fun removeEnemy(enemy: Enemy) {
        val index = enemies.indexOf(enemy)
        if (index >= 0) {
            removeEnemyAt(index)
        }
    }

    private fun removeEnemyAt(index: Int) {
        enemyPool.release(enemies.removeAt(index))
    }

    private fun removeProjectileAt(index: Int) {
        projectilePool.release(projectiles.removeAt(index))
    }

    private fun resolveWaveCompletion() {
        val allSpawned = wave.groups.indices.all { spawnedCounts[it] == wave.groups[it].amount }
        if (allSpawned && enemies.isEmpty()) {
            if (!completionRewardGranted) {
                creditsValue += wave.completionReward
                completionRewardGranted = true
            }
            state = SessionState.VICTORY
        }
    }

    private class EnemyPool {
        private val available = ArrayDeque<Enemy>()
        var createdCount = 0
            private set

        fun obtain(definition: EnemyDefinition): Enemy {
            val enemy = available.pollFirst() ?: Enemy().also { createdCount++ }
            enemy.generation++
            enemy.definition = definition
            enemy.health = definition.health
            enemy.active = true
            return enemy
        }

        fun release(enemy: Enemy) {
            enemy.active = false
            available.addLast(enemy)
        }
    }

    private class ProjectilePool {
        private val available = ArrayDeque<Projectile>()
        var createdCount = 0
            private set

        fun obtain(x: Float, y: Float, damage: Float, speed: Float, target: Enemy): Projectile {
            val projectile = available.pollFirst() ?: Projectile().also { createdCount++ }
            projectile.x = x
            projectile.y = y
            projectile.damage = damage
            projectile.speed = speed
            projectile.target = target
            projectile.targetGeneration = target.generation
            projectile.active = true
            return projectile
        }

        fun release(projectile: Projectile) {
            projectile.active = false
            projectile.target = null
            available.addLast(projectile)
        }
    }

    companion object {
        private const val DEFAULT_RANDOM_SEED = 5081L
        private const val DEFAULT_PLANET_HEALTH = 100
        private const val STARTING_CREDITS = 50
        private const val DEFENDER_ORBIT_RADIUS = 0.31f
        private const val PLANET_COLLISION_RADIUS = 0.21f
        private const val SPAWN_RADIUS = 0.92f
        private const val DEFAULT_ASPECT = 0.48f
        private const val MIN_ASPECT = 0.1f
        private const val MAX_DELTA_SECONDS = 0.05f
        private const val TWO_PI = (Math.PI * 2.0).toFloat()
    }
}
