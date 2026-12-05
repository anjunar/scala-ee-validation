package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V113: @OverridesAttribute naming an attribute @Size does not have.
@reflect @Constraint() @Size(max = 3)
final class BadOverride(
    @OverridesAttribute(classOf[Size], "maximum") val max: Int = 3,
    val message: String = "bad",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation
final case class UsesBadOverride(@BadOverride s: String)
