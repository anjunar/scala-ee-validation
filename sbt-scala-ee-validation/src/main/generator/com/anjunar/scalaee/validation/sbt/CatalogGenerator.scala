package com.anjunar.scalaee.validation.sbt

import java.io.{File, FileInputStream, InputStreamReader, Reader}
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.Properties
import scala.jdk.CollectionConverters.*

/** The catalog generator of ARCHITECTURE.md 8.3: a `MessageCatalog` object from a module's
  * `ValidationMessages*.properties`. Shared by the sbt plugin and by the build of this repository, whose metabuild
  * compiles this directory (project/build.sbt) for the core's and the conformance suite's catalogs. Plain Java I/O, so
  * that it depends on nothing but the Scala library.
  */
object CatalogGenerator:

  /** The bundle the plugin reads (8.3). */
  final val Bundle = "ValidationMessages"

  /** The class-path resource that names a module's generated catalog object, one full name per line, for the build check
    * (V207, 13.6): it finds the catalogs of a module and of its dependencies without being told their names.
    */
  final val CatalogResource = "META-INF/com/anjunar/scalaee/validation/catalog"

  /** A Scala string literal for `s`: printable ASCII as it is, everything else escaped. */
  def literal(s: String): String =
    val b = new StringBuilder("\"")
    s.foreach {
      case '"'                     => b ++= "\\\""
      case '\\'                    => b ++= "\\\\"
      case '\n'                    => b ++= "\\n"
      case '\r'                    => b ++= "\\r"
      case '\t'                    => b ++= "\\t"
      case c if c < ' ' || c > '~' => b ++= f"\\u${c.toInt}%04x"
      case c                       => b += c
    }
    (b += '"').result()

  /** The files of the bundle in `dirs`, `ValidationMessages.properties` and `ValidationMessages_<locale>.properties`,
    * sorted by name. A name found in several directories is taken from the first.
    */
  def messageFiles(dirs: Seq[File]): Seq[File] =
    val found = dirs.flatMap { d =>
      Option(d.listFiles()).toSeq.flatten.filter { f =>
        val n = f.getName
        f.isFile && n.endsWith(".properties") && (n == Bundle + ".properties" || n.startsWith(Bundle + "_"))
      }
    }
    found.groupBy(_.getName).values.map(_.head).toSeq.sortBy(_.getName)

  /** The locale of a file of the bundle, as a BCP 47 tag: `ValidationMessages_de_CH.properties` is `de-CH`, the file
    * without suffix the root, `""`.
    */
  def localeOf(file: File): String =
    file.getName.stripPrefix(Bundle).stripSuffix(".properties").stripPrefix("_").replace('_', '-')

  /** The entries of a file, read as UTF-8, sorted by key. */
  def entries(file: File): Seq[(String, String)] =
    val props          = new Properties()
    val reader: Reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)
    try props.load(reader)
    finally reader.close()
    props.asScala.toSeq.sortBy(_._1)

  /** The source of `pkg.name`, a `MessageCatalog` with sorted arrays per locale (8.3). Deterministic: the same files
    * give the same source. `generatedBy` names the generator in the header.
    */
  def source(files: Seq[File], pkg: String, name: String, generatedBy: String): String =
    val locales = files.map(f => localeOf(f) -> entries(f))
    // Sorted arrays and a binary search, not a Map per locale: on Scala.js a catalog then links no hash map (10.3).
    val sorted = locales.sortBy(_._1)
    def strings(xs: Seq[String], tpe: String, indent: String): String =
      xs.grouped(4).map(g => indent + g.map(literal).mkString(", ")).mkString(s"Array[$tpe](\n", ",\n", "\n" + indent.drop(2) + ")")
    val keys   = sorted.map((_, entries) => strings(entries.map(_._1), "AnyRef", "      ")).mkString(",\n    ")
    val values = sorted.map((_, entries) => strings(entries.map(_._2), "String", "      ")).mkString(",\n    ")
    val pkgLine = if pkg.isEmpty then "" else s"package $pkg\n"
    s"""// Generated from ${files.map(_.getName).mkString(", ")} by $generatedBy. Do not edit.
       |$pkgLine
       |import com.anjunar.scalaee.reflection.annotation.unreflected
       |import com.anjunar.scalaee.validation.LocaleTag
       |import com.anjunar.scalaee.validation.spi.MessageCatalog
       |
       |/** A message catalog (ARCHITECTURE.md 8.3). Data, not a domain class: never described. */
       |@unreflected object $name extends MessageCatalog:
       |  /** The locales with a file, sorted; the root is "". */
       |  private val tags: Array[AnyRef] = Array[AnyRef](${sorted.map(l => literal(l._1)).mkString(", ")})
       |  /** Per locale, its keys sorted, and their messages. */
       |  private val keys: Array[Array[AnyRef]] = Array(
       |    $keys
       |  )
       |  private val values: Array[Array[String]] = Array(
       |    $values
       |  )
       |
       |  private def lookup(tag: String, key: String): String =
       |    val file = java.util.Arrays.binarySearch(tags, tag)
       |    if file < 0 then null
       |    else
       |      val i = java.util.Arrays.binarySearch(keys(file), key)
       |      if i < 0 then null else values(file)(i)
       |
       |  /** As a `ResourceBundle` family: for a locale this catalog has a file for, a key the file lacks comes from the
       |    * file's parents and the root (`de-CH`, `de`, root); for any other locale it answers nothing, and the
       |    * interpolator goes on along the chain, the factory's default locale before the root (8.4).
       |    */
       |  def message(key: String, locale: LocaleTag): Option[String] =
       |    if java.util.Arrays.binarySearch(tags, locale.value) < 0 then None
       |    else
       |      var tag   = locale.value
       |      var found = lookup(tag, key)
       |      while found == null && tag.nonEmpty do
       |        val dash = tag.lastIndexOf('-')
       |        tag = if dash < 0 then "" else tag.substring(0, dash)
       |        found = lookup(tag, key)
       |      Option(found)
       |
       |  /** The locales this catalog has messages for; the root is "". */
       |  def locales: Seq[LocaleTag] = tags.toSeq.map(t => LocaleTag(t.asInstanceOf[String]))
       |""".stripMargin

  /** Writes `pkg.name` under `outDir` (as `pkg/as/dirs/name.scala`) unless the file holds that source already, so that
    * an unchanged catalog does not make Zinc recompile. Returns the file.
    */
  def generate(files: Seq[File], outDir: File, pkg: String, name: String, generatedBy: String): File =
    val dir = if pkg.isEmpty then outDir else new File(outDir, pkg.replace('.', File.separatorChar))
    val out = new File(dir, name + ".scala")
    write(out, source(files, pkg, name, generatedBy))
    out

  /** Writes `text` to `file` as UTF-8 unless it holds that text already. */
  def write(file: File, text: String): Unit =
    val bytes = text.getBytes(StandardCharsets.UTF_8)
    if !(file.isFile && java.util.Arrays.equals(Files.readAllBytes(file.toPath), bytes)) then
      Files.createDirectories(file.toPath.getParent)
      Files.write(file.toPath, bytes)
