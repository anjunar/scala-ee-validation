// The generated catalog (8.3): from ValidationMessages*.properties in the resources, as app.ValidationMessages, with the
// resource that names it; the same messages through PropertiesCatalog at run time; regenerated when a file changes.
ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "3.9.0")
ThisBuild / organization := "com.example"

lazy val app = (project in file("."))
  .enablePlugins(ScalaEeValidationPlugin)
  .settings(
    validationMessagesPackage := "app",
    validationDefaultLocale   := "de",
    run / fork                := true
  )

TaskKey[Unit]("checkGenerated") := {
  val source = (Compile / sourceManaged).value / "validation-messages" / "app" / "ValidationMessages.scala"
  if !source.isFile then sys.error(s"missing $source")
  val marker = (Compile / resourceManaged).value / "META-INF" / "com" / "anjunar" / "scalaee" / "validation" / "catalog"
  if !marker.isFile || IO.read(marker).trim != "app.ValidationMessages" then sys.error(s"$marker does not name app.ValidationMessages")
  val report = IO.read(validationCheckReport.value)
  if report.contains(" V207 ") then sys.error("V207 although the catalog has every key:\n" + report)
}
