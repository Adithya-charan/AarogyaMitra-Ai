plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.hc05.companion.core.ai.nativeengine"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:ai-contract"))
    implementation(project(":core:ai-runtime"))
    implementation(libs.litertlm.android)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
}
