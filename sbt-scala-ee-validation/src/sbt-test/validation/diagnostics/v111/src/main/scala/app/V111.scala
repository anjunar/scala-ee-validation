package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V111: look-behind needs ECMAScript 2018; the build says the module links for 2015.
final case class Behind(@Pattern(regexp = "(?<=a)b") s: String)
