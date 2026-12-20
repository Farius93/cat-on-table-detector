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

    // Deep Java Library: pre-trained YOLOv8 object detection on ONNX Runtime (CPU)
    implementation(platform("ai.djl:bom:0.33.0"))
    implementation("ai.djl:api")
    implementation("ai.djl.opencv:opencv")
    runtimeOnly("ai.djl.onnxruntime:onnxruntime-engine")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.16")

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
