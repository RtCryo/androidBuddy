plugins {
    alias(libs.plugins.android.application)
}

// Values of the installation, never committed: -Phomebuddy.domain, -Phomebuddy.address, -Phomebuddy.ca
val domain = providers.gradleProperty("homebuddy.domain")
val address = providers.gradleProperty("homebuddy.address")
val caFile = providers.gradleProperty("homebuddy.ca")
val keystore = providers.gradleProperty("homebuddy.keystore")
val keystorePassword = providers.gradleProperty("homebuddy.keystorePassword")

// release-please keeps the version in this file.
val version = rootProject.file("version.txt").readText().trim()
val (major, minor, patch) = version.split('.').map { it.toInt() }

android {
    namespace = "dev.homebuddy.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"
    defaultConfig {
        applicationId = "dev.homebuddy.app"
        minSdk = 26
        targetSdk = 37
        versionCode = maxOf(1, major * 10_000 + minor * 100 + patch)
        versionName = version
        buildConfigField("String", "DOMAIN", "\"${domain.get()}\"")
        buildConfigField("String", "ADDRESS", "\"${address.get()}\"")
    }
    buildFeatures { buildConfig = true }
    // The app switches its language itself, so a bundle must not leave a language out.
    bundle { language { enableSplit = false } }
    signingConfigs {
        if (keystore.isPresent) {
            create("release") {
                storeFile = file(keystore.get())
                storePassword = keystorePassword.get()
                keyAlias = "homebuddy"
                keyPassword = keystorePassword.get()
            }
        }
    }
    buildTypes {
        // The same key, so that a debug build can replace the installed app without removing its data.
        debug { signingConfig = signingConfigs.findByName("release") ?: signingConfig }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }
    lint {
        warningsAsErrors = true
        // Newer versions are Renovate's business and must not fail a build on their own.
        disable += listOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

/** Writes the CA and the trust rules for it into generated resources. */
abstract class TrustResources : DefaultTask() {
    @get:Input abstract val domain: Property<String>
    @get:InputFile abstract val ca: RegularFileProperty
    @get:OutputDirectory abstract val out: DirectoryProperty

    @TaskAction
    fun write() {
        val dir = out.get().asFile
        dir.resolve("raw").mkdirs()
        dir.resolve("xml").mkdirs()
        ca.get().asFile.copyTo(dir.resolve("raw/homebuddy_ca.crt"), overwrite = true)
        dir.resolve("xml/network_security_config.xml").writeText(
            """
            <network-security-config>
                <base-config cleartextTrafficPermitted="false" />
                <domain-config cleartextTrafficPermitted="false">
                    <domain includeSubdomains="true">${domain.get()}</domain>
                    <trust-anchors><certificates src="@raw/homebuddy_ca" /></trust-anchors>
                </domain-config>
            </network-security-config>
            """.trimIndent(),
        )
    }
}

val trustResources = tasks.register<TrustResources>("trustResources") {
    domain.set(providers.gradleProperty("homebuddy.domain"))
    ca.set(layout.file(caFile.map { file(it) }))
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(trustResources, TrustResources::out)
    }
}

dependencies {
    implementation(libs.androidx.webkit)
    testImplementation(libs.junit)
}
