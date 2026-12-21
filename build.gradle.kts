plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.1.20"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20"
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

val releaseLicenses = tasks.register<Sync>("releaseLicenses") {
    from("LICENSE", "NOTICE.md", "DEPENDENCIES.txt")
    from("LICENSES") { into("LICENSES") }
    into(layout.buildDirectory.dir("generated/licenseAssets"))
}

android {
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/licenseAssets"))
    buildTypes.configureEach { vcsInfo.include = false }
    namespace = "org.mensaplan.app"
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    compileSdk = 35
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    defaultConfig {
        applicationId = "org.mensaplan.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 22
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionName = "1.0.10"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
}

val appCode = requireNotNull(android.defaultConfig.versionCode)
val appVersion = requireNotNull(android.defaultConfig.versionName)
val metadataRoot = layout.projectDirectory.dir("fastlane/metadata/android")

val checkFdroidMetadata by tasks.registering {
    group = "verification"
    doLast {
        for (locale in listOf("de-DE", "en-US")) {
            val metadataDir = metadataRoot.dir(locale)
            for (name in listOf("title", "short_description", "full_description", "changelogs/$appCode")) {
                val file = metadataDir.file("$name.txt").asFile
                check(file.isFile && file.readText().isNotBlank()) { "Fehlender Text in $file" }
            }
            check(metadataDir.file("short_description.txt").asFile.readText().trim().length <= 80)
            check(metadataDir.file("changelogs/$appCode.txt").asFile.readText().trim().length <= 500)
            check(metadataDir.file("full_description.txt").asFile.readText().trim().length <= 4000)
            check(metadataDir.file("title.txt").asFile.readText().trim() == "Mensaplan")
            check(metadataDir.file("images/icon.png").asFile.isFile)
            check(metadataDir.dir("images/phoneScreenshots").asFile.listFiles().orEmpty().count { it.extension == "png" } >= 2)
        }
        println("F-Droid-Texte für $appVersion ($appCode) vorhanden")
    }
}

tasks.named("check") { dependsOn(checkFdroidMetadata) }
tasks.named("preBuild") { dependsOn(releaseLicenses) }
