plugins { id("com.android.application") }
android {
    namespace = "com.tuanphong.clock"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.tuanphong.clock"
        minSdk = 26
        targetSdk = 37
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "1.0.1"
    }
    val ksPath = System.getenv("KEYSTORE_PATH") ?: ""
    signingConfigs {
        create("rel") {
            if (ksPath.isNotEmpty()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("KEY_ALIAS") ?: ""
                keyPassword = System.getenv("KEY_PASSWORD") ?: ""
            }
        }
    }
    buildTypes {
        release {
            if (ksPath.isNotEmpty()) signingConfig = signingConfigs.getByName("rel")
            isMinifyEnabled = false
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("androidx.core:core:1.13.1")
}

// Đóng gói UI web vào APK để chạy offline khi GitHub Pages không vào được
val copyWebAssets by tasks.registering(Sync::class) {
    from(rootProject.file("..")) { include("index.html", "css/**", "js/**", "language/**", "img/**") }
    into(layout.projectDirectory.dir("src/main/assets/web"))
}
tasks.named("preBuild") { dependsOn(copyWebAssets) }
