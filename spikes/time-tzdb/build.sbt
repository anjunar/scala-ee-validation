// Phase V3 spike (docs/v3/report.md): does scala-java-time 2.6.0 on Scala.js find the system's default zone without
// scala-java-time-tzdb, as `-time`'s default clock (ClockProvider.System) needs? Two modules over the same source:
//   bare   scala-java-time only, as `-time` depends on it
//   tzdb   with scala-java-time-tzdb
//   fallback  scala-java-time only, with -time's Scala.js SystemClock.scala compiled from the module's sources as is
// bare and tzdb print the default zone, today by the system clock, and what fails; fallback what -time's default clock
// gives. Run with TZ=Europe/Berlin and TZ=UTC.
ThisBuild / scalaVersion := "3.9.0"

def module(dir: String, deps: ModuleID*) = Project(dir, file(dir))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    Compile / unmanagedSourceDirectories += (ThisBuild / baseDirectory).value / "src" / "main" / "scala",
    scalaJSUseMainModuleInitializer := true,
    libraryDependencies ++= deps
  )

lazy val bare = module("bare", "io.github.cquiroz" %% "scala-java-time" % "2.6.0")
lazy val tzdb = module("tzdb", "io.github.cquiroz" %% "scala-java-time" % "2.6.0", "io.github.cquiroz" %% "scala-java-time-tzdb" % "2.6.0")

lazy val fallback = Project("fallback", file("fallback"))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    Compile / unmanagedSourceDirectories := Seq(
      (ThisBuild / baseDirectory).value / "fallback-src",
      (ThisBuild / baseDirectory).value / ".." / ".." / "scala-ee-validation-time" / "src" / "main" / "scalajs"
    ),
    scalaJSUseMainModuleInitializer := true,
    Compile / mainClass := Some("com.anjunar.scalaee.validation.time.FallbackMain"),
    libraryDependencies += "io.github.cquiroz" %% "scala-java-time" % "2.6.0"
  )
