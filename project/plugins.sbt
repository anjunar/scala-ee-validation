// Scala EE Reflection's plugin, the family's 1.0.1 since 2026-12-08 (docs/release.md, section 3; its snapshot until
// Reflection's release commit), from the local Ivy repository until the owner publishes the Scala EE family to Maven
// Central; build.sbt's reflectionV names the same version. Scala.js for the Node.js rows of the matrices (11.1).
addSbtPlugin("com.anjunar"  % "sbt-scala-ee-reflection" % "1.0.1-SNAPSHOT")
addSbtPlugin("org.scala-js" % "sbt-scalajs"             % "1.23.0")
// Signing for Maven Central (docs/release.md), as in Scala EE Reflection. The keys stay with the owner; nothing in this
// build signs or publishes on its own.
addSbtPlugin("com.github.sbt" % "sbt-pgp" % "2.4.0")
// The compatibility checks from 1.0 on (docs/compatibility.md), as in Scala EE Reflection and Scala EE CDI: MiMa's plugin,
// and TASTy-MiMa through its interface (project/TastyMima.scala; sbt-tasty-mima exists for sbt 1 only).
addSbtPlugin("com.typesafe" % "sbt-mima-plugin" % "1.2.1")
libraryDependencies += "ch.epfl.scala" % "tasty-mima-interface" % "1.4.1"
