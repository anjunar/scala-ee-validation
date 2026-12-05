// One module per diagnostic of 13.6, each with the smallest declaration that raises it, and `good`, which raises none
// but the summary. `expect <module> <severity> <code>` reads the module's report and requires a line of that severity and
// code with a source position; `expectClean <module>` requires no error and no warning.
ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "3.9.0")
ThisBuild / organization := "com.example"

def module(id: String): Project = Project(id, file(id)).enablePlugins(ScalaEeValidationPlugin)

lazy val good = module("good")
lazy val v101 = module("v101")
lazy val v102 = module("v102")
lazy val v103 = module("v103")
lazy val v104 = module("v104")
lazy val v105 = module("v105")
lazy val v106 = module("v106")
lazy val v107 = module("v107")
lazy val v108 = module("v108")
lazy val v109 = module("v109")
lazy val v110 = module("v110")
lazy val v111 = module("v111").settings(validationEsVersion := Some(2015))
lazy val v112 = module("v112")
lazy val v113 = module("v113")
lazy val v114 = module("v114")
lazy val v201 = module("v201")
lazy val v201a = module("v201a").settings(reflectionScope := ReflectionScope.Annotated)
lazy val v202 = module("v202")
lazy val v203 = module("v203")
lazy val v204 = module("v204")
lazy val v205 = module("v205")
lazy val v206 = module("v206")
lazy val v207 = module("v207")

// The root aggregates nothing: each module is checked on its own.
lazy val root = (project in file(".")).settings(publish / skip := true)

def reportOf(state: State, id: String): Seq[String] =
  val report = Project.extract(state).get(LocalProject(id) / validationCheckReport)
  if !report.isFile then sys.error(s"no report $report")
  IO.readLines(report)

InputKey[Unit]("expect") := {
  val args = Def.spaceDelimited("<module> <severity> <code>").parsed
  val Seq(id, severity, code) = args
  val lines = reportOf(state.value, id)
  val hits  = lines.filter(_.startsWith(s"$severity $code "))
  if hits.isEmpty then sys.error(s"$id: no '$severity $code' in\n" + lines.mkString("\n"))
  // Every diagnostic but the summary names a source position (13.1).
  if code != "V301" && !hits.exists(_.split(' ')(2).matches(""".+\.scala:\d+:\d+""")) then
    sys.error(s"$id: '$severity $code' without a source position: " + hits.mkString("\n"))
  hits.foreach(h => println("expected: " + h))
}

InputKey[Unit]("expectClean") := {
  val Seq(id) = Def.spaceDelimited("<module>").parsed
  val lines   = reportOf(state.value, id)
  val bad     = lines.filter(l => l.startsWith("error ") || l.startsWith("warning "))
  if bad.nonEmpty then sys.error(s"$id: " + bad.mkString("\n"))
}
