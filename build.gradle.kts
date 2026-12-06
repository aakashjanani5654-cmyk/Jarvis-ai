plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
dependencies { }
android {
    namespace = "com.kakashi.jarvis"
    compileSdk = 34
    defaultConfig { applicationId = "com.kakashi.jarvis"; minSdk = 26; targetSdk = 33; versionCode = 1; versionName = "1.0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
