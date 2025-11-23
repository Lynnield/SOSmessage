plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.sossenderosmdroid"
    compileSdk {
        version = release(34)
    }

    defaultConfig {
        applicationId = "com.example.sossenderosmdroid"
        minSdk = 23
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    
    // CoordinatorLayout (required for layout_gravity in CoordinatorLayout)
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    
    // CardView (for location info card)
    implementation("androidx.cardview:cardview:1.0.0")
    
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}