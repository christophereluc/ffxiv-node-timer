import org.jlleitschuh.gradle.ktlint.reporter.ReporterType

// Top-level build file where you can add configuration options common to all subprojects/modules.
plugins {
  id("com.android.application") version "9.5.3" apply false
  id("com.google.gms.google-services") version "4.6.0" apply false
  id("org.jetbrains.kotlin.jvm") version "2.4.10" apply false
  id("org.jlleitschuh.gradle.ktlint") version "15.0.1"
  id("com.ncorti.ktfmt.gradle") version "0.29.0"
}

val requestedTasks = gradle.startParameter.taskNames.map { it.substringAfterLast(':') }
val isDebugBuild =
  requestedTasks.any { it.contains("debug", ignoreCase = true) } &&
    requestedTasks.none { it.contains("release", ignoreCase = true) }

ktfmt {
  googleStyle() // 2-space indentation (Google internal style)
}

ktlint {
  version.set("1.8.0")
  android.set(true)
  ignoreFailures.set(isDebugBuild)
  outputToConsole.set(true)
  reporters {
    reporter(ReporterType.PLAIN)
    reporter(ReporterType.CHECKSTYLE)
  }
  filter {
    exclude("**/generated/**")
    exclude("**/build/**")
  }
}

subprojects {
  apply(plugin = "com.ncorti.ktfmt.gradle")

  ktfmt {
    googleStyle()
  }

  tasks
    .matching { it.name == "preBuild" }
    .configureEach {
      dependsOn("ktfmtFormat")
    }
}

tasks.register<Delete>("clean") {
  group = "build"
  description = "Deletes the root project build directory."
  delete(rootProject.layout.buildDirectory)
}
