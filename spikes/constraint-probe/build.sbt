// Constraint probe for the Scala EE Validation architecture document (evidence E-V1 to E-V4).
// It is an experiment that tests claims of docs/ARCHITECTURE.md, not an implementation.
//
// constraints*: stand-ins for constraint annotation classes, a meta-annotation, a cross-property rule type and a
//               property-selector macro, compiled WITH the Reflection plugin, as a constraint library would be
//               (known defaults are recorded only for annotation classes a module with the plugin compiles; Refl. 8.1).
// app*:         domain classes with property, composed, cross-property and container-element constraints, and the
//               probe mains. appJvm and appJs share the sources; appScoped uses reflectionScope := Annotated.
//
// Consumes the published plugin com.anjunar:sbt-scala-ee-reflection:0.1.0-SNAPSHOT from the local Ivy repository
// (read-only).
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / organization := "com.anjunar.validationprobe"

def shared(dir: String) = Seq(
  Compile / unmanagedSourceDirectories += (ThisBuild / baseDirectory).value / dir / "src" / "main" / "scala"
)

lazy val constraintsJvm = project.in(file("constraints/jvm"))
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(shared("constraints"))

lazy val constraintsJs = project.in(file("constraints/js"))
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(shared("constraints"))

lazy val appJvm = project.in(file("app/jvm"))
  .dependsOn(constraintsJvm)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(shared("app"), Compile / mainClass := Some("probe.app.Probe"), run / fork := true)

lazy val appJs = project.in(file("app/js"))
  .dependsOn(constraintsJs)
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(shared("app"), Compile / mainClass := Some("probe.app.Probe"), scalaJSUseMainModuleInitializer := true)

lazy val appScoped = project.in(file("app/scoped"))
  .dependsOn(constraintsJvm)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    shared("app"),
    reflectionScope := ReflectionScope.Annotated,
    Compile / mainClass := Some("probe.app.Scoped"),
    run / fork := true
  )

// Writes the run-time class path of appJvm to target/native-cp.txt, for a native-image build of the probe.
lazy val writeClasspath = taskKey[Unit]("Writes the run-time class path of appJvm to target/native-cp.txt.")
writeClasspath := Def.uncached {
  val conv = fileConverter.value
  val cp   = (appJvm / Runtime / fullClasspath).value.map(a => conv.toPath(a.data).toAbsolutePath.toString)
  IO.write((ThisBuild / baseDirectory).value / "target" / "native-cp.txt", cp.mkString(java.io.File.pathSeparator))
}
