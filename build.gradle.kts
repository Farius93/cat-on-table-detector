plugins {
    application
}

group = "com.catdetector"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // OpenCV with bundled native libraries for Windows, Linux and macOS (webcam capture)
    implementation("org.openpnp:opencv:4.9.0-0")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "com.catdetector.App"
}

tasks.test {
    useJUnitPlatform()
}
