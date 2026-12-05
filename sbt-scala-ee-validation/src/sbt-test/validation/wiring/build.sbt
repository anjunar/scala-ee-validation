// validationCheck runs before test and packageBin and fails them on errors (13.1); validationCheckAuto turns that off; an
// unchanged module is not checked again.
ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "3.9.0")
ThisBuild / organization := "com.example"

lazy val app = (project in file(".")).enablePlugins(ScalaEeValidationPlugin)

val reportTime = settingKey[File]("Where rememberReport keeps the report's time.")
reportTime := target.value / "report-time"

TaskKey[Unit]("rememberReport") := IO.write(reportTime.value, validationCheckReport.value.lastModified.toString)

TaskKey[Unit]("sameReport") := {
  val before = IO.read(reportTime.value).toLong
  val now    = validationCheckReport.value.lastModified
  if now != before then sys.error(s"the report was written again ($before, $now): the check ran again")
}
