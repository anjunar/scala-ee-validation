package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V206 (with V112): both container element syntaxes on one property.
final case class Both(@Each(Array(new NotBlank())) tags: List[String @NotBlank])
