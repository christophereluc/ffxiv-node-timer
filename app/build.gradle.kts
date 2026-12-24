import java.io.StringReader
import java.util.Locale
import java.util.Properties

plugins {
    id("com.android.application")
}

android {
    namespace = "com.christopherluc.ffxivnodetimer"
    compileSdk = 37
    compileSdkMinor = 1
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.christopherluc.ffxivnodetimer"
        minSdk = 24
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        dataBinding = true
        viewBinding = true
    }

    buildTypes {
        debug {
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

abstract class GenerateAdMobManifestTask : DefaultTask() {
    @get:Input
    abstract val adMobAppId: Property<String>

    @get:OutputFile
    abstract val outputManifest: RegularFileProperty

    @TaskAction
    fun generate() {
        val resolvedAppId = adMobAppId.get().ifBlank {
            throw IllegalStateException("ADMOB_APP_ID expected for release builds but not found")
        }
        val file = outputManifest.get().asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application>
                    <meta-data
                        android:name="com.google.android.gms.ads.APPLICATION_ID"
                        android:value="$resolvedAppId" />
                </application>
            </manifest>
            """.trimIndent() + "\n",
        )
    }
}

fun extractAdMobAppId(content: String): String = Properties()
    .apply { load(StringReader(content)) }
    .getProperty("ADMOB_APP_ID")
    ?.trim()
    .orEmpty()

fun loadAdMobAppId(isRelease: Boolean): Provider<String> {
    val secretsProvider = providers.fileContents(
        rootProject.layout.projectDirectory.file("secrets.properties"),
    ).asText.map(::extractAdMobAppId).orElse("")

    val localPropsProvider = providers.fileContents(
        rootProject.layout.projectDirectory.file("local.properties"),
    ).asText.map(::extractAdMobAppId).orElse("")

    val envProvider = providers.environmentVariable("ADMOB_APP_ID")
        .map { it.trim() }
        .orElse("")

    val resolved = secretsProvider
        .zip(localPropsProvider) { secret, local -> secret.ifEmpty { local } }
        .zip(envProvider) { propVal, envVal -> propVal.ifEmpty { envVal } }

    return if (isRelease) {
        resolved
    } else {
        resolved.map { it.ifEmpty { "ca-app-pub-3940256099942544~3347511713" } }
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        val appIdProvider = loadAdMobAppId(variant.buildType == "release")
        val variantCap = variant.name.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
        }
        val taskProvider = tasks.register<GenerateAdMobManifestTask>(
            "generate${variantCap}AdMobManifest",
        ) {
            description = "Sets adMobAppId"
            adMobAppId.set(appIdProvider)
        }
        variant.sources.manifests.addGeneratedManifestFile(
            taskProvider,
            GenerateAdMobManifestTask::outputManifest,
        )
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("com.google.android.gms:play-services-ads:25.6.0")
    implementation("com.google.firebase:firebase-analytics:24.0.0")
    implementation("androidx.loader:loader:1.2.0")
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")

    constraints {
        implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1") {
            because("Align transitive lifecycle lint checks with AGP 9 Lint API 16")
        }
    }

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}

if (file("google-services.json").exists()) {
    pluginManager.apply("com.google.gms.google-services")
}
