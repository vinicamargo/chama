import java.time.Duration
import java.util.Properties

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

val mockHojeProp = localProperties.getProperty("MOCK_HOJE_DEV", "").replace("\"", "")
val mockHojeDev = "\"$mockHojeProp\""

// Assinatura de release lida do local.properties (fora do git).
// Só é aplicada se as 4 chaves RELEASE_* estiverem preenchidas.
val releaseStoreFile: String? = localProperties.getProperty("RELEASE_STORE_FILE")
val temAssinaturaRelease = listOf(
    releaseStoreFile,
    localProperties.getProperty("RELEASE_STORE_PASSWORD"),
    localProperties.getProperty("RELEASE_KEY_ALIAS"),
    localProperties.getProperty("RELEASE_KEY_PASSWORD")
).all { !it.isNullOrBlank() }

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("jacoco")
    alias(libs.plugins.sonarqube)
}

// Esquemas do Room versionados no git, para escrever e conferir migrações
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.example.chama"
    // Exigido pelas bibliotecas; quem ativa os comportamentos novos do Android é o targetSdk
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.example.chama"
        minSdk = 29
        targetSdk = 36
        // Única definição da versão do app. Como lançar: seção "Lançar uma versão" do README
        versionCode = 2
        versionName = "1.1.0"

        // Feature de foto dos crismandos (avatar, câmera/galeria, zoom).
        // Desligada nesta turma; mude para "true" para reativar.
        buildConfigField("Boolean", "FEATURE_FOTO_CRISMANDO", "false")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (temAssinaturaRelease) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = localProperties.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = localProperties.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = localProperties.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (temAssinaturaRelease) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }

    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "CHAMA (DEV)")
            buildConfigField("String", "DATA_CORTE_MOCK", mockHojeDev)
        }
        create("prod") {
            dimension = "environment"
            resValue("string", "app_name", "CHAMA")
            buildConfigField("String", "DATA_CORTE_MOCK", "\"\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        resValues = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // Os testes de tela abrem a MainActivity, que precisa dos recursos do app
            isIncludeAndroidResources = true
            all { teste ->
                // Testes de tela são lentos: só com -PtestesDeTela (usado pelo .githooks/pre-push)
                // ou quando pedidos pelo nome com --tests
                val pedidosPeloNome = gradle.startParameter.taskRequests.any { "--tests" in it.args }
                if (project.hasProperty("testesDeTela")) {
                    teste.filter.includeTestsMatching("com.example.chama.telas.*")
                    // Uma tela que nunca para de se redesenhar travaria o push para sempre
                    teste.timeout.set(Duration.ofMinutes(5))
                } else if (!pedidosPeloNome) {
                    teste.filter.excludeTestsMatching("com.example.chama.telas.*")
                }
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.image.cropper)

    // Testes unitários (JVM)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.androidx.junit.ktx)
    testImplementation(libs.androidx.work.testing)
    // Banco SQLite de verdade nos testes da JVM (migrações e backup)
    testImplementation(libs.robolectric)
    // Testes de tela
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    // Testes instrumentados
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

// Em ui/components, só os arquivos com @Composable ficam fora da cobertura: os demais são
// regras em Kotlin puro (cálculos, formulários) e têm testes unitários.
val arquivosComposable: List<String> = fileTree("src/main/java/com/example/chama/ui/components") {
    include("**/*.kt")
}.filter { "@Composable" in it.readText() }.map { it.nameWithoutExtension }.sorted()

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.register<JacocoReport>("jacocoCombinedReport") {
    dependsOn("testDevDebugUnitTest", "connectedDevDebugAndroidTest")

    group = "Reporting"
    description = "Gera o relatório de cobertura unificado (Unitários + Instrumentados)"

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val fileFilter = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        "android/**/*.*",
        "**/ComposableSingletons*",
        "**/*_Factory*",
        "**/*_Impl*",
        "**/*_ViewBinding*",
        "**/ui/screens/**",
        "**/ui/theme/**",
        "**/MainActivity*.*",
        "**/ChamaApplication*.*",
        "**/PdfPresencaGenerator*.*",
        "**/PdfFichasGenerator*.*",
        "**/PdfAcertoRifasGenerator*.*",
        "**/PdfPassageirosGenerator*.*"
    ) + arquivosComposable.map { "**/ui/components/**/${it}Kt*.class" }

    val buildDir = project.layout.buildDirectory.get().asFile

    // Caminho real identificado pelo comando 'find'
    val kotlinClassesDir = File(buildDir, "intermediates/built_in_kotlinc/devDebug/compileDevDebugKotlin/classes")
    val javaClassesDir = File(buildDir, "intermediates/javac/devDebug/compileDevDebugJavaWithJavac/classes")

    val classTrees = listOf(kotlinClassesDir, javaClassesDir)
        .filter { it.exists() }
        .map { dir ->
            fileTree(dir) {
                exclude(fileFilter)
            }
        }

    classDirectories.setFrom(files(classTrees))

    val mainSrc = "${project.projectDir}/src/main/java"
    sourceDirectories.setFrom(files(mainSrc))

    // Filtra apenas arquivos binários de execução que realmente existem no disco
    val execLocal = File(buildDir, "outputs/unit_test_code_coverage/devDebugUnitTest/testDevDebugUnitTest.exec")
    val execLocalAlt = File(buildDir, "jacoco/testDevDebugUnitTest.exec")
    val execConnected = fileTree(File(buildDir, "outputs/code_coverage/devDebugAndroidTest/connected")) {
        include("**/*.ec")
    }

    val validExecData = mutableListOf<Any>()
    if (execLocal.exists()) validExecData.add(execLocal)
    else if (execLocalAlt.exists()) validExecData.add(execLocalAlt)
    validExecData.add(execConnected)

    executionData.setFrom(files(validExecData))
}

sonar {
    properties {
        property("sonar.projectKey", "vinicamargo_chama")
        property("sonar.projectName", "CHAMA")
        property("sonar.organization", "vinicamargo")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.sourceEncoding", "UTF-8")
        // Imagens binárias em res/ não são código; sem isso o Sonar tenta lê-las como UTF-8.
        property("sonar.exclusions", "**/*.png,**/*.webp,**/*.jpg,**/*.jpeg,**/*.gif")

        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            listOf(
                "${layout.buildDirectory.get()}/reports/coverage/test/dev/debug/report.xml",
                "${layout.buildDirectory.get()}/reports/coverage/test/devDebug/report.xml",
                "${layout.buildDirectory.get()}/reports/jacoco/createDevDebugUnitTestCoverageReport/createDevDebugUnitTestCoverageReport.xml"
            ).joinToString(",")
        )

        property(
            "sonar.coverage.exclusions",
            (listOf(
                "**/MainActivity*.*",
                "**/ChamaApplication*.*",
                "**/theme/**",
                "**/ui/screens/**",
                "**/navigation/**",
                "**/PdfPresencaGenerator*.*",
                "**/PdfFichasGenerator*.*",
                "**/PdfAcertoRifasGenerator*.*",
                "**/PdfPassageirosGenerator*.*",
                "**/NotificacaoAgendador*.*",
                "**/BackupAgendador*.*",
                "**/BackupWorker*.*"
            ) + arquivosComposable.map { "**/ui/components/**/$it.kt" }).joinToString(",")
        )
    }
}

dependencyLocking {
    lockAllConfigurations()
}