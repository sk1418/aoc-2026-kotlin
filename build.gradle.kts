plugins {
    kotlin("jvm") version "2.4.10"
    application
}

application {
    mainClass.set(providers.gradleProperty("day").orElse("01").map { "Day${it}Kt" })
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
}

java {
    targetCompatibility = JavaVersion.VERSION_26
}

tasks {
    sourceSets {
        main {
            kotlin.srcDirs("src")
        }
    }
    wrapper {
        gradleVersion = "9.9.3"
    }
}