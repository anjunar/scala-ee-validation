// A cross-built module (13.2, V111): the JVM row's check reads the ECMAScript version of the module's Scala.js row. With
// ES2018 a look-behind passes, below it fails, and Node.js agrees: the pattern compiles at ES2018 and not at ES2015.
import org.scalajs.linker.interface.ESVersion

ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "3.9.0")
ThisBuild / organization := "com.example"

lazy val scalaV = sys.props.getOrElse("scala.version", "3.9.0")

lazy val shared = projectMatrix
  .in(file("shared"))
  .enablePlugins(ScalaEeValidationPlugin)
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = Seq(run / fork := true))
  .jsPlatform(
    scalaVersions = Seq(scalaV),
    settings = Seq(
      scalaJSUseMainModuleInitializer := true,
      scalaJSLinkerConfig ~= (_.withESFeatures(_.withESVersion(ESVersion.ES2018)))
    )
  )

lazy val root = (project in file(".")).settings(publish / skip := true)

InputKey[Unit]("expectEs") := {
  val Seq(expected) = Def.spaceDelimited("<year|none>").parsed
  val es            = (LocalProject("shared") / validationEsVersion).value
  if es.map(_.toString).getOrElse("none") != expected then sys.error(s"validationEsVersion is $es, expected $expected")
}

InputKey[Unit]("expectReport") := {
  val Seq(severity, code) = Def.spaceDelimited("<severity> <code>").parsed
  val lines = IO.readLines((LocalProject("shared") / validationCheckReport).value)
  if !lines.exists(_.startsWith(s"$severity $code ")) then sys.error(s"no '$severity $code' in\n" + lines.mkString("\n"))
}
