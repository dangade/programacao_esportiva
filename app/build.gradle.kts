import java.io.File
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "br.com.esportesnatv"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.esportesnatv"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Network & Parsing
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jsoup:jsoup:1.18.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

fun sha256Of(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(8192)
        var read = input.read(buffer)
        while (read > 0) {
            digest.update(buffer, 0, read)
            read = input.read(buffer)
        }
    }
    return digest.digest().joinToString("") { b -> "%02x".format(b) }
}

fun registerArchiveApkTask(variantName: String, apkFileName: String): TaskProvider<Task> {
    val capitalized = variantName.replaceFirstChar { it.uppercase() }
    val versionName = android.defaultConfig.versionName ?: "1.0.0"

    return tasks.register("archive${capitalized}Apk") {
        group = "distribution"
        description = "Arquiva uma nova revisão do APK ($variantName) se houver alteração e atualiza Programação Esportiva.apk na raiz."

        doLast {
            val builtApk = layout.buildDirectory
                .file("outputs/apk/$variantName/$apkFileName")
                .get()
                .asFile

            if (!builtApk.exists()) {
                logger.lifecycle("APK não encontrado em ${builtApk.absolutePath}; pulando arquivamento.")
                return@doLast
            }

            val releasesDir = rootProject.file("releases").apply { mkdirs() }
            val revRegex = Regex("^Programação Esportiva-v.+-r(\\d+)\\.apk$")
            val existingRevisions = releasesDir.listFiles()
                ?.mapNotNull { file ->
                    val rev = revRegex.matchEntire(file.name)?.groupValues?.get(1)?.toIntOrNull()
                    if (rev != null) rev to file else null
                }
                ?.sortedBy { it.first }
                .orEmpty()

            val latestEntry = existingRevisions.lastOrNull()
            val newHash = sha256Of(builtApk)
            val latestHash = latestEntry?.second?.let { sha256Of(it) }

            if (latestHash != newHash) {
                val nextRev = (latestEntry?.first ?: 0) + 1
                val revTag = "r%03d".format(nextRev)
                val archivedName = "Programação Esportiva-v$versionName-$revTag.apk"
                val archivedFile = releasesDir.resolve(archivedName)
                builtApk.copyTo(archivedFile, overwrite = false)
                logger.lifecycle("Nova revisão arquivada: ${archivedFile.relativeTo(rootProject.projectDir)}")

                val changelogFile = releasesDir.resolve("CHANGELOG.md")
                val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                val notesProp = (project.findProperty("releaseNotes") as? String)?.trim().orEmpty()
                val notesLines = if (notesProp.isNotEmpty()) {
                    notesProp.lines().filter { it.isNotBlank() }.joinToString("\n") { "  - ${it.trim().removePrefix("-").trim()}" }
                } else {
                    "  - Atualização automática do APK ($variantName)."
                }
                val entry = buildString {
                    appendLine("## v$versionName-$revTag — $timestamp")
                    appendLine("- **Arquivo:** `$archivedName`")
                    appendLine("- **SHA-256:** `$newHash`")
                    appendLine("- **Mudanças:**")
                    appendLine(notesLines)
                    appendLine()
                }
                val header = "# Log de Revisões — Programação Esportiva (APK)\n\nHistórico automático de revisões arquivadas do APK. A cópia mais recente fica sempre disponível na raiz do projeto em `Programação Esportiva.apk`.\n\n---\n\n"
                if (!changelogFile.exists()) {
                    changelogFile.writeText(header + entry)
                } else {
                    val existingText = changelogFile.readText()
                    val marker = "---\n\n"
                    val idx = existingText.indexOf(marker)
                    val updated = if (idx >= 0) {
                        existingText.substring(0, idx + marker.length) + entry + existingText.substring(idx + marker.length)
                    } else {
                        header + entry + existingText
                    }
                    changelogFile.writeText(updated)
                }
                logger.lifecycle("Changelog atualizado: ${changelogFile.relativeTo(rootProject.projectDir)}")
            } else {
                logger.lifecycle("APK sem alterações em relação à revisão ${latestEntry.second.name}; nenhuma nova revisão criada.")
            }

            val rootLatestApk = rootProject.file("Programação Esportiva.apk")
            builtApk.copyTo(rootLatestApk, overwrite = true)
            logger.lifecycle("Cópia mais recente atualizada em: ${rootLatestApk.relativeTo(rootProject.projectDir)}")
        }
    }
}

val archiveDebugApk = registerArchiveApkTask("debug", "app-debug.apk")
val archiveReleaseApk = registerArchiveApkTask("release", "app-release.apk")

afterEvaluate {
    tasks.findByName("assembleDebug")?.finalizedBy(archiveDebugApk)
    tasks.findByName("assembleRelease")?.finalizedBy(archiveReleaseApk)
}

