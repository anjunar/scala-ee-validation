// A-V2 (F-AS7 of the stack audit): classes of Scala EE Property's holders, as ORM entities declare them, validated
// through PropertyValueAccess. `app`: the check reads each holder as PropertyValueAccess does, so it reports nothing,
// and the program validates an instance and compares the violations, a rule on a holder among them. `mismatch`: a rule
// whose value type is not what the holder holds is V106 at build time.
ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "3.9.0")
ThisBuild / organization := "com.example"

def module(id: String): Project = Project(id, file(id))
  .enablePlugins(ScalaEeValidationPlugin)
  .settings(libraryDependencies += "com.anjunar" %% "scala-ee-validation-property" % sys.props("plugin.version"))

lazy val app      = module("app").settings(run / fork := true)
lazy val mismatch = module("mismatch")

// The root aggregates nothing: each module is checked on its own.
lazy val root = (project in file(".")).settings(publish / skip := true)

def reportOf(state: State, id: String): Seq[String] =
  val report = Project.extract(state).get(LocalProject(id) / validationCheckReport)
  if !report.isFile then sys.error(s"no report $report")
  IO.readLines(report)

InputKey[Unit]("expectClean") := {
  val Seq(id) = Def.spaceDelimited("<module>").parsed
  val lines   = reportOf(state.value, id)
  val bad     = lines.filter(l => l.startsWith("error ") || l.startsWith("warning "))
  if bad.nonEmpty then sys.error(s"$id: expected no error and no warning, found\n" + bad.mkString("\n"))
  lines.foreach(l => println("report: " + l))
}

InputKey[Unit]("expect") := {
  val Seq(id, severity, code, text) = Def.spaceDelimited("<module> <severity> <code> <text>").parsed
  val lines = reportOf(state.value, id)
  val hits  = lines.filter(l => l.startsWith(s"$severity $code ") && l.contains(text))
  if hits.isEmpty then sys.error(s"$id: no '$severity $code' with '$text' in\n" + lines.mkString("\n"))
  hits.foreach(h => println("expected: " + h))
}
