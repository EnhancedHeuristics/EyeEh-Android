pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

buildscript {
  configurations.configureEach {
    resolutionStrategy.eachDependency {
      val g = requested.group
      val n = requested.name
      val v = requested.version.orEmpty()
      if (g == "org.apache.httpcomponents" && n == "httpclient" && v.startsWith("4.") && v != "4.5.14") {
        useVersion("4.5.14")
        because("Patch CVE-2020-13956 (GHSA-7r82-7xv7-xcpj)")
      }
      if (g == "org.apache.commons" && n == "commons-lang3" && v.startsWith("3.") && v < "3.20.0") {
        useVersion("3.20.0")
        because("Patch CVE-2025-48924 (GHSA-j288-q9x7-2f5v)")
      }
    }
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

// Security floor for transitive build-plugin, KSP, and test classpath dependencies
// (clears CVE-2026-8763 / CVE-2026-12860 / CVE-2026-13506 / CVE-2026-5588 /
// CVE-2026-102554 / CVE-2024-29371 / CVE-2021-33813 / CVE-2025-48924 / CVE-2020-13956).
fun semverLt(cur: String, min: String): Boolean {
  val a = cur.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
  val b = min.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
  val len = maxOf(a.size, b.size)
  for (i in 0 until len) {
    val av = a.getOrElse(i) { 0 }
    val bv = b.getOrElse(i) { 0 }
    if (av != bv) return av < bv
  }
  return false
}

fun org.gradle.api.artifacts.Configuration.applyTransitiveSecurityFloor() {
  resolutionStrategy.eachDependency {
    val g = requested.group
    val n = requested.name
    val v = requested.version.orEmpty()
    when {
      g == "org.bouncycastle" && n in setOf("bcprov-jdk18on", "bcpkix-jdk18on", "bcutil-jdk18on") &&
        (v.isEmpty() || semverLt(v, "1.87")) -> {
        useVersion("1.87")
        because("Patch CVE-2026-8763, CVE-2026-12860, CVE-2026-13506, and CVE-2026-5588")
      }
      g == "com.google.guava" && n == "guava" && (v.isEmpty() || semverLt(v, "33.8.0")) -> {
        val flavor = if (v.endsWith("-android")) "33.8.0-android" else "33.8.0-jre"
        useVersion(flavor)
        because("Patch CVE-2026-102554 (GHSA-xxph-c9ww-hj94)")
      }
      g == "org.bitbucket.b_c" && n == "jose4j" && (v.isEmpty() || semverLt(v, "0.9.7")) -> {
        useVersion("0.9.7")
        because("Patch CVE-2024-29371 (GHSA-3677-xxcr-wjqv)")
      }
      g == "org.jdom" && n == "jdom2" && (v.isEmpty() || semverLt(v, "2.0.6.1")) -> {
        useVersion("2.0.6.1")
        because("Patch CVE-2021-33813 (GHSA-2363-cqg2-863c)")
      }
      g == "org.apache.commons" && n == "commons-lang3" && (v.isEmpty() || semverLt(v, "3.20.0")) -> {
        useVersion("3.20.0")
        because("Patch CVE-2025-48924 (GHSA-j288-q9x7-2f5v)")
      }
      g == "org.apache.httpcomponents" && n == "httpclient" && (v.isEmpty() || semverLt(v, "4.5.14")) -> {
        useVersion("4.5.14")
        because("Patch CVE-2020-13956 (GHSA-7r82-7xv7-xcpj)")
      }
    }
  }
}

gradle.beforeProject {
  buildscript.configurations.configureEach {
    applyTransitiveSecurityFloor()
  }
  configurations.configureEach {
    applyTransitiveSecurityFloor()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "EyeEh"

include(":app")
