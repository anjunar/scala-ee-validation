package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V110: a pattern that does not compile.
final case class BadPattern(@Pattern(regexp = "(") s: String)
