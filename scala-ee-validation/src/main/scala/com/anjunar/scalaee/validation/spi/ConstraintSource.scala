package com.anjunar.scalaee.validation.spi

import com.anjunar.scalaee.reflection.{ClassDescriptor, ObjectDescriptor, Reflection}
import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.Default

import scala.annotation.StaticAnnotation

/** A declaration for a path of members relative to the model being described. Nested declarations only apply
  * when the engine reaches that path from its declaring model.
  */
final case class PropertyDeclaration(
    path: Vector[String],
    annotations: Vector[StaticAnnotation],
    position: String = "",
    groups: Vector[Class[?]] = Vector.empty
):
  require(path.nonEmpty && path.forall(_.nonEmpty), "a property declaration must name a member")

/** A programmatic rule evaluated at the object level. Reads use the engine's snapshot of the owner's members, so
  * pending changes and cross-property dependency handling work in the same way as for property rules.
  */
final class ObjectDeclaration(
    val name: String,
    val dependencies: Vector[String],
    val test: (String => Any) => Boolean,
    val message: String,
    val groups: Vector[Class[?]] = Vector(classOf[Default]),
    val position: String = ""
) extends StaticAnnotation

/** A second source of validation declarations. Singleton implementations are discovered through Reflection, including
  * when the application's reflection scope is Annotated. Implementations must be immutable after initialization.
  */
@reflect trait ConstraintSource:
  def model: ClassDescriptor[?]
  def propertyDeclarations: Vector[PropertyDeclaration]
  def objectDeclarations: Vector[ObjectDeclaration] = Vector.empty

object ConstraintSource:
  def discovered: Vector[ConstraintSource] =
    Reflection.registry.subtypesOf[ConstraintSource].collect {
      case descriptor: ObjectDescriptor[?] => descriptor.instance.asInstanceOf[ConstraintSource]
    }.toVector
