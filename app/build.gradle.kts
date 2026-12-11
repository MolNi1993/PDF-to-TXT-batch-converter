import java.util.Properties

plugins {
    id("com.android.application")
}

/** Reads an optional UTF-8 properties file from the project folder. */
fun loadProps(name: String): Properties = Properties().apply {
    val file = rootProject.file(name)
    if (file.isFile) file.reader(Charsets.UTF_8).use { load(it) }
}

/** Expands a leading "~/" to the home folder of the build machine. */
fun homePath(path: String): String =
    if (path.startsWith("~/") || path.startsWith("~\\")) System.getProperty("user.home") + path.substring(1) else path

// Signing data for the GitHub edition (optional, never committed).
val githubSigning = loadProps("github-signing.properties")
val hasGithubSigning = githubSigning.getProperty("storeFile") != null

android {
    namespace = "app.pdftotxt"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
    }

    signingConfigs {
        if (hasGithubSigning) {
            create("github") {
                storeFile = rootProject.file(homePath(githubSigning.getProperty("storeFile")))
                storePassword = githubSigning.getProperty("storePassword")
                keyAlias = githubSigning.getProperty("keyAlias")
                keyPassword = githubSigning.getProperty("keyPassword")
            }
        }
    }

    flavorDimensions += "edition"
    productFlavors {
        create("github") {
            dimension = "edition"
            applicationId = "app.pdftotxt"
            resValue("string", "app_name", "PDF → TXT")
            buildConfigField("String", "DEFAULT_LANGUAGE", "\"en\"")
            buildConfigField("boolean", "LANGUAGE_PICKER_ON_FIRST_START", "true")
            if (hasGithubSigning) signingConfig = signingConfigs.getByName("github")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    dependenciesInfo {
        // No Google-encrypted dependency metadata in the APK.
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2/")
            it.systemProperty("robolectric.dependency.repo.id", "central-mirror")
            it.maxHeapSize = "3g"
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
