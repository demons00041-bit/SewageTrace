import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val googleWebClientId = (
    localProps.getProperty("GOOGLE_WEB_CLIENT_ID")
        ?: providers.gradleProperty("GOOGLE_WEB_CLIENT_ID").orNull
        ?: System.getenv("GOOGLE_WEB_CLIENT_ID")
        ?: ""
    ).trim()

android {
    namespace = "com.sewagetrace.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.sewagetrace.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "2.1-demo"
        resValue("string", "google_web_client_id", googleWebClientId)
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        resValues = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // 地图：MapLibre Native + OpenFreeMap 矢量瓦片（开源、免 Key、免费用，支持 3D 倾斜）
    // 用 OpenGL ES 版而不是默认的 Vulkan 版：模拟器和老机型兼容性更好
    implementation("org.maplibre.gl:android-sdk-opengl:13.7.1")

    // 持久化：Room（SQLite），注解处理走 KSP
    implementation("androidx.room:room-runtime:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    // 真实 Google 登录：Android Credential Manager + Google ID（未配 GOOGLE_WEB_CLIENT_ID 时自动降级演示选择器）
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    debugImplementation("androidx.compose.ui:ui-tooling")

    // 单元测试（JVM）：android.jar 里的 org.json 是空桩，测试要用真实实现
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")

    // 仪器测试（真机/模拟器）：AI 性能评估用例在本机引擎上跑联网样本
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
