// The metabuild compiles the catalog generator of sbt-scala-ee-validation (ARCHITECTURE.md 8.3, 13.2) from the plugin's
// own source directory, so that the core and the conformance suite, which cannot use the plugin this build makes, get
// their catalogs from the same code as every module that uses the plugin (project/Generators.scala).
Compile / unmanagedSourceDirectories += baseDirectory.value.getParentFile / "sbt-scala-ee-validation" / "src" / "main" / "generator"
