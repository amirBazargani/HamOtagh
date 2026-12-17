plugins {
    kotlin("jvm")
    application
}

kotlin { jvmToolchain(17) }
application { mainClass.set("ir.dormitory.server.MainKt") }

dependencies {
    implementation(project(":core"))
    implementation("org.json:json:20250517")
    implementation("org.xerial:sqlite-jdbc:3.49.1.0")
    testImplementation("junit:junit:4.13.2")
}
