plugins {
    java
    application
}

repositories {
    mavenCentral()
}

dependencies {
    // Vert.x stack
    implementation("io.vertx:vertx-core:4.5.1")
    implementation("io.vertx:vertx-web:4.5.1")
    implementation("io.vertx:vertx-auth-jwt:4.5.1")

    // JWT
    implementation("io.jsonwebtoken:jjwt-api:0.12.5")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.5")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.5")

    // JSON
    implementation("com.fasterxml.jackson.core:jackson-databind:2.16.1")
}

application {
    mainClass.set("com.kuryentech.server.MainVerticle")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// Enable parallel execution and build caching for speed
tasks.withType<org.gradle.api.tasks.GradleBuild>().configureEach {
    // This is for the wrapper; the project itself doesn't need special flags.
    // Build speed is controlled via gradle.properties in the project root.
}