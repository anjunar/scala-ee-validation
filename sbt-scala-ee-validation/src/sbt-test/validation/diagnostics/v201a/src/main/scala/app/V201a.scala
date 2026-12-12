package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V201 in the Annotated scope (13.3): Plain carries constraints but is kept out; Constrained is described for its
// member's constraint (Reflection 1.1), Marked for its own annotation.
@unreflected final case class Plain(@NotBlank name: String)
final case class Constrained(@NotBlank name: String)
@reflect final case class Marked(@NotBlank name: String)
