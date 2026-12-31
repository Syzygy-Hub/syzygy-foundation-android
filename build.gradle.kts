plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    id("maven-publish")
}

// Single canonical version source — bump only this value on each release.
val syzygyVersion = "3.5.7"

group = "com.github.Syzygy-Hub"
version = syzygyVersion

kotlin {
    jvmToolchain(17)
    coreLibrariesVersion = "2.2.10"
    compilerOptions {
        languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_2)
        apiVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_2)
    }
    // Interface default methods are compiled as in 3.5.0, so apps built against it still link.
    compilerOptions { freeCompilerArgs.add("-jvm-default=disable") }
}

// ---------------------------------------------------------------------------
// Source sets
// ---------------------------------------------------------------------------

sourceSets {
    main {
        kotlin.srcDirs("src/main/kotlin")
    }
    // testingSupport: a dedicated source set whose classes are NOT included in
    // the release artifact. Consumers add the testingSupport JAR only in their
    // test/debug configurations.
    create("testingSupport") {
        kotlin.srcDirs("src/testingSupport/kotlin")
        compileClasspath += sourceSets["main"].output
        runtimeClasspath += sourceSets["main"].output
    }
}

dependencies {
    // kotlinx-coroutines-core is JetBrains first-party (part of the Kotlin
    // toolchain) and is required for StateFlow used by AuthProvider and
    // ConnectivityProvider. api(): StateFlow is part of the public contracts.
    api(libs.kotlinx.coroutines.core)

    // testingSupport compileOnly depends on main — no extra runtime deps.
    "testingSupportImplementation"(libs.kotlinx.coroutines.core)

    // Unit tests — JUnit 5 (Jupiter) via the Kotlin test wrapper.
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    // Make testingSupport classes available inside the test source set so that
    // tests can use MockLogger, SpyAnalyticsProvider, FixedTimeProvider, etc.
    testImplementation(sourceSets["testingSupport"].output)
}

// ---------------------------------------------------------------------------
// Publishing — JitPack
// ---------------------------------------------------------------------------

// Artifact for the main runtime source set (released to JitPack).
val mainSourcesJar =
    tasks.register<Jar>("mainSourcesJar") {
        archiveClassifier.set("sources")
        from(sourceSets["main"].allSource)
    }

// Artifact for the testingSupport source set (separate classifier; consumed
// only in test/debug configurations by downstream modules).
val testingSupportJar =
    tasks.register<Jar>("testingSupportJar") {
        archiveClassifier.set("testing-support")
        from(sourceSets["testingSupport"].output)
        dependsOn(tasks.named("compileTestingSupportKotlin"))
    }

val testingSupportSourcesJar =
    tasks.register<Jar>("testingSupportSourcesJar") {
        archiveClassifier.set("testing-support-sources")
        from(sourceSets["testingSupport"].allSource)
    }

publishing {
    publications {
        create<MavenPublication>("release") {
            pom {
                developers {
                    developer {
                        id.set("aks5686")
                        name.set("Ayush Kumar Sethi")
                        url.set("https://github.com/aks5686")
                    }
                }
            }
            from(components["java"])
            groupId = "com.github.Syzygy-Hub"
            artifactId = "syzygy-foundation-android"
            version = syzygyVersion
            artifact(mainSourcesJar)
        }
        create<MavenPublication>("testingSupport") {
            pom {
                developers {
                    developer {
                        id.set("aks5686")
                        name.set("Ayush Kumar Sethi")
                        url.set("https://github.com/aks5686")
                    }
                }
            }
            groupId = "com.github.Syzygy-Hub"
            artifactId = "syzygy-foundation-android-testing"
            version = syzygyVersion
            artifact(testingSupportJar)
            artifact(testingSupportSourcesJar)
            // No software component backs this publication, so the POM has to
            // declare what the testing classes need.
            pom.withXml {
                val dependencies = asNode().appendNode("dependencies")
                listOf(
                    Triple("com.github.Syzygy-Hub", "syzygy-foundation-android", syzygyVersion),
                    Triple("org.jetbrains.kotlinx", "kotlinx-coroutines-core", libs.versions.coroutines.get()),
                ).forEach { (group, artifact, dependencyVersion) ->
                    dependencies.appendNode("dependency").apply {
                        appendNode("groupId", group)
                        appendNode("artifactId", artifact)
                        appendNode("version", dependencyVersion)
                        appendNode("scope", "compile")
                    }
                }
            }
        }
    }
}

// Use JUnit Platform (JUnit 5) as the test engine.
tasks.withType<Test> {
    useJUnitPlatform()
    // The version test reads the manifest, so a manifest change must re-run tests.
    inputs.file("syzygy.yml")
}

// ---------------------------------------------------------------------------
// ktlint — lint main and testingSupport Kotlin sources directly via ktlint-cli
// (the ktlint-gradle plugin's source-set auto-discovery is unreliable in
// non-standard source set configurations; driving ktlint-cli directly is the
// same approach used in syzygy-ui-android).
// ---------------------------------------------------------------------------

// TODO(2026-09-29): Gradle 10 — configurations.create("ktlintCli") without declaring
// isCanBeResolved/isCanBeConsumed triggers a deprecation warning about configuration
// resolution mutability. Set isCanBeResolved = true and isCanBeConsumed = false when
// migrating to Gradle 10.
// Remove when migrating to Gradle 10. See: https://docs.gradle.org/current/userguide/upgrading_version_8.html
val ktlintCli = configurations.create("ktlintCli")

dependencies {
    ktlintCli(libs.ktlint.cli)
}

val ktlintCheckSources =
    tasks.register<JavaExec>("ktlintCheckSources") {
        group = "verification"
        description = "Runs ktlint against src/main/**/*.kt and src/testingSupport/**/*.kt"
        classpath = ktlintCli
        mainClass.set("com.pinterest.ktlint.Main")
        args = listOf("src/main/**/*.kt", "src/testingSupport/**/*.kt")
        workingDir = project.projectDir
    }

tasks.named("ktlintCheck") {
    dependsOn(ktlintCheckSources)
}

val ktlintFormatSources =
    tasks.register<JavaExec>("ktlintFormatSources") {
        group = "formatting"
        description = "Auto-fixes ktlint violations in src/**/*.kt"
        classpath = ktlintCli
        mainClass.set("com.pinterest.ktlint.Main")
        args = listOf("-F", "src/main/**/*.kt", "src/testingSupport/**/*.kt")
        workingDir = project.projectDir
    }

tasks.named("ktlintFormat") {
    dependsOn(ktlintFormatSources)
}
