plugins {
    kotlin("jvm") version "2.4.0"
    application
    java
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(18)
}

sourceSets {
    getByName("main") {
        java.srcDir("src")
        kotlin.srcDir("src")
    }
}

tasks.test {
    useJUnitPlatform()
}

application {
    mainClass = "lab3.Stage1RunnerKt"
}