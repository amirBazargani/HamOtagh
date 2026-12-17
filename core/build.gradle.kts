plugins { kotlin("jvm") }

kotlin { jvmToolchain(17) }

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    // Android supplies org.json at runtime.
    compileOnly("org.json:json:20250517")
}
