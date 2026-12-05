package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V207: a message key without a message for the default locale: the module has no catalog.
@reflect @Constraint(validatedBy = Array(ZipValidator))
final class Zip(val message: String = "{app.Zip.message}", val groups: Array[Class[?]] = Array()) extends StaticAnnotation
object ZipValidator extends ConstraintValidator[Zip, CharSequence]:
  def isValid(value: CharSequence, constraint: Zip, context: ConstraintContext): Boolean = value.length == 5
final case class Address(@Zip zip: String)
