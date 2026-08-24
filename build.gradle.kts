plugins {
    java
    application
}

group = "tech.kuryentech"
version = "0.1.0-SNAPSHOT"
description = "Kuryentech Automated Electricity Billing and Monitoring System server."

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

application {
    mainClass.set("tech.kuryentech.server.Main")

    applicationDefaultJvmArgs = listOf(
        "-Dfile.encoding=UTF-8"
    )
}

dependencies {
    implementation(libs.vertx.core)
    implementation(libs.vertx.web)
    implementation(libs.vertx.mqtt)
    
    compileOnly(libs.vertx.codegen)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<org.gradle.api.tasks.compile.JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(
        listOf(
            "-parameters",
            "-Xlint:all",
            "-Xlint:-processing"
        )
    )
    options.release.set(25)
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    useJUnitPlatform()

    testLogging {
        events("failed", "skipped", "passed")
    }

    systemProperty("file.encoding", "UTF-8")
}

tasks.named<org.gradle.api.tasks.JavaExec>("run") {
    workingDir = rootDir
}

tasks.withType<org.gradle.api.tasks.bundling.AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.wrapper {
    gradleVersion = "9.7.1"
    distributionType = org.gradle.api.tasks.wrapper.Wrapper.DistributionType.BIN
}