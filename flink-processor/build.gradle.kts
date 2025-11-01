plugins {
    kotlin("jvm") version "1.9.20"
    application
}

group = "com.koog.flink"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Flink
    implementation("org.apache.flink:flink-streaming-java:1.18.0")
    implementation("org.apache.flink:flink-clients:1.18.0")
    implementation("org.apache.flink:flink-connector-kafka:1.18.0")
    
    // Kotlin
    implementation("org.jetbrains.kotlin:kotlin-stdlib")
    
    // Logging
    implementation("ch.qos.logback:logback-classic:1.4.11")
    implementation("org.slf4j:slf4j-api:2.0.9")
    
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.koog.flink.FlinkTicketProcessorKt")
}
