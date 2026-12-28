package com.anjunar.scalaee.validation.metadata

import com.anjunar.scalaee.reflection.{ClassDescriptor, SymbolId, Property as MemberProperty}
import com.anjunar.scalaee.validation.spi.{ConstraintValidator, PropertyDeclaration}

import scala.annotation.StaticAnnotation

/** One declared constraint, prepared (ARCHITECTURE.md 12.3). Compared by identity: each declaration is one descriptor. */
final class ConstraintDescriptor(
    val annotation: StaticAnnotation,                // the typed instance: Size, GreaterThan, Satisfies, …
    val annotationType: SymbolId,                    // the constraint class, as Reflection names it
    val annotationClass: Class[?],
    val name: String,                                // the annotation class's simple name
    val attributes: Map[String, Any],                // message, groups and the constraint's own, in declaration order
    val messageTemplate: String,
    val groups: Vector[Class[?]],
    val composing: Vector[ConstraintDescriptor],
    val reportAsSingleViolation: Boolean,
    val crossProperty: Boolean,                      // read at level 2, with a snapshot of the owner (5.6)
    val dependencies: Vector[String],                // empty for a simple constraint
    val validators: Vector[ConstraintValidator[?, ?]], // validatedBy, validatedByClass, then the factory's (4.2)
    val prepared: Vector[Any]                        // per validator: what PreparingValidator.prepare returned (4.2)
):
  override def toString: String = s"@$name"

/** The constraints declared at one level of a property: on the property itself, or on its elements, keys or values
  * (`@Each`, `@EachKey`, `@EachValue`, 6.4), with nested levels for nested containers.
  */
final class ConstraintNode(
    val constraints: Vector[ConstraintDescriptor],
    val cascades: Boolean,
    val each: Option[ConstraintNode],
    val eachKey: Option[ConstraintNode],
    val eachValue: Option[ConstraintNode],
    val nested: Vector[PropertyDeclaration] = Vector.empty
):
  def isEmpty: Boolean = constraints.isEmpty && !cascades && each.isEmpty && eachKey.isEmpty && eachValue.isEmpty && nested.isEmpty
  // Matches, not closures: the metadata build calls these cold (A-V8).
  def cascadesAnywhere: Boolean = cascades || nested.nonEmpty || ConstraintNode.cascades(each) || ConstraintNode.cascades(eachKey) || ConstraintNode.cascades(eachValue)
  def all: Vector[ConstraintDescriptor] =
    if each.isEmpty && eachKey.isEmpty && eachValue.isEmpty then constraints
    else constraints ++ ConstraintNode.all(each) ++ ConstraintNode.all(eachKey) ++ ConstraintNode.all(eachValue)

object ConstraintNode:
  val empty: ConstraintNode = ConstraintNode(Vector.empty, false, None, None, None)

  private def cascades(n: Option[ConstraintNode]): Boolean = n match
    case Some(x) => x.cascadesAnywhere
    case None    => false

  private def all(n: Option[ConstraintNode]): Vector[ConstraintDescriptor] = n match
    case Some(x) => x.all
    case None    => Vector.empty

/** The constraints of one property (12.3). `elements`, `keys` and `values` are the first container level; `node` has
  * every level, for nested containers (`@Each(Array(new Each(...)))`).
  */
final class PropertyConstraints[T](val name: String, val member: MemberProperty[T, ?], val node: ConstraintNode):
  def constraints: Vector[ConstraintDescriptor] = node.constraints // simple and cross-property, in evaluation order
  def elements: Vector[ConstraintDescriptor]    = node.each.toVector.flatMap(_.constraints)
  def keys: Vector[ConstraintDescriptor]        = node.eachKey.toVector.flatMap(_.constraints)
  def values: Vector[ConstraintDescriptor]      = node.eachValue.toVector.flatMap(_.constraints)
  def cascades: Boolean                         = node.cascades
  override def toString: String                 = s"PropertyConstraints($name: ${node.all.mkString(" ")})"

/** The metadata of one class: its constrained properties in declaration order and the dependents index (5.9). */
final class ClassConstraints[T](
    val descriptor: ClassDescriptor[T],
    val properties: Vector[PropertyConstraints[T]],
    dependentsIndex: Map[String, Vector[(String, ConstraintDescriptor)]],
    val objectConstraints: Vector[ConstraintDescriptor] = Vector.empty
):
  // Built with loops, not closures: at the metadata build, mostly cold (A-V8).
  private val byName =
    val b  = Map.newBuilder[String, PropertyConstraints[T]]
    val it = properties.iterator
    while it.hasNext do
      val p = it.next()
      b += p.name -> p
    b.result()
  private val members =
    val b  = Map.newBuilder[String, MemberProperty[T, ?]]
    val it = descriptor.properties.iterator
    while it.hasNext do
      val p = it.next()
      b += p.name -> p
    b.result()

  def property(name: String): Option[PropertyConstraints[T]] = byName.get(name)

  /** Any property of the class, constrained or not, by name: what dependencies read. */
  def member(name: String): Option[MemberProperty[T, ?]] = members.get(name)

  /** The constraints that must run again when `name` changes, each with the property it is declared on: the
    * property's own, and every cross-property constraint that depends on it (5.9).
    */
  def dependents(name: String): Vector[(String, ConstraintDescriptor)] = dependentsIndex.getOrElse(name, Vector.empty)

  def isConstrained: Boolean = properties.nonEmpty || objectConstraints.nonEmpty
