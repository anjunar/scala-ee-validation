// Scala EE Validation: root build (phases V1 to V5, docs/ARCHITECTURE.md 17.1).
//
// Layout (11.1)
//   scala-ee-validation        the core: constraint model, engine, metadata, results, messages, the built-in catalog
//                              and the SPIs. JVM and Scala.js rows of one projectMatrix; native images use the JVM row.
//   scala-ee-validation-time   the temporal constraints (phase V3): java.time, on Scala.js through scala-java-time.
//   scala-ee-validation-extras the check-digit constraints (phase V3); @Normalized on the JVM only.
//   scala-ee-validation-property  the Property Framework's logical values and live validation (phase V4, 9.3): JVM and
//                              Scala.js, on Scala EE Property. Its suite, scala-ee-validation-property-tests, is not published.
//   scala-ee-validation-cdi    Bean Validation's CDI integration (phase V5, 9.4): JVM and Scala.js, on Scala EE CDI. Its suite,
//                              scala-ee-validation-cdi-tests, runs in CDI's test kit and is not published.
//   scala-ee-validation-tests  the conformance suite (17.2): one main program, run on the JVM, on Node.js and as a
//                              native image. Not published.
//   bench                      JVM only, not published: the measurements of A-V8 against Hibernate Validator. The
//                              exception of 16.2 extended to V1 (16.5): no published module depends on Hibernate.
//   size                       the size programs of A-V6 and Q-V15 (base and core, JVM and Scala.js). Not published.
//   scala-ee-validation-check  the build check's program (13.1, phase V2): JVM, run by the plugin in a forked JVM.
//   sbt-scala-ee-validation    the sbt plugin (13.2, phase V2): catalogs, validationCheck. Not aggregated; its scripted
//                              tests consume it and the artifacts above published locally.
//
// ap0/ is the prototype's own build, kept as it ran; spikes/ holds experiments. Neither is part of this build.
//
// Consumes the published Scala EE Reflection plugin and artifacts from the local Ivy repository (project/plugins.sbt).

import com.jsuereth.sbtpgp.PgpKeys.gpgCommand

lazy val scalaV = "3.9.0"

ThisBuild / organization         := "com.anjunar"
ThisBuild / organizationName     := "Anjunar"
ThisBuild / organizationHomepage := Some(uri("https://github.com/anjunar"))
// The metadata of the published POMs (docs/release.md), as in Scala EE Reflection: the repository's address on GitHub,
// its author, and the licences. The project is MIT, the owner's choice for every member of the family (2026-12-05);
// what is ported from Hibernate Validator stays under the Apache License 2.0 (NOTICE.md, LICENSE-APACHE-2.0), so the
// POMs name both. No e-mail address is published.
ThisBuild / description   := "Scala EE Validation: constraint validation for Scala 3 with cross-property constraints, on the JVM, in native images and on Scala.js."
ThisBuild / homepage      := Some(uri("https://github.com/anjunar/scala-ee-validation"))
ThisBuild / scmInfo       := Some(ScmInfo(uri("https://github.com/anjunar/scala-ee-validation"), "scm:git:https://github.com/anjunar/scala-ee-validation.git"))
ThisBuild / developers    := List(Developer("anjunar", "Patrick Bittner", "", uri("https://github.com/anjunar")))
ThisBuild / licenses      := List(License.MIT, License.Apache2)
ThisBuild / versionScheme := Some("early-semver")
// Maven Central as in Scala EE Reflection: a release's `publishSigned` (`publishAllSigned` below) stages into
// target/sona-staging, and scripts/publish-central.ps1 zips that bundle and uploads it through the Central Portal API with
// the owner's credentials. Nothing here runs without the owner (docs/release.md).
ThisBuild / pomIncludeRepository := { _ => false }
ThisBuild / publishMavenStyle    := true
ThisBuild / publishTo := {
  if (isSnapshot.value) Some("central-snapshots" at "https://central.sonatype.com/repository/maven-snapshots/")
  else localStaging.value
}
// Signing with the owner's GnuPG: GPG_COMMAND, else the Windows default installation, else gpg on the PATH.
Global / gpgCommand := {
  val windowsDefault = file("C:/Program Files/GnuPG/bin/gpg.exe")
  sys.env.get("GPG_COMMAND")
    .orElse(if (windowsDefault.exists()) Some(windowsDefault.getAbsolutePath) else None)
    .getOrElse("gpg")
}
ThisBuild / scalaVersion := scalaV
ThisBuild / scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked")

def root(path: String*): File = path.foldLeft(file("."))(_ / _)

/** The catalog object `pkg.name` from `dir/src/main/messages/ValidationMessages*.properties` (8.3). */
def catalog(dir: String, pkg: String, name: String) = Seq(
  Compile / sourceGenerators += Def.task {
    Generators.catalog(
      (ThisBuild / baseDirectory).value / dir / "src" / "main" / "messages",
      (Compile / sourceManaged).value,
      pkg,
      name
    )
  }.taskValue
)

/** The resource that names a module's catalog object, which the build check reads for V207 (8.3, 13.2), as the plugin
  * writes it for an application's catalog.
  */
def catalogResource(objectName: String) = Seq(
  Compile / resourceGenerators += Def.task {
    val file = (Compile / resourceManaged).value / "META-INF" / "com" / "anjunar" / "scalaee" / "validation" / "catalog"
    IO.write(file, objectName + "\n")
    Seq(file)
  }.taskValue
)

/** Not an artifact of the product. */
lazy val notPublished = Seq(publish / skip := true)

// ---------------------------------------------------------------------------------------------------------------------
// Compatibility (docs/compatibility.md)
//
// From 1.0.0 on, every release stays binary (MiMa) and TASTy (TASTy-MiMa) compatible with each published version of
// project/compatibility-baselines.txt until a major release, as in Scala EE Reflection and Scala EE CDI. Until 1.0.0 is
// published, scripts/verify-compatibility.sh publishes the baseline from a commit into a scratch Ivy home. Checked are the
// libraries an application compiles against, the core, -time, -extras, -property and -cdi (the JVM rows with both tools,
// the Scala.js rows with TASTy-MiMa), and the plugin. The check is not API: the plugin runs the check of its own release.

def compatibilityBaselines(root: File): Seq[String] =
  IO.readLines(root / "project" / "compatibility-baselines.txt").map(_.trim).filter(l => l.nonEmpty && !l.startsWith("#"))

// Not API, so the checks leave it out:
// * the code Reflection generates into a described module, its metadata classes (`C$$Reflection`) and its module class
//   (`com.anjunar.scalaee.reflection.generated.<module>.Module`): Reflection's ABI, not this build's API (its 5.4, ABI 4);
// * the internal packages of the core, -time and -extras (11.1). Their classes are public in the class files and the
//   TASTy; `private[validation]` members (the engine, `ValidatorImpl`) are private to the artifacts for TASTy-MiMa, and
//   MiMa reads their Scala visibility. -property and the check call the core's engine, which neither tool can hold to a
//   promise across artifacts: the artifacts of one release go together (docs/compatibility.md).
val notApi = Seq(
  "*$$Reflection*",
  "com.anjunar.scalaee.reflection.generated.*",
  "com.anjunar.scalaee.validation.internal.*",
  "com.anjunar.scalaee.validation.time.internal.*",
  "com.anjunar.scalaee.validation.extras.internal.*"
)

/** MiMa and TASTy-MiMa of a JVM row or the plugin against every baseline; `artifact` names the published module. */
def compatibilitySettings(artifact: (String, String) => String): Seq[Setting[?]] = TastyMima.settings ++ Seq(
  mimaPreviousArtifacts := compatibilityBaselines((ThisBuild / baseDirectory).value)
    .map(v => organization.value % artifact(moduleName.value, scalaBinaryVersion.value) % v).toSet,
  // MiMa compares the JAR, what is published, as TASTy-MiMa does: Reflection's pass writes its generated classes into a
  // class directory of its own, which MiMa's default, `Compile / classDirectory`, does not hold (Scala EE CDI's E-C52).
  mimaCurrentClassfiles := Def.uncached(fileConverter.value.toPath((Compile / packageBin).value).toFile),
  mimaBinaryIssueFilters ++= notApi.map(com.typesafe.tools.mima.core.ProblemFilters.exclude[com.typesafe.tools.mima.core.Problem](_)),
  TastyMima.tastyMiMaPreviousArtifacts := compatibilityBaselines((ThisBuild / baseDirectory).value)
    .map(v => organization.value % artifact(moduleName.value, scalaBinaryVersion.value) % v).toSet,
  TastyMima.tastyMiMaProblemFilters          := notApi,
  TastyMima.tastyMiMaArtifactPrivatePackages := Seq("com.anjunar.scalaee.validation")
)

/** TASTy-MiMa of a Scala.js row: the TASTy of the published `<name>_sjs1_3`. MiMa runs on the JVM rows, whose class files
  * come from the same shared sources.
  */
lazy val jsCompatibility: Seq[Setting[?]] = TastyMima.settings ++ Seq(
  TastyMima.tastyMiMaPreviousArtifacts := compatibilityBaselines((ThisBuild / baseDirectory).value)
    .map(v => organization.value % (moduleName.value + "_sjs1_" + scalaBinaryVersion.value) % v).toSet,
  TastyMima.tastyMiMaProblemFilters          := notApi,
  TastyMima.tastyMiMaArtifactPrivatePackages := Seq("com.anjunar.scalaee.validation")
)

lazy val jvmCompatibility = compatibilitySettings((name, binary) => name + "_" + binary)

/** The TASTy files of Reflection's generated metadata classes kept in the JAR of a described library, as Scala EE CDI
  * keeps them (its RR-35). Reflection's plugin leaves them out (its Q-18), but the generated class files keep their TASTy
  * attribute, and MiMa, which reads the TASTy a class file names, fails on a JAR without it. The libraries describe only
  * their constraint and meta-annotation classes (`reflectionScope := Annotated`), so the files are small, and nothing of
  * them reaches a native image or a Scala.js bundle.
  */
lazy val keepGeneratedTasty: Seq[Setting[?]] = Seq(
  Compile / packageBin / mappings := Def.uncached {
    val c     = fileConverter.value
    val kept  = (Compile / packageBin / mappings).value
    val paths = kept.map(_._2).toSet
    val tasty = kept.collect {
      case (file, path) if path.endsWith("$$Reflection.class") =>
        val cls = c.toPath(file)
        (cls.resolveSibling(cls.getFileName.toString.stripSuffix(".class") + ".tasty"), path.stripSuffix(".class") + ".tasty")
    }.collect { case (file, path) if java.nio.file.Files.exists(file) && !paths(path) => (c.toVirtualFile(file): HashedVirtualFileRef, path) }
    kept ++ tasty
  }
)

/** The licence files in the binary and the source JAR of a module that holds work derived from Hibernate Validator
  * (NOTICE.md: the core, -time and -extras). The Apache License 2.0 asks that a copy of it and the notice go with every
  * copy of such a work, in object and in source form (its section 4), so `META-INF` gets the project's MIT licence, the
  * Apache License and the notice (release audit, F-AS14).
  */
lazy val legalFiles: Seq[Setting[?]] = Seq(Compile / packageBin, Compile / packageSrc).map { pkg =>
  pkg / mappings ++= Def.uncached {
    val c    = fileConverter.value
    val base = (ThisBuild / baseDirectory).value
    Seq("LICENSE", "LICENSE-APACHE-2.0", "NOTICE.md")
      .map(n => (c.toVirtualFile((base / n).toPath): HashedVirtualFileRef, "META-INF/" + n))
  }
}

// ---------------------------------------------------------------------------------------------------------------------
// The core

lazy val core = projectMatrix
  .in(file("scala-ee-validation"))
  .withId("scalaEeValidation")
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name := "scala-ee-validation",
    // Only the classes that carry @reflect are described: the constraint and meta-annotation classes (4.1). The engine
    // itself needs no metadata, and a library must not describe what its users never validate.
    reflectionScope := ReflectionScope.Annotated,
    catalog("scala-ee-validation", "com.anjunar.scalaee.validation.internal", "BuiltInMessages"),
    // Scala EE Property's canonical paths (Q-V21, 1.1): `Violation.propertyPath` and rules' dependencies by path. The
    // artifact needs Reflection's api only; the rest of the Property Framework stays out of the core (ADR-V08, 17.2).
    libraryDependencies += "com.anjunar" %% "scala-ee-property-path" % propertyV
  )
  .settings(keepGeneratedTasty)
  .settings(legalFiles)
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmCompatibility)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsCompatibility)

// ---------------------------------------------------------------------------------------------------------------------
// Phase V3: -time and -extras (11.1)

/** java.time on Scala.js (10.3); without the time-zone database, which an application adds when it needs zones. */
lazy val scalaJavaTime = "io.github.cquiroz" %% "scala-java-time" % "2.6.0"

lazy val time = projectMatrix
  .in(file("scala-ee-validation-time"))
  .withId("scalaEeValidationTime")
  .dependsOn(core)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name            := "scala-ee-validation-time",
    reflectionScope := ReflectionScope.Annotated,
    catalog("scala-ee-validation-time", "com.anjunar.scalaee.validation.time", "TimeMessages"),
    catalogResource("com.anjunar.scalaee.validation.time.TimeMessages")
  )
  .settings(keepGeneratedTasty)
  .settings(legalFiles)
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmCompatibility)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsCompatibility :+ (libraryDependencies += scalaJavaTime))

lazy val extras = projectMatrix
  .in(file("scala-ee-validation-extras"))
  .withId("scalaEeValidationExtras")
  .dependsOn(core)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name            := "scala-ee-validation-extras",
    reflectionScope := ReflectionScope.Annotated,
    catalog("scala-ee-validation-extras", "com.anjunar.scalaee.validation.extras", "ExtrasMessages"),
    catalogResource("com.anjunar.scalaee.validation.extras.ExtrasMessages")
  )
  .settings(keepGeneratedTasty)
  .settings(legalFiles)
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmCompatibility)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsCompatibility)

// ---------------------------------------------------------------------------------------------------------------------
// Phase V4: -property, the Property Framework's logical values and live validation (9.3). Consumes Scala EE Property
// 1.0.0-SNAPSHOT from the local Ivy repository until the family is published together (docs/release.md).

lazy val propertyV = "1.0.0"

lazy val property = projectMatrix
  .in(file("scala-ee-validation-property"))
  .withId("scalaEeValidationProperty")
  .dependsOn(core)
  .settings(
    name := "scala-ee-validation-property",
    libraryDependencies ++= Seq(
      "com.anjunar" %% "scala-ee-property"            % propertyV,
      "com.anjunar" %% "scala-ee-property-resolution" % propertyV
    )
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmCompatibility)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsCompatibility)

/** V4's suite: one main program, run on the JVM and on Node.js (A-V7). Not published. */
lazy val propertyTests = projectMatrix
  .in(file("scala-ee-validation-property-tests"))
  .withId("scalaEeValidationPropertyTests")
  .dependsOn(property)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name := "scala-ee-validation-property-tests",
    notPublished,
    Compile / mainClass := Some("com.anjunar.scalaee.validation.property.tests.LiveSuite")
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = Seq(run / fork := true, run / javaOptions += "-Dstdout.encoding=UTF-8"))
  .jsPlatform(scalaVersions = Seq(scalaV), settings = Seq(scalaJSUseMainModuleInitializer := true))

// ---------------------------------------------------------------------------------------------------------------------
// Phase V5: -cdi, Bean Validation's CDI integration with Scala EE CDI (9.4). Consumes Scala EE CDI 1.0.0-SNAPSHOT from
// the local Ivy repository until the family is published together (docs/release.md).

lazy val cdiV = "1.0.0"

lazy val cdi = projectMatrix
  .in(file("scala-ee-validation-cdi"))
  .withId("scalaEeValidationCdi")
  .dependsOn(core)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name            := "scala-ee-validation-cdi",
    reflectionScope := ReflectionScope.Annotated,
    libraryDependencies += "com.anjunar" %% "scala-ee-cdi-api" % cdiV,
    // The client proxies of the two @ApplicationScoped synthetic beans: Reflection generates proxies at build time only,
    // and for a trait only for a registered shape (CDI 7.2).
    reflectionProxyShapes ++= Seq(
      Seq("com.anjunar.scalaee.validation.ValidatorFactory"),
      Seq("com.anjunar.scalaee.validation.Validator")
    )
  )
  .settings(keepGeneratedTasty)
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmCompatibility)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsCompatibility)

/** V5's suite: one main program in CDI's test kit, run on the JVM and on Node.js. Not published. */
lazy val cdiTests = projectMatrix
  .in(file("scala-ee-validation-cdi-tests"))
  .withId("scalaEeValidationCdiTests")
  .dependsOn(cdi, property) // -property: live validation with an injected validator (A-V3)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name := "scala-ee-validation-cdi-tests",
    notPublished,
    libraryDependencies ++= Seq(
      "com.anjunar" %% "scala-ee-cdi-runtime" % cdiV,
      "com.anjunar" %% "scala-ee-cdi-testkit" % cdiV
    ),
    Compile / mainClass := Some("com.anjunar.scalaee.validation.cdi.tests.CdiSuite")
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = Seq(run / fork := true, run / javaOptions += "-Dstdout.encoding=UTF-8"))
  .jsPlatform(scalaVersions = Seq(scalaV), settings = Seq(scalaJSUseMainModuleInitializer := true))

// ---------------------------------------------------------------------------------------------------------------------
// The conformance suite

lazy val tests = projectMatrix
  .in(file("scala-ee-validation-tests"))
  .withId("scalaEeValidationTests")
  .dependsOn(core, time, extras)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name := "scala-ee-validation-tests",
    notPublished,
    catalog("scala-ee-validation-tests", "com.anjunar.scalaee.validation.tests", "AppMessages"),
    // The golden files of 17.2, written by the benchmark module from Hibernate Validator: its 68 lines of exit
    // criterion X2 (E-V19, E-V28) and its verdicts over the built-ins' corpus.
    Compile / sourceGenerators += Def.task {
      val golden = (ThisBuild / baseDirectory).value / "scala-ee-validation-tests" / "src" / "main" / "golden"
      val out    = (Compile / sourceManaged).value
      val pkg    = "com.anjunar.scalaee.validation.tests"
      Generators.lines(golden / "x2-lines-hibernate.txt", out, pkg, "X2Golden") ++
        Generators.lines(golden / "builtins-hibernate.txt", out, pkg, "BuiltinsGolden") ++
        Generators.lines(golden / "shortest-jdk.txt", out, pkg, "ShortestGolden") ++
        Generators.lines(golden / "v3-hibernate.txt", out, pkg, "V3Golden") ++
        Generators.lines(golden / "idna-jdk.txt", out, pkg, "IdnaGolden")
    }.taskValue,
    Compile / mainClass := Some("com.anjunar.scalaee.validation.tests.Conformance")
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = Seq(run / fork := true, run / javaOptions += "-Dstdout.encoding=UTF-8")
  )
  .jsPlatform(
    scalaVersions = Seq(scalaV),
    settings = Seq(
      // java.time for the fixtures (ScheduleEvent), with the time-zone database for ZoneId.of: what an application
      // that validates dates brings on Scala.js anyway (10.3). The core does not depend on it.
      libraryDependencies ++= Seq(
        scalaJavaTime,
        "io.github.cquiroz" %% "scala-java-time-tzdb" % "2.6.0"
      ),
      scalaJSUseMainModuleInitializer := true
    )
  )

// ---------------------------------------------------------------------------------------------------------------------
// The benchmark: JVM only, not published. Hibernate Validator 9.1.4 is a dependency of this module alone, an exception
// to ADR-V01 that 16.5 extends to V1: the measurements of A-V8 against it, and the golden files of the conformance
// suite (17.2), which `Golden` writes.

lazy val hibernate = Seq(
  "org.hibernate.validator" % "hibernate-validator" % "9.1.4.Final",
  "org.glassfish.expressly" % "expressly"           % "6.0.0"
)

lazy val bench = project
  .in(file("scala-ee-validation-bench"))
  .dependsOn(tests.jvm(scalaV))
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name         := "scala-ee-validation-bench",
    scalaVersion := scalaV,
    notPublished,
    libraryDependencies ++= hibernate,
    Compile / mainClass := Some("com.anjunar.scalaee.validation.bench.Bench"),
    run / fork          := true,
    run / javaOptions ++= Seq("-Xms1g", "-Xmx1g", "-Dstdout.encoding=UTF-8")
  )

// size*: the growth of a fullLinkJS bundle and of a native image by the core with its built-in catalog (10.3, Q-V15),
// measured as AP0 measured it (16.2): the same small form, described by Reflection (base), and described and validated
// (core). Not published.

def sizeProgram(dir: String): Seq[Setting[?]] = notPublished ++ Seq(
  name                := s"scala-ee-validation-size-$dir",
  Compile / mainClass := Some("com.anjunar.scalaee.validation.size.Main")
)

lazy val sizeBase = projectMatrix
  .in(file("scala-ee-validation-bench/size/base"))
  .withId("sizeBase")
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(sizeProgram("base"))
  .jvmPlatform(scalaVersions = Seq(scalaV))
  .jsPlatform(scalaVersions = Seq(scalaV), settings = Seq(scalaJSUseMainModuleInitializer := true))

lazy val sizeCore = projectMatrix
  .in(file("scala-ee-validation-bench/size/core"))
  .withId("sizeCore")
  .dependsOn(core)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(sizeProgram("core"))
  .jvmPlatform(scalaVersions = Seq(scalaV))
  .jsPlatform(scalaVersions = Seq(scalaV), settings = Seq(scalaJSUseMainModuleInitializer := true))

// ---------------------------------------------------------------------------------------------------------------------
// Phase V2: the build check and the sbt plugin (13.1, 13.2)

/** The version of Scala EE Reflection this build consumes: its plugin (project/plugins.sbt) and its artifacts. Since
  * 2026-12-08 the family's 1.0.1 (the owner's decision: every member moves at once, docs/release.md section 3), its
  * snapshot until Reflection's release commit, which drops "-SNAPSHOT" here and in project/plugins.sbt.
  */
lazy val reflectionV = "1.0.1"

lazy val check = project
  .in(file("scala-ee-validation-check"))
  .dependsOn(core.jvm(scalaV))
  .settings(
    name         := "scala-ee-validation-check",
    scalaVersion := scalaV,
    libraryDependencies ++= Seq(
      // On the run-time class path of the core's users through Reflection's plugin; here explicitly.
      "com.anjunar"    %% "scala-ee-reflection-runtime" % reflectionV % Runtime,
      // The scan of the Annotated scope (13.3); the plugin supplies the inspector of the checked module's Scala version.
      "org.scala-lang" %% "scala3-tasty-inspector" % scalaV % Provided
    ),
    Compile / mainClass := Some("com.anjunar.scalaee.validation.check.Main")
  )

lazy val plugin = project
  .in(file("sbt-scala-ee-validation"))
  .enablePlugins(SbtPlugin)
  .settings(
    name := "sbt-scala-ee-validation",
    // The Scala version of sbt 2.1's metabuild.
    scalaVersion := scalaV,
    addSbtPlugin("com.anjunar" % "sbt-scala-ee-reflection" % reflectionV),
    // MiMa and TASTy-MiMa of the plugin (docs/compatibility.md), as Scala EE Reflection and Scala EE CDI check theirs: the
    // artifact is `<name>_sbt2_3`, and its POM leaves sbt out, so the previous plugin's class path gets the current one.
    compatibilitySettings((name, _) => name + "_sbt2_3"),
    TastyMima.tastyMiMaPreviousWithProvided := true,
    // The catalog generator, which the metabuild of this repository compiles as well (project/build.sbt).
    Compile / unmanagedSourceDirectories += baseDirectory.value / "src" / "main" / "generator",
    Compile / sourceGenerators += Def.task {
      val file = (Compile / sourceManaged).value / "PluginInfo.scala"
      // Typed as `String`, not as constants, and private to the plugin, so that a new version changes no type the
      // compatibility checks see (Scala EE CDI's E-C52).
      IO.write(
        file,
        s"""package com.anjunar.scalaee.validation.sbt
           |
           |/** Generated by the build: the organisation and version in which the plugin resolves the core and the check. */
           |private[sbt] object PluginInfo:
           |  val organization: String = "${organization.value}"
           |  val version: String = "${version.value}"
           |""".stripMargin
      )
      Seq(file)
    }.taskValue,
    // As Scala EE Reflection's scripted tests: each test is a fresh build in a temporary directory with a private, empty
    // action cache, so that no state an earlier run built is restored instead of being built.
    scriptedLaunchOpts ++= Seq(
      "-Xmx2g",
      "-Xss4M",
      "-Dplugin.version=" + version.value,
      "-Dscala.version=" + scalaV,
      "-Dsbt.global.localcache=" + (target.value / "scripted-action-cache" / System.currentTimeMillis.toString).getAbsolutePath
    ) ++ sys.props.get("sbt.ivy.home").map(home => "-Dsbt.ivy.home=" + home),
    scriptedBufferLog := false,
    // The plugin resolves the core for the platform of the project that enables it, and the check: both rows of the
    // core and the check are published locally first, with the plugin itself; and -property's JVM row, which the test
    // `holders` depends on (A-V2).
    scriptedDependencies := Def.uncached {
      val _ = (core.jvm(scalaV) / publishLocal).value
      val _ = (core.js(scalaV) / publishLocal).value
      val _ = (check / publishLocal).value
      val _ = (property.jvm(scalaV) / publishLocal).value
      scriptedDependencies.value
    }
  )

// The oracle of V111 (docs/v2): the patterns of `regex/shared` through the check's RegexGate on the JVM, and through
// Scala.js's java.util.regex on Node.js, linked for ES2015 and for ES2018. Not published, not aggregated.

lazy val regexShared = file("scala-ee-validation-bench/regex/shared")

lazy val regexGate = project
  .in(file("scala-ee-validation-bench/regex/jvm"))
  .dependsOn(check)
  .settings(
    scalaVersion := scalaV,
    notPublished,
    Compile / unmanagedSourceDirectories += regexShared,
    Compile / mainClass := Some("com.anjunar.scalaee.validation.regex.Gate")
  )

lazy val regexOracleJS = project
  .in(file("scala-ee-validation-bench/regex/js"))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    scalaVersion := scalaV,
    notPublished,
    Compile / unmanagedSourceDirectories += regexShared,
    scalaJSUseMainModuleInitializer := true
  )

// ---------------------------------------------------------------------------------------------------------------------
// The root

lazy val publishedProjects = Seq(
  "scalaEeValidation", "scalaEeValidationJS", "scalaEeValidationTime", "scalaEeValidationTimeJS",
  "scalaEeValidationExtras", "scalaEeValidationExtrasJS", "scalaEeValidationProperty", "scalaEeValidationPropertyJS",
  "scalaEeValidationCdi", "scalaEeValidationCdiJS",
  "check", "plugin"
)

lazy val rootProject = (project in file("."))
  .aggregate((core.projectRefs ++ time.projectRefs ++ extras.projectRefs ++ property.projectRefs ++ cdi.projectRefs ++ tests.projectRefs ++ propertyTests.projectRefs ++ cdiTests.projectRefs ++ sizeBase.projectRefs ++ sizeCore.projectRefs :+ (bench: ProjectReference) :+ (check: ProjectReference)) *)
  .settings(name := "scala-ee-validation-root", notPublished, scanSettings, classpathSettings)
  .settings(
    // The published artifacts (docs/release.md): the core, -time and -extras for the JVM and Scala.js, the check and the
    // plugin; the plugin is not aggregated, its publish is named here.
    addCommandAlias("publishAllLocal", publishedProjects.map(_ + "/publishLocal").mkString(";", ";", "")),
    addCommandAlias("publishAllSigned", publishedProjects.map(_ + "/publishSigned").mkString(";", ";", ""))
  )

// ---------------------------------------------------------------------------------------------------------------------
// Checks and helpers

/** The forbidden-API scan of 17.2 over the core: its sources, and the class files of its JVM row, including the metadata
  * Reflection generated for it (project/ForbiddenApis.scala). Fails on any hit.
  */
lazy val forbiddenApiScan = taskKey[Unit]("Scans the core for forbidden APIs (ARCHITECTURE.md 17.2, 9.1).")

lazy val scanSettings = Seq(
  forbiddenApiScan := Def.uncached {
    val log       = streams.value.log
    val _         = (core.jvm(scalaV) / Compile / compile).value
    val base      = (ThisBuild / baseDirectory).value
    val sources   = ((base / "scala-ee-validation" / "src") ** "*.scala").get()
    val out       = base / "target" / "out" / "jvm" / s"scala-$scalaV" / "scala-ee-validation"
    val classDirs = Seq(out / "classes", out / "reflect-classes")
    if !classDirs.forall(_.isDirectory) then sys.error(s"forbiddenApiScan: the class directories under $out are missing")
    val classFiles = classDirs.flatMap(d => (d ** "*.class").get())
    val hits       = ForbiddenApis.scan(base, sources, classFiles)
    log.info(s"forbiddenApiScan: ${sources.size} sources, ${classFiles.size} class files, ${hits.size} hits")
    hits.foreach(h => log.error(h))
    if hits.nonEmpty then sys.error("forbidden APIs in the core")
  }
)

/** The run-time class paths for native-image builds, to target/native-cp*.txt, and the benchmark's, to target/bench-cp.txt,
  * for profiling it in a fresh JVM without sbt.
  */
lazy val writeClasspath = taskKey[Unit]("Writes the run-time class paths for native-image builds and profiling to target/*-cp*.txt.")
lazy val classpathSettings = Seq(
  writeClasspath := Def.uncached {
    val conv = fileConverter.value
    def write(name: String, cp: Classpath): Unit =
      IO.write(
        (ThisBuild / baseDirectory).value / "target" / name,
        cp.map(a => conv.toPath(a.data).toAbsolutePath.toString).mkString(java.io.File.pathSeparator)
      )
    write("native-cp-tests.txt", (tests.jvm(scalaV) / Runtime / fullClasspath).value)
    write("native-cp-size-base.txt", (sizeBase.jvm(scalaV) / Runtime / fullClasspath).value)
    write("native-cp-size-core.txt", (sizeCore.jvm(scalaV) / Runtime / fullClasspath).value)
    write("bench-cp.txt", (bench / Runtime / fullClasspath).value)
  }
)
