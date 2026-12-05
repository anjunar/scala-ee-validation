package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V101: a constraint class without message and groups.
@reflect @Constraint() final class NoMessage() extends StaticAnnotation
final case class UsesNoMessage(@NoMessage a: String)
