plugins { id("com.android.application") }

android {
    namespace = "dev.yu.redclock"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.yu.redclock"
        minSdk = 29
        targetSdk = 35
        versionCode = 4
        versionName = "2.2"
        resourceConfigurations += listOf("pt", "en")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
