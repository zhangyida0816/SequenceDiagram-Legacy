import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    java
    id("org.jetbrains.intellij.platform") version "2.2.1"
}

group = "local.sequence.legacy151"
version = "1.5.6.4"
java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}
val home = providers.gradleProperty("ideaHome").orNull
if (home != null) require(file("$home/build.txt").readText().trim() == "IC-242.21829.142")

dependencies {
    intellijPlatform {
        if (home == null) intellijIdeaCommunity("2024.2.1", useInstaller = false) else local(home)
        bundledPlugin("com.intellij.java")
        pluginVerifier(providers.gradleProperty("verifierVersion").orElse("1.411").get())
        if (home == null) {
            testFramework(TestFrameworkType.Platform)
            testFramework(TestFrameworkType.Plugin.Java)
        }
    }
    if (home != null) testImplementation(files("$home/lib/testFramework.jar"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")
}
intellijPlatform {
    providers.gradleProperty("sandboxDir").orNull?.let { sandboxContainer.set(file(it)) }
    buildSearchableOptions.set(false)
    pluginConfiguration {
        ideaVersion { sinceBuild.set(providers.gradleProperty("compatSince").orElse("243")); untilBuild.set(providers.gradleProperty("compatUntil").orElse("263.*")) }
    }
    pluginVerification {
        ides {
            val verifyHomes = providers.gradleProperty("verifyIdeHomes").orNull
            if (verifyHomes != null) verifyHomes.split('|').filter { it.isNotBlank() }.forEach { local(it) }
            else if (home == null) ide("IC-2024.2.1") else local(home)
        }
    }
}
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-Xlint:deprecation")
}
// Identical SDK, tools and inputs should yield an identical distribution ZIP.
tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}
tasks.jar { from(listOf("LICENSE", "LICENSE-APACHE-2.0.txt", "NOTICE.txt")) { into("META-INF") } }
tasks.buildPlugin { archiveFileName.set("SequenceDiagram-Legacy-1.5.6.4-Java.zip") }
tasks.named("publishPlugin") { enabled = false }
tasks.test {
    maxHeapSize = "2g"
    testLogging { events("passed", "failed", "skipped"); showStandardStreams = true }
}
tasks.runIde { providers.gradleProperty("demoPath").orNull?.let { args(it) } }
