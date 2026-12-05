package com.anjunar.scalaee.validation.property

import com.anjunar.scalaee.property.{Observable, ReadOnlyListProperty, ReadOnlyMapProperty, ReadOnlyProperty, ReadOnlySetProperty}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{Reflection, Property as MemberProperty}
import com.anjunar.scalaee.validation.spi.ValueAccess

import java.util.concurrent.ConcurrentHashMap

/** Reads a property through the Property Framework's logical model, so that constraints see values, not holders
  * (ARCHITECTURE.md 9.3):
  *
  *   - a scalar property (`val name: Property[String]`) is read as its value, the `String`;
  *   - a list property as a `Vector` of its elements, so that `@Size` and `@Each` see them;
  *   - a set property as a `Vector` of its elements in insertion order, so that the paths of its elements are stable;
  *   - a map property as a `VectorMap`, in insertion order;
  *   - a plain member, and a member the model does not know, as `ValueAccess.Default` reads it.
  *
  * An absent holder (`null`) is read as `null`. Install it on the factory:
  * `ValidatorFactory.builder.valueAccess(PropertyValueAccess.default)`. Thread-safe, as the resolver is (Prop. 12.4).
  */
final class PropertyValueAccess(val resolver: PropertyResolver) extends ValueAccess:

  private val models = new ConcurrentHashMap[Class[?], Option[PropertyModel[AnyRef]]]()

  /** The model of `target`'s class; `None` for a class Reflection does not describe. */
  def modelOf(target: AnyRef): Option[PropertyModel[AnyRef]] =
    val cls    = target.getClass
    val cached = models.get(cls)
    if cached != null then cached
    else
      val model = Reflection.ofInstance(target).map(d => resolver.resolve(d).asInstanceOf[PropertyModel[AnyRef]])
      val prior = models.putIfAbsent(cls, model)
      if prior != null then prior else model

  /** The logical property `name` of `target`'s class, if the model has one. */
  def logical(target: AnyRef, name: String): Option[LogicalProperty[AnyRef]] = modelOf(target).flatMap(_.property(name))

  def get(target: AnyRef, property: MemberProperty[?, ?]): Any =
    logical(target, property.name) match
      case Some(p) => PropertyValueAccess.read(p, target)
      case None    => ValueAccess.Default.get(target, property)

object PropertyValueAccess:
  /** One instance with its own resolver, for applications that need no other. */
  lazy val default: PropertyValueAccess = new PropertyValueAccess(new PropertyResolver)

  private def raw(p: LogicalProperty[AnyRef], target: AnyRef): Any =
    p.member.asInstanceOf[MemberProperty[AnyRef, Any]].get(target)

  /** The value of `p` on `target`, as the class comment describes it. The holder is read from the member directly, so
    * that an absent one reads as `null` instead of failing (`instance` refuses null, Prop. 12.4).
    */
  def read(p: LogicalProperty[AnyRef], target: AnyRef): Any =
    val h = raw(p, target)
    if h == null then null
    else
      p match
        case _: LogicalProperty.Scalar[?] => h.asInstanceOf[ReadOnlyProperty[Any]].get
        case _: LogicalProperty.ListOf[?] => h.asInstanceOf[ReadOnlyListProperty[Any]].snapshot
        case _: LogicalProperty.SetOf[?]  => h.asInstanceOf[ReadOnlySetProperty[Any]].snapshot
        case _: LogicalProperty.MapOf[?]  => h.asInstanceOf[ReadOnlyMapProperty[Any, Any]].snapshot
        case _: LogicalProperty.Plain[?]  => h

  /** The holder of `p` on `target`, which live validation observes: `None` for a plain member and an absent holder. */
  def holder(p: LogicalProperty[AnyRef], target: AnyRef): Option[Observable] = p match
    case _: LogicalProperty.Plain[?] => None
    case _ =>
      raw(p, target) match
        case o: Observable => Some(o)
        case _             => None
