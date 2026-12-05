package com.anjunar.scalaee.validation.sbt

import _root_.sbt.*
import _root_.sbt.Keys.*
import com.anjunar.scalaee.reflection.sbt.ScalaEeReflectionPlugin
import com.anjunar.scalaee.reflection.sbt.ScalaEeReflectionPlugin.autoImport.*

/** The sbt plugin of Scala EE Validation (ARCHITECTURE.md 13.2): `sbt-scala-ee-validation`.
  *
  * {{{
  *   // project/plugins.sbt
  *   addSbtPlugin("com.anjunar" % "sbt-scala-ee-validation" % "<version>")
  *   // build.sbt
  *   lazy val domain = project.enablePlugins(ScalaEeValidationPlugin)
  * }}}
  *
  * It requires `sbt-scala-ee-reflection`, which describes the module's classes, and:
  *
  *  - adds `scala-ee-validation` to `libraryDependencies`, for the project's platform;
  *  - generates the catalog object `validationMessagesPackage.ValidationMessages` from the module's
  *    `ValidationMessages*.properties` (8.3), and a resource naming it for the build check;
  *  - adds `validationCheck` (13.1), the build check, which runs before `test` and `packageBin` and fails them on errors;
  *  - passes the module's Scala.js ECMAScript version to V111: the build check runs on a module's JVM row, and reads the
  *    version of its Scala.js rows (`validationEsVersion`).
  *
  * The check runs `scala-ee-validation-check` in a forked JVM over the module's class path; it is resolved in the hidden
  * configuration `ValidationTool`, in the plugin's own version (`validationVersion`). In Reflection's `Annotated` scope
  * the check also reads the module's TASTy, with the TASTy Inspector that Reflection resolves (`reflectionToolClasspath`),
  * to find the classes with constraints that Reflection does not describe (V201, 13.3).
  */
object ScalaEeValidationPlugin extends AutoPlugin:
  override def requires = ScalaEeReflectionPlugin
  override def trigger  = noTrigger

  object autoImport:
    /** Hidden tool configuration: the build check's program and its dependencies. */
    val ValidationTool = config("validation-tool").hide

    val validationVersion = settingKey[String]("Version of scala-ee-validation and of the build check; the plugin's own by default.")
    val validationManagedDependencies =
      settingKey[Boolean]("Add scala-ee-validation to libraryDependencies and resolve the check (default true; false for a build that compiles them itself).")

    val validationMessagesDirectories =
      settingKey[Seq[File]]("Where ValidationMessages*.properties are read from (8.3); the resource directories of Compile by default.")
    val validationMessagesPackage = settingKey[String]("Package of the generated catalog object; derived from organization and name by default.")
    val validationMessagesObject  = settingKey[String]("Name of the generated catalog object; ValidationMessages by default.")
    val validationMessages        = taskKey[Seq[File]]("Generates the catalog object from ValidationMessages*.properties (8.3).")

    val validationDefaultLocale = settingKey[String]("The factory's default locale, for which V207 asks every message key to resolve; en by default.")
    val validationEsVersion =
      taskKey[Option[Int]]("The ECMAScript version (a year; 2011 is 5.1) the module's Scala.js rows link for, for V111; read from them by default.")
    val validationCheck       = taskKey[File]("The build check (13.1): diagnostics V101 to V301; fails on errors. Returns the report.")
    val validationCheckReport = settingKey[File]("The report of validationCheck.")
    val validationCheckAuto   = settingKey[Boolean]("Run validationCheck before test and packageBin (13.1); true by default.")
    val validationCheckJavaOptions = settingKey[Seq[String]]("JVM options of the build check's forked JVM.")
    val validationToolClasspath    = taskKey[Seq[File]]("ValidationTool: the build check's program and its dependencies.")
  end autoImport

  import autoImport.*

  /** A package name from `organization` and `name`: lower case, every character outside `[a-z0-9_.]` replaced by `_`, a
    * segment that would start with a digit prefixed with `_`.
    */
  def packageOf(organization: String, name: String): String =
    (organization + "." + name).toLowerCase(java.util.Locale.ROOT)
      .map(c => if (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '.' then c else '_')
      .split('.').filter(_.nonEmpty).map(s => if s.head.isDigit then "_" + s else s).mkString(".")

  override def projectSettings: Seq[Setting[?]] = dependencySettings ++ messageSettings ++ checkSettings

  private def dependencySettings: Seq[Setting[?]] = Seq(
    validationVersion             := PluginInfo.version,
    validationManagedDependencies := true,
    ivyConfigurations += ValidationTool,
    libraryDependencies ++= {
      if !validationManagedDependencies.value then Nil
      else
        val v = validationVersion.value
        Seq(
          // sbt's `platform` gives `%%` its suffix: `_3`, `_sjs1_3`.
          PluginInfo.organization %% "scala-ee-validation" % v,
          // The check runs on the JVM whatever the project's platform: `_3`, not `%%`.
          PluginInfo.organization % "scala-ee-validation-check_3" % v % ValidationTool
        )
    },
    validationToolClasspath := Def.uncached {
      Classpaths
        .managedJars(ValidationTool, classpathTypes.value, update.value, fileConverter.value)
        .map(a => fileConverter.value.toPath(a.data).toFile)
        .toVector
    }
  )

  private def messageSettings: Seq[Setting[?]] = Seq(
    validationMessagesDirectories := (Compile / unmanagedResourceDirectories).value,
    validationMessagesPackage     := packageOf(organization.value, name.value),
    validationMessagesObject      := "ValidationMessages",
    validationMessages := Def.uncached {
      val files = CatalogGenerator.messageFiles(validationMessagesDirectories.value)
      val out   = (Compile / sourceManaged).value / "validation-messages"
      if files.isEmpty then
        IO.delete(out)
        Seq.empty[File]
      else Seq(CatalogGenerator.generate(files, out, validationMessagesPackage.value, validationMessagesObject.value, "sbt-scala-ee-validation"))
    },
    Compile / sourceGenerators += validationMessages.taskValue,
    // The resource that names the catalog object, so that the build check finds the catalogs of a module and of its
    // dependencies (V207). Packaged with the classes; nothing reads it at run time.
    Compile / resourceGenerators += Def.task {
      val generated = validationMessages.value
      val file      = (Compile / resourceManaged).value / CatalogGenerator.CatalogResource
      if generated.isEmpty then
        IO.delete(file)
        Seq.empty[File]
      else
        val name = (if validationMessagesPackage.value.isEmpty then "" else validationMessagesPackage.value + ".") + validationMessagesObject.value
        CatalogGenerator.write(file, name + "\n")
        Seq(file)
    }.taskValue
  )

  private def checkSettings: Seq[Setting[?]] = Seq(
    validationDefaultLocale    := "en",
    validationCheckAuto        := true,
    validationCheckJavaOptions := Seq("-Xss4m"),
    validationCheckReport      := target.value / "validation-check" / ((Reflect / reflectionModuleId).value + ".txt"),
    validationEsVersion        := Def.uncached(EsVersions.ofSiblings(state.value, thisProjectRef.value)),
    validationCheck := Def.uncached(checkTask.value),
    // 13.1: the check runs before `test` and `package`, and fails them on errors.
    validationCheckIfAuto := Def.uncached(checkIfAuto.value),
    Test / test          := (Test / test).dependsOn(validationCheckIfAuto).evaluated,
    Compile / packageBin := Def.uncached((Compile / packageBin).dependsOn(validationCheckIfAuto).value)
  )

  /** The build check on the JVM; on a Scala.js row nothing: its classes run on Node.js, not on the JVM the check runs
    * on, and the check of the module's JVM row reads this row's ECMAScript version (`validationEsVersion`).
    */
  private def checkTask: Def.Initialize[Task[File]] = Def.taskDyn {
    if platform.value == Platform.jvm then runCheck
    else
      Def.task {
        streams.value.log.info(s"validationCheck[${thisProject.value.id}]: skipped on platform ${platform.value}; the module's JVM row checks it")
        validationCheckReport.value
      }
  }

  private def runCheck: Def.Initialize[Task[File]] = Def.task {
    val log       = streams.value.log
    val conv      = fileConverter.value
    val report    = validationCheckReport.value
    val _         = (Compile / compile).value
    val classes   = (Compile / products).value
    // Not `Runtime / dependencyClasspath`: Runtime extends Compile, so with sbt 2's default `exportJars := true` it
    // holds this project's own `Compile / packageBin`, which runs this check first: a cycle that sbt does not report
    // for a dynamic task, but waits on for ever.
    val deps =
      ((Compile / internalDependencyClasspath).value ++ (Runtime / externalDependencyClasspath).value).map(a => conv.toPath(a.data).toFile)
    val tool      = validationToolClasspath.value
    val annotated = reflectionScope.value == ReflectionScope.Annotated
    val reflectTool = reflectionToolClasspath.value.map(r => conv.toPath(r).toFile)
    // The TASTy Inspector for the scan of 13.3, without Reflection's generator.
    val inspector = if annotated then reflectTool.filterNot(_.getName.startsWith("scala-ee-reflection-compiler")) else Nil
    val moduleCp  = (classes ++ deps).distinct
    val args =
      Vector("--module", (Reflect / reflectionModuleId).value, "--report", report.getAbsolutePath, "--locale", validationDefaultLocale.value) ++
        validationEsVersion.value.toVector.flatMap(es => Vector("--es", es.toString)) ++
        (if annotated then
           Vector("--annotated", (Compile / classDirectory).value.getAbsolutePath, "--classpath", moduleCp.map(_.getAbsolutePath).mkString(java.io.File.pathSeparator))
         else Vector.empty)
    CheckRunner.run(
      thisProject.value.id,
      javaHome.value,
      validationCheckJavaOptions.value,
      (moduleCp ++ tool ++ inspector).distinct,
      args,
      report,
      target.value / "validation-check",
      log
    )
  }

  /** `validationCheck` where `validationCheckAuto` is set; nothing elsewhere. */
  private val validationCheckIfAuto = taskKey[Unit]("validationCheck if validationCheckAuto is set.")

  private def checkIfAuto: Def.Initialize[Task[Unit]] = Def.taskDyn {
    if validationCheckAuto.value then Def.task { val _ = validationCheck.value; () } else Def.task(())
  }
