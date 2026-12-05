package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V114: a constraint on a property Reflection cannot read, a context function.
final class NotReadable:
  @NotBlank def scaled: String ?=> String = summon[String]
