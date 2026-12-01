import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.isFile) {
        localPropertiesFile.inputStream().use(::load)
    }
}

fun signingValue(envName: String, propertyName: String): String? =
    providers.environmentVariable(envName).orNull
        ?: localProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }

fun gitOutput(vararg args: String): String? = runCatching {
    val output = providers.exec {
        workingDir = rootProject.projectDir
        commandLine("git", *args)
    }.standardOutput.asText.get().trim()
    output.takeIf { it.isNotBlank() }
}.getOrNull()
val releaseVersionPattern = Regex("""\d+(?:\.\d+){2,3}""")
val githubRefType = providers.environmentVariable("GITHUB_REF_TYPE").orNull
val githubRefName = providers.environmentVariable("GITHUB_REF_NAME").orNull
val ciReleaseVersionName = if (githubRefType == "tag") {
    requireNotNull(githubRefName?.takeIf(releaseVersionPattern::matches)) {
        "Release tag must be a 3- or 4-component numeric version: ${githubRefName.orEmpty()}"
    }
} else {
    null
}
val gitVersionName = ciReleaseVersionName
    ?: gitOutput("describe", "--tags", "--match", "[0-9]*", "--always", "--dirty")
    ?: "0.1.0"
// versionCode tracks master commit count at the branch point so feature-branch
// commits do not bump it (avoids install conflicts across branches).
val gitVersionCodeBase = sequenceOf("master", "origin/master")
    .mapNotNull { ref -> gitOutput("merge-base", "HEAD", ref) }
    .firstOrNull()
    ?: "HEAD"
val gitVersionCode = gitOutput("rev-list", "--count", gitVersionCodeBase)
    ?.toIntOrNull()
    ?.takeIf { it > 0 }
    ?: 1
// ABI set packaged into the APK. A CI run can narrow it (e.g. arm64 only) via
// -Pfuoevolve.abis=arm64-v8a without touching this file.
val fuoevolveAbis = providers.gradleProperty("fuoevolve.abis").orNull
    ?.split(',')
    ?.map { it.trim() }
    ?.filter { it.isNotEmpty() }
    ?.takeIf { it.isNotEmpty() }
    ?: listOf("arm64-v8a", "x86_64")
val fuoSigningStoreFile = signingValue("FUO_SIGNING_STORE_FILE", "fuo.signing.storeFile")
val fuoSigningStorePassword = signingValue("FUO_SIGNING_STORE_PASSWORD", "fuo.signing.storePassword")
val fuoSigningKeyAlias = signingValue("FUO_SIGNING_KEY_ALIAS", "fuo.signing.keyAlias")
val fuoSigningKeyPassword = signingValue("FUO_SIGNING_KEY_PASSWORD", "fuo.signing.keyPassword")
val hasFuoSigningConfig = listOf(
    fuoSigningStoreFile,
    fuoSigningStorePassword,
    fuoSigningKeyAlias,
    fuoSigningKeyPassword,
).all { !it.isNullOrBlank() }
android {
    namespace = "org.feeluown.mobile"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.feeluown.mobile"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = 35
        versionCode = gitVersionCode
        versionName = gitVersionName

        ndk { abiFilters += fuoevolveAbis }
    }

    sourceSets {
        getByName("main").assets.directories +=
            rootProject.file("shared/src/commonMain/resources").path
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        disable.add("NullSafeMutableLiveData")
    }

    signingConfigs {
        create("fuo") {
            if (hasFuoSigningConfig) {
                storeFile = rootProject.file(fuoSigningStoreFile!!)
                storePassword = fuoSigningStorePassword
                keyAlias = fuoSigningKeyAlias
                keyPassword = fuoSigningKeyPassword
            } else {
                // Committed debug identity. CI runners are ephemeral and the
                // action cache never persisted the auto-generated debug
                // keystore, so every build shipped a new signature and could
                // not upgrade in place (each install wiped the login).
                // This key only signs debug builds.
                storeFile = rootProject.file("androidApp/fuo-debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("fuo")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (hasFuoSigningConfig) {
                signingConfig = signingConfigs.getByName("fuo")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":core:model"))
    implementation(project(":playback:api"))
    implementation(project(":playback:runtime"))
    implementation(project(":persistence:listening"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.compose.material3.expressive)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.media3.datasource)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.jellyfin.media3.ffmpeg.decoder)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.lyricon.provider)
    testImplementation(kotlin("test-junit"))
}
