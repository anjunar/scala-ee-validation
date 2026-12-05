package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V201 in the Annotated scope (13.3): Plain carries constraints but is not described; Marked is.
final case class Plain(@NotBlank name: String)
@reflect final case class Marked(@NotBlank name: String)
