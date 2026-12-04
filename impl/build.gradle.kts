plugins {
    val kotlinVersion = "2.3.20"
    kotlin("jvm") version kotlinVersion
    id("com.gradleup.shadow") version "9.4.0"
}

group = "io.github.onlaait"

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":core"))
    implementation("org.apache.logging.log4j:log4j-slf4j2-impl:2.26.0")
    implementation("com.github.ajalt.mordant:mordant:3.0.2")
    val adventureVersion = "4.26.1"
    implementation("net.kyori:adventure-text-serializer-plain:$adventureVersion")

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(25)
}

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    archiveBaseName = "mc-server-pinger"
    archiveClassifier = ""
    mergeServiceFiles()
    manifest {
        attributes (
            "Main-Class" to "io.github.onlaait.mcserverpingerimpl.MainKt",
            "Enable-Native-Access" to "ALL-UNNAMED"
        )
    }
}
