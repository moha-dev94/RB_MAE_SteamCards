plugins {
    // AGP 9 compile le Kotlin lui-même : plus besoin du plugin "kotlin-android".
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // lit le JSON des API dans nos data class
    alias(libs.plugins.ksp) // génère le code de Room et de Hilt
    alias(libs.plugins.hilt)
    jacoco // rapport de couverture des tests (tâche jacocoTestReport en bas du fichier)
}

android {
    namespace = "com.ludotheque"
    // Compose 1.13 exige l'API 37.1 (version « mineure » d'Android 17).
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.ludotheque"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        debug {
            // Mesure quelles lignes sont exécutées par les tests unitaires (fichier .exec lu par JaCoCo).
            enableUnitTestCoverage = true
        }
    }

    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

/**
 * ./gradlew jacocoTestReport → rapport HTML dans app/build/reports/jacoco/jacocoTestReport/html/index.html
 * On exclut le code généré (Hilt, Room…), les écrans Compose (*Screen.kt) et le thème :
 * ils ne contiennent pas de logique testable par des tests unitaires.
 */
tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Rapport de couverture des tests unitaires (variante debug)."
    dependsOn("testDebugUnitTest")

    val excludedClasses = listOf(
        // Code généré par Android, Hilt, Room et Compose
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/*_Factory*", "**/*_Impl*", "**/*_MembersInjector*", "**/*_HiltModules*",
        "**/Hilt_*", "**/*_GeneratedInjector*", "**/hilt_aggregated_deps/**", "**/dagger/**",
        "**/ComposableSingletons*",
        // Écrans Compose et thème
        "**/*ScreenKt*", "**/ui/theme/**",
    )
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
            exclude(excludedClasses)
        },
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"),
    )
    reports {
        html.required = true
        xml.required = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.runtime.compose) // collectAsStateWithLifecycle()
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.hilt.android)
    implementation(libs.hilt.lifecycle.viewmodel.compose) // hiltViewModel()
    ksp(libs.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx) // database.withTransaction { }
    ksp(libs.room.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
