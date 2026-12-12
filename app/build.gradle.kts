plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.planetdefense"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.planetdefense"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

tasks.register<JavaExec>("runCoreCombatChecks") {
    dependsOn("compileDebugKotlin", "compileDebugUnitTestKotlin")
    classpath = files(
        layout.buildDirectory.dir("tmp/kotlin-classes/debugUnitTest"),
        layout.buildDirectory.dir("tmp/kotlin-classes/debug"),
        configurations.getByName("debugUnitTestRuntimeClasspath"),
    )
    mainClass.set("com.example.planetdefense.game.model.GameSessionChecks")
}

tasks.named("check") {
    dependsOn("runCoreCombatChecks")
}
