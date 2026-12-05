// Scala EE Reflection's plugin, its release 1.0.0 (the tag v1.0.0, docs/siblings/2026-12-05.md, section 1), from the
// local Ivy repository until the owner publishes the Scala EE family to Maven Central; build.sbt's reflectionV names the
// same version. Scala.js for the Node.js rows of the matrices (11.1).
addSbtPlugin("com.anjunar"  % "sbt-scala-ee-reflection" % "1.0.0")
addSbtPlugin("org.scala-js" % "sbt-scalajs"             % "1.23.0")
// Signing for Maven Central (docs/release.md), as in Scala EE Reflection. The keys stay with the owner; nothing in this
// build signs or publishes on its own.
addSbtPlugin("com.github.sbt" % "sbt-pgp" % "2.4.0")
