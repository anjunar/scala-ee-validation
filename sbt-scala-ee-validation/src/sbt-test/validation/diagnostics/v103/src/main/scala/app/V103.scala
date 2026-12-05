package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V103: constraints on a method with parameters and on a parameter.
final class Service:
  def find(@NotBlank name: String): String = name
  @NotNull def compute(x: Int): String = x.toString
