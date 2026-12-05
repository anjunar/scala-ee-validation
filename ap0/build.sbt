// AP0, the proof of concept of docs/ARCHITECTURE.md section 16. A prototype, not the product: its code may be reused
// only after review (16.1).
//
// core*:    the engine, the built-in constraints and the built-in catalog, compiled WITH the Reflection plugin, as the
//           product's core would be (the constraint classes carry @reflect; Refl. 8.1).
// fixtures: the data of exit criterion X2, independent of any model; compiled into suite* and oracle.
// suite*:   the fixtures (the probe's Booking and Tagged, a cyclic graph, copies of three anjunar classes with their
//           class-level validators re-expressed as property constraints) and the conformance main. The same sources on
//           the JVM, on Node.js and in a native image.
// oracle:   JVM only. Hibernate Validator 9.1 over Java-annotated copies of the same three anjunar classes and their
//           original class-level validators, for exit criterion X2. Hibernate is a dependency of this module and of
//           bench only, an exception to ADR-V01 that ends with AP0 (16.2).
// bench:    JVM only. The measurements of X5: steady-state validate against Hibernate Validator, metadata per class.
//
// Consumes the published plugin com.anjunar:sbt-scala-ee-reflection:0.1.0-SNAPSHOT from the local Ivy repository
// (read-only).
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / organization := "com.anjunar.validation.ap0"
ThisBuild / scalacOptions ++= Seq("-deprecation", "-feature")

def shared(dir: String) = Seq(
  Compile / unmanagedSourceDirectories += (ThisBuild / baseDirectory).value / dir / "src" / "main" / "scala"
)

/** Generates the catalog object `pkg.name` from `dir/src/main/messages/ValidationMessages*.properties` (8.3). */
def catalog(dir: String, pkg: String, name: String) = Seq(
  Compile / sourceGenerators += Def.task {
    CatalogGen.generate(
      (ThisBuild / baseDirectory).value / dir / "src" / "main" / "messages",
      (Compile / sourceManaged).value,
      pkg,
      name
    )
  }.taskValue
)

// Only the classes that carry @reflect (the constraint and meta-annotation classes) are described in the core, as in a
// library: the engine itself needs no metadata.
lazy val coreSettings = shared("core") ++ catalog("core", "com.anjunar.scalaee.validation.internal", "BuiltInMessages") ++
  Seq(reflectionScope := ReflectionScope.Annotated)

lazy val coreJvm = project
  .in(file("core/jvm"))
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(coreSettings)

lazy val coreJs = project
  .in(file("core/js"))
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(coreSettings)

lazy val suiteJvm = project
  .in(file("suite/jvm"))
  .dependsOn(coreJvm)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    shared("suite"),
    shared("fixtures"),
    catalog("suite", "ap0.suite", "AppMessages"),
    Compile / mainClass := Some("ap0.suite.Suite"),
    run / fork          := true,
    run / javaOptions += "-Dstdout.encoding=UTF-8"
  )

lazy val suiteJs = project
  .in(file("suite/js"))
  .dependsOn(coreJs)
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(
    shared("suite"),
    shared("fixtures"),
    catalog("suite", "ap0.suite", "AppMessages"),
    // java.time for the fixtures (ScheduleEvent; sbt 2.x: %% resolves the platform suffix), with the time-zone database for ZoneId.of: what an application that
    // validates dates brings on Scala.js anyway (ARCHITECTURE.md 10.3). The core does not depend on it.
    libraryDependencies ++= Seq(
      "io.github.cquiroz" %% "scala-java-time"      % "2.6.0",
      "io.github.cquiroz" %% "scala-java-time-tzdb" % "2.6.0"
    ),
    Compile / mainClass             := Some("ap0.suite.Suite"),
    scalaJSUseMainModuleInitializer := true
  )

lazy val hibernate = Seq(
  "org.hibernate.validator" % "hibernate-validator" % "9.1.4.Final",
  "org.glassfish.expressly" % "expressly"           % "6.0.0"
)

lazy val oracle = project
  .in(file("oracle"))
  .settings(
    shared("fixtures"),
    libraryDependencies ++= hibernate,
    Compile / mainClass := Some("ap0.oracle.Oracle"),
    run / fork          := true,
    run / javaOptions += "-Dstdout.encoding=UTF-8"
  )

lazy val bench = project
  .in(file("bench"))
  .dependsOn(suiteJvm, oracle)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    Compile / mainClass := Some("ap0.bench.Bench"),
    run / fork          := true,
    run / javaOptions ++= Seq("-Xms1g", "-Xmx1g", "-Dstdout.encoding=UTF-8")
  )

// size*: the growth of a fullLinkJS bundle and of a native image by the core and its built-in catalog (16.2): the same
// small form, described by Reflection (base), and described and validated (core).
def sizeProject(dir: String) = Seq(
  Compile / unmanagedSourceDirectories += (ThisBuild / baseDirectory).value / "size" / dir / "src" / "main" / "scala",
  Compile / mainClass := Some("ap0.size.Main")
)
// The consumed plugin snapshot (2026-12-03 03:10) adds scala-ee-reflection-runtime `% Runtime` on every platform, but the
// Scala.js linker reads `Compile / fullClasspath`: a Scala.js program on Reflection alone then fails at start with "No
// ReflectionProvider found" (core and suite get the runtime transitively through `dependsOn(coreJs)`). Reflection fixed
// this in bf85d4b (2026-12-03 05:45, runtime on the compile classpath off the JVM); this setting does the same here.
// Against revision 13 (0edbb13, the re-run of docs/ap0/rerun.md) it changes nothing; it stays so that the build still
// runs against the older snapshot.
def jsRuntimeOnCompile = libraryDependencies ~= (_.map(m => if m.name == "scala-ee-reflection-runtime" then m.withConfigurations(None) else m))
lazy val sizeBaseJvm = project.in(file("size/base/jvm")).enablePlugins(ScalaEeReflectionPlugin).settings(sizeProject("base"))
lazy val sizeCoreJvm = project.in(file("size/core/jvm")).dependsOn(coreJvm).enablePlugins(ScalaEeReflectionPlugin).settings(sizeProject("core"))
lazy val sizeBaseJs = project
  .in(file("size/base/js"))
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(sizeProject("base"), scalaJSUseMainModuleInitializer := true, jsRuntimeOnCompile)
lazy val sizeCoreJs = project
  .in(file("size/core/js"))
  .dependsOn(coreJs)
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(sizeProject("core"), scalaJSUseMainModuleInitializer := true, jsRuntimeOnCompile)

// Writes the run-time class paths of suiteJvm, sizeBaseJvm and sizeCoreJvm to target/native-cp*.txt, for native-image.
lazy val writeClasspath = taskKey[Unit]("Writes the run-time class paths for native-image builds to target/native-cp*.txt.")
writeClasspath := Def.uncached {
  val conv = fileConverter.value
  def write(name: String, cp: Classpath): Unit =
    IO.write(
      (ThisBuild / baseDirectory).value / "target" / name,
      cp.map(a => conv.toPath(a.data).toAbsolutePath.toString).mkString(java.io.File.pathSeparator)
    )
  write("native-cp.txt", (suiteJvm / Runtime / fullClasspath).value)
  write("native-cp-size-base.txt", (sizeBaseJvm / Runtime / fullClasspath).value)
  write("native-cp-size-core.txt", (sizeCoreJvm / Runtime / fullClasspath).value)
}
