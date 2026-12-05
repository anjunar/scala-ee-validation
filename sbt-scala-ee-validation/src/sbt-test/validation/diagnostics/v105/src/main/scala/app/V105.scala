package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V105: a cross-property constraint naming a property the class does not have.
final case class UnknownDependency(@GreaterThan("nope") a: Int)
