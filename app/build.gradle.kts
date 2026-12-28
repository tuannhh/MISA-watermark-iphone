plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "vn.com.misa.watermark"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        // TẠM ĐẶT giống bản iOS, cần chủ dự án xác nhận trước khi đưa lên Google Play (không đổi được sau đó).
        applicationId = "vn.com.misa.watermark"
        // 29 = Android 10: từ bản này lưu ảnh vào thư viện không cần xin quyền nào.
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // CHỈ ĐỂ CÀI THỬ: ký bằng khoá debug của máy build. Trước khi phát hành phải thay bằng khoá chính thức của MISA.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // Tự khai báo tiếng Việt + tiếng Anh cho mục chọn ngôn ngữ riêng từng app (Android 13+).
    androidResources { generateLocaleConfig = true }
}

dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.core:core-ktx:1.20.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
