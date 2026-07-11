plugins {
    kotlin("jvm")
}

group = "com.dinecore.database"

dependencies {
    implementation("org.flywaydb:flyway-core:9.22.0")
    implementation(kotlin("stdlib"))
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.9.3")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.9.3")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

