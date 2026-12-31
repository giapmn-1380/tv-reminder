plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// -PtimeScale=60: 1 phút giới hạn thành 1 giây, chỉ có tác dụng ở bản debug.
val timeScale = providers.gradleProperty("timeScale").map(String::toInt).orElse(1)

android {
    namespace = "com.giapmn.tvreminder"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.giapmn.tvreminder"
        minSdk = 28
        // Giữ ở 34: từ SDK 35, ứng dụng chạy nền không được chiếm audio focus để dừng video.
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("int", "TIME_SCALE", "1")
    }

    buildTypes {
        debug {
            buildConfigField("int", "TIME_SCALE", timeScale.get().toString())
            // Để setup-tv.sh nhận ra và không lỡ cài bản chạy nhanh lên tivi thật.
            if (timeScale.get() != 1) versionNameSuffix = "-x${timeScale.get()}"
        }
        release {
            // Cài qua ADB trong nhà, chưa cần khóa ký riêng.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        // Từ Android 13, đặt được ngôn ngữ riêng cho ứng dụng này, khác ngôn ngữ của tivi.
        generateLocaleConfig = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.tv.material)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.savedstate)
    implementation(libs.datastore)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)

    testImplementation(libs.junit)
}
