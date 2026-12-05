package app

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

@reflect @Constraint(validatedBy = Array(ZipValidator))
final class Zip(val length: Int = 5, val message: String = "{app.Zip.message}", val groups: Array[Class[?]] = Array())
    extends StaticAnnotation
object ZipValidator extends ConstraintValidator[Zip, CharSequence]:
  def isValid(value: CharSequence, constraint: Zip, context: ConstraintContext): Boolean = value.length == constraint.length

final case class Address(@Zip zip: String, @NotBlank street: String)

/** `run <variant>`: the messages through the generated catalog and through PropertiesCatalog must be the same, and the
  * German one of @Zip that of the variant's file.
  */
object Main:
  def messages(catalog: MessageCatalog, locale: String): Vector[String] =
    val v = ValidatorFactory.builder.messages(catalog).build().validator.withLocale(LocaleTag(locale))
    v.validate(Address("123", " ")).all.map(x => x.path.render + ": " + x.message).sorted

  def main(args: Array[String]): Unit =
    val expected = args(0) match
      case "1" => "zip: muss eine Postleitzahl mit 5 Ziffern sein"
      case "2" => "zip: muss eine f\u00fcnfstellige Postleitzahl sein"
    val loaded = PropertiesCatalog.load(getClass.getClassLoader, "ValidationMessages")
    for locale <- Seq("de", "en", "fr") do
      val generated = messages(ValidationMessages, locale)
      val read      = messages(loaded, locale)
      println(s"$locale generated: ${generated.mkString(" | ")}")
      println(s"$locale properties: ${read.mkString(" | ")}")
      if generated != read then sys.error(s"$locale: the catalogs differ")
    val de = messages(ValidationMessages, "de")
    if !de.contains(expected) then sys.error(s"expected '$expected' in $de")
    if !de.contains("street: darf nicht leer sein (App)") then sys.error(s"the application's catalog does not override the built-in one: $de")
    val en = messages(ValidationMessages, "en")
    if !en.contains("zip: must be a postal code of 5 digits") || !en.contains("street: must not be blank") then sys.error(s"en: $en")
