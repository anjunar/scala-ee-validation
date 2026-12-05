package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V201: @Valid into a class that is not described.
@unreflected final case class Hidden(@NotBlank s: String)
final case class Holder(@Valid hidden: Hidden)
