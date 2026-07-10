plugins {
    kotlin("jvm") version "1.9.10"
    application
}

group = "com.dinecore"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib"))
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("com.dinecore.AppKt")
}

tasks.test {
    useJUnitPlatform()
}
