import sbt.*
import com.anjunar.scalaee.validation.sbt.CatalogGenerator

import java.nio.charset.StandardCharsets

/** The source generators of this build: the catalogs of the core and of the conformance suite, through the plugin's
  * generator (phase V2, 13.2), and the golden files of the suite as code.
  */
object Generators:

  /** A Scala string literal for `s` (the plugin's generator's). */
  def literal(s: String): String = CatalogGenerator.literal(s)

  /** Generates `pkg.name`, a `MessageCatalog`, from `ValidationMessages*.properties` in `messages` (ARCHITECTURE.md 8.3),
    * with the plugin's generator, which the metabuild compiles from `sbt-scala-ee-validation/src/main/generator`.
    */
  def catalog(messages: File, outDir: File, pkg: String, name: String): Seq[File] =
    Seq(CatalogGenerator.generate(CatalogGenerator.messageFiles(Seq(messages)), outDir, pkg, name, "the build (sbt-scala-ee-validation's CatalogGenerator)"))

  /** Generates `pkg.name` with `val lines: Vector[String]`, the lines of `file` (UTF-8) but for empty ones and comments
    * (`#` first), so that a golden file reaches every platform as code: Node.js and a native image then read no file. A
    * missing file gives no lines, so that the suite builds before the benchmark module first writes it.
    */
  def lines(file: File, outDir: File, pkg: String, name: String): Seq[File] =
    val lines =
      if file.exists then IO.readLines(file, StandardCharsets.UTF_8).filter(l => l.nonEmpty && !l.startsWith("#")) else Nil
    val source =
      s"""// Generated from ${file.getName} by the build (project/Generators.scala). Do not edit.
         |package $pkg
         |
         |import com.anjunar.scalaee.reflection.annotation.unreflected
         |
         |@unreflected object $name:
         |  val lines: Vector[String] = Vector(
         |${lines.map(l => "    " + literal(l)).mkString(",\n")}
         |  )
         |""".stripMargin
    val out = outDir / pkg.replace('.', '/') / s"$name.scala"
    IO.write(out, source)
    Seq(out)
