plugins {
    id("com.android.application") version "9.4.0"
}

val signingInputs = listOf(
    "FOCUSFONE_STORE_FILE",
    "FOCUSFONE_STORE_PASSWORD",
    "FOCUSFONE_KEY_ALIAS",
    "FOCUSFONE_KEY_PASSWORD"
).associateWith { providers.environmentVariable(it).orNull?.takeIf(String::isNotBlank) }

val releaseStore = signingInputs["FOCUSFONE_STORE_FILE"]?.let { file(it) }

android {
    namespace = "com.focusfone"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.focusfone"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"
    }

    signingConfigs {
        create("release") {
            storeFile = releaseStore
            storePassword = signingInputs["FOCUSFONE_STORE_PASSWORD"]
            keyAlias = signingInputs["FOCUSFONE_KEY_ALIAS"]
            keyPassword = signingInputs["FOCUSFONE_KEY_PASSWORD"]
        }
    }

    buildTypes {
        getByName("release") {
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
}

// Let debug builds run without secrets. Never silently produce an unsigned release.
val checkReleaseSigningInputs = tasks.register("checkReleaseSigningInputs") {
    val missing = signingInputs.filterValues { it == null }.keys.toList()
    val store = releaseStore
    doLast {
        check(missing.isEmpty()) {
            "Missing release signing settings: ${missing.joinToString()}. See README.md."
        }
        check(store != null && store.isFile && store.canRead()) {
            "FOCUSFONE_STORE_FILE must point to a readable keystore."
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.lifecycleTasks.registerPreBuild(checkReleaseSigningInputs)
    }
}
