package com.example.planetdefense.game.model

data class DefenderDefinition(
    val id: String,
    val damage: Float,
    val shotsPerSecond: Float,
    val range: Float,
    val projectileSpeed: Float,
    val deploymentCost: Int,
) {
    init {
        require(id.isNotBlank())
        require(damage >= 0f)
        require(shotsPerSecond > 0f)
        require(range > 0f)
        require(projectileSpeed > 0f)
        require(deploymentCost >= 0)
    }
}

data class EnemyDefinition(
    val id: String,
    val health: Float,
    val speed: Float,
    val collisionRadius: Float,
    val planetDamage: Int,
    val reward: Int,
) {
    init {
        require(id.isNotBlank())
        require(health > 0f)
        require(speed > 0f)
        require(collisionRadius > 0f)
        require(planetDamage >= 0)
        require(reward >= 0)
    }
}

data class SpawnGroup(
    val enemy: EnemyDefinition,
    val amount: Int,
    val intervalSeconds: Float,
) {
    init {
        require(amount > 0)
        require(intervalSeconds >= 0f)
    }
}

data class WaveDefinition(
    val groups: List<SpawnGroup>,
    val completionReward: Int,
) {
    init {
        require(groups.isNotEmpty())
        require(completionReward >= 0)
    }
}

object FirstEncounter {
    val guardian = DefenderDefinition(
        id = "guardian",
        damage = 15f,
        shotsPerSecond = 2f,
        range = 0.92f,
        projectileSpeed = 1.45f,
        deploymentCost = 25,
    )

    val smallAsteroid = EnemyDefinition(
        id = "small_asteroid",
        health = 26f,
        speed = 0.13f,
        collisionRadius = 0.035f,
        planetDamage = 16,
        reward = 8,
    )

    val wave = WaveDefinition(
        groups = listOf(SpawnGroup(smallAsteroid, amount = 8, intervalSeconds = 0.85f)),
        completionReward = 20,
    )
}
