plugins {
    kotlin("jvm")
    id("app.cash.sqldelight")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(providers.gradleProperty("javaVersion").get().toInt()))
    }
}

dependencies {
    implementation(kotlin("stdlib"))
    implementation("app.cash.sqldelight:jdbc-driver:2.0.2")
    implementation("org.postgresql:postgresql:42.7.3")
}

sqldelight {
    databases {
        create("DineCoreDatabase") {
            packageName.set("dinecore.data.postgresql")
            dialect("app.cash.sqldelight:postgresql-dialect:2.0.2")
        }
    }
}
