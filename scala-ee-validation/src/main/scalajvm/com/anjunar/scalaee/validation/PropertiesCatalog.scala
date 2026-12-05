package com.anjunar.scalaee.validation

import com.anjunar.scalaee.validation.spi.MessageCatalog

import java.io.{InputStreamReader, Reader}
import java.nio.charset.StandardCharsets
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap

/** A catalog read at run time from `<bundle>*.properties` on a class path (ARCHITECTURE.md 8.3): the JVM convenience for
  * projects that do not use the sbt plugin, which generates the same catalog as code. JVM only: it reads resources,
  * which Scala.js does not have and a native image must register.
  *
  * {{{
  *   ValidatorFactory.builder.messages(PropertiesCatalog.load(getClass.getClassLoader, "ValidationMessages"))
  * }}}
  *
  * It answers as a generated catalog does: the files are read as UTF-8, through `java.util.Properties` and without
  * `ResourceBundle`; for a locale with a file of its own (`ValidationMessages_de_CH.properties` for `de-CH`), a key the
  * file lacks comes from its parents and the root; for any other locale it answers nothing, and the interpolator goes
  * on along its chain (8.4). Each file is read once, when a locale first asks for it.
  */
final class PropertiesCatalog private (loader: ClassLoader, bundle: String) extends MessageCatalog:

  // Per tag: the file's entries, or None where there is no file. `Option` values, because ConcurrentHashMap holds no null.
  private val files = new ConcurrentHashMap[String, Option[Properties]]()

  private def file(tag: String): Option[Properties] =
    val hit = files.get(tag)
    if hit != null then hit
    else
      val name = bundle + (if tag.isEmpty then "" else "_" + tag.replace('-', '_')) + ".properties"
      val read = Option(loader.getResourceAsStream(name)).map { in =>
        val props          = new Properties()
        val reader: Reader = new InputStreamReader(in, StandardCharsets.UTF_8)
        try props.load(reader)
        finally reader.close()
        props
      }
      val prev = files.putIfAbsent(tag, read)
      if prev != null then prev else read

  def message(key: String, locale: LocaleTag): Option[String] =
    if file(locale.value).isEmpty then None
    else
      var tags  = locale.parents :+ LocaleTag.Root
      var found = Option.empty[String]
      while found.isEmpty && tags.nonEmpty do
        found = file(tags.head.value).flatMap(p => Option(p.getProperty(key)))
        tags = tags.tail
      found

  override def toString: String = s"PropertiesCatalog($bundle)"

object PropertiesCatalog:
  /** The catalog of `bundle` (usually `"ValidationMessages"`) on `loader`'s class path. */
  def load(loader: ClassLoader, bundle: String): MessageCatalog = new PropertiesCatalog(loader, bundle)
