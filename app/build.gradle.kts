@file:Suppress("DEPRECATION")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.example.alistmpv"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.alistmpv"
        minSdk = 32
        targetSdk = 36
        versionCode = 100
        versionName = "0.1.0-replica"

        ndk {
            // libplayer.so / libmpv.so / libffmpeg.so 仅有 arm64-v8a
            abiFilters += listOf("arm64-v8a")
        }

        // 凭据不入库：从 -P / local.properties / ~/.gradle/gradle.properties 读取
        val dandanplayAppId = (project.findProperty("dandanplayAppId") as String?) ?: ""
        val dandanplayAppSecret = (project.findProperty("dandanplayAppSecret") as String?) ?: ""
        buildConfigField("String", "DANDANPLAY_APP_ID", "\"$dandanplayAppId\"")
        buildConfigField("String", "DANDANPLAY_APP_SECRET", "\"$dandanplayAppSecret\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/INDEX.LIST"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(compose.ui)
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation(compose.runtime)
    implementation(compose.animation)
    implementation("androidx.compose.material:material-icons-core:1.7.3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")

    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.core:core-ktx:1.16.0")

    implementation("androidx.datastore:datastore-preferences:1.1.7")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("io.insert-koin:koin-android:4.2.2")

    // M2 网络存储：FTP / SMB（WebDAV 由 OkHttp 实现）
    implementation("commons-net:commons-net:3.13.0")
    implementation("com.hierynomus:smbj:0.15.0")
    implementation("org.bouncycastle:bcprov-jdk18on:1.85.2")
    implementation("net.engio:mbassador:1.3.2")

    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")

    // M8 DLNA 接收端/发送端的轻量 HTTP 服务
    implementation("org.nanohttpd:nanohttpd:2.3.1")

    // 在线翻译：ML Kit 离线翻译（官方 Maven 依赖，无需原版 libtranslate_jni.so）
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("com.google.mlkit:language-id:17.0.6")

    // 端侧语音识别：sherpa-onnx（SenseVoice / Paraformer / Dolphin / NeMo / Moonshine）
    implementation("k2-fsa.sherpa:sherpa-onnx-static-link-onnxruntime:2.0.4@aar")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
