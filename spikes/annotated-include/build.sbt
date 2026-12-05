// Phase V2 spike (docs/v2/report.md): does `reflectionInclude` make a class described in `reflectionScope := Annotated`
// when the class carries constraints only on its properties? ARCHITECTURE.md 13.3 planned an include list of such
// classes until RR-V1 lands (Q-V2). Three modules over the same sources:
//   annotated  reflectionScope := Annotated
//   included   the same, with reflectionInclude naming the class (and the annotation class, which a filter needs)
//   all        reflectionScope := All, Reflection's default
// Each prints which of the three classes the registry describes.
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / organization := "com.anjunar.validationspike"

def module(dir: String, extra: Setting[?]*) = Project(dir, file(dir))
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    Compile / unmanagedSourceDirectories += (ThisBuild / baseDirectory).value / "src" / "main" / "scala",
    Compile / mainClass := Some("app.Main"),
    run / fork := true
  )
  .settings(extra *)

lazy val annotated = module("annotated", reflectionScope := ReflectionScope.Annotated)
lazy val included = module(
  "included",
  reflectionScope   := ReflectionScope.Annotated,
  reflectionInclude := Seq("app.Plain", "app.Check", "app.Marked", "app.Main")
)
lazy val all = module("all")
