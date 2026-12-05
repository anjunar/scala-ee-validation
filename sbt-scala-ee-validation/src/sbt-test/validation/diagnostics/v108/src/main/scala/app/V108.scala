package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V108: a composed constraint that contains itself.
@reflect @Constraint() @ComposedB final class ComposedA(val message: String = "a", val groups: Array[Class[?]] = Array())
    extends StaticAnnotation
@reflect @Constraint() @ComposedA final class ComposedB(val message: String = "b", val groups: Array[Class[?]] = Array())
    extends StaticAnnotation
final case class UsesCycle(@ComposedA a: String)
