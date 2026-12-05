package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V107: a cyclic group sequence.
@reflect @GroupSequence(Array(classOf[CycleB])) trait CycleA
@reflect @GroupSequence(Array(classOf[CycleA])) trait CycleB
final case class Grouped(@NotBlank(groups = Array(classOf[CycleA])) s: String)
