package com.anjunar.scalaee.validation.internal

import com.anjunar.scalaee.reflection.{ClassDescriptor, Property as MemberProperty}
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}

import scala.annotation.StaticAnnotation
import scala.reflect.ClassTag

/** The values of the owner's properties, with pending changes overlaid (5.4, 6.1). */
trait PropertyValues:
  def apply(name: String): Any

/** Checks a cross-property constraint (ARCHITECTURE.md 5.2, 5.3): reads the constrained value and the values of its
  * dependencies. The validators of the cross-property built-ins and of `@Satisfies`; not an SPI. The engine evaluates
  * them in level 2 with the owner's values (5.6).
  */
abstract class CrossPropertyValidator[A <: StaticAnnotation, V: ClassTag] extends ConstraintValidator[A, V]:

  /** The names of the properties this declaration reads besides its own. */
  def dependencies(constraint: A): Seq[String]

  /** Checks the declaration when the metadata is built (V105, V106); throws `ConstraintDeclarationException`.
    * `valueClass` is the class of the values the factory's `ValueAccess` reads from the property, `None` where it cannot
    * tell before a value exists (A-V2).
    */
  def declare(constraint: A, owner: ClassDescriptor[?], property: MemberProperty[?, ?], valueClass: Option[Class[?]]): Unit = ()

  def isValid(value: V, constraint: A, in: PropertyValues, context: ConstraintContext): Boolean
  def isValidAbsent(constraint: A, in: PropertyValues, context: ConstraintContext): Boolean = true

  /** Not called: a cross-property validator needs the owner's values, which the engine passes to the overload. */
  final def isValid(value: V, constraint: A, context: ConstraintContext): Boolean =
    throw new UnsupportedOperationException(s"${getClass.getName} is a cross-property validator: it needs the owner's values")
