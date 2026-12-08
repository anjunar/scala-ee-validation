package com.anjunar.scalaee.validation.property

import com.anjunar.scalaee.property.{Observable, ReadOnlyListProperty, ReadOnlyMapProperty, ReadOnlyProperty, ReadOnlySetProperty}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection, Type, Property as MemberProperty}
import com.anjunar.scalaee.validation.spi.ValueAccess

import java.util.concurrent.ConcurrentHashMap
import scala.collection.immutable.VectorMap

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

  /** The class `get` reads `property` as, so that a rule on a holder is compared with its value (V106, A-V2): the value
    * type's class of a scalar holder where the access can name it (a primitive, `String`, a Java box or a class
    * Reflection describes; else `None`, and each value is checked), `Vector` for a list or set, `VectorMap` for a map,
    * the member's own class for a plain member.
    */
  override def valueClass(owner: ClassDescriptor[?], property: MemberProperty[?, ?]): Option[Class[?]] =
    val model = models.get(owner.runtimeClass) match
      case null =>
        val m     = Some(resolver.resolve(owner.asInstanceOf[ClassDescriptor[AnyRef]]).asInstanceOf[PropertyModel[AnyRef]])
        val prior = models.putIfAbsent(owner.runtimeClass, m)
        if prior != null then prior else m
      case cached => cached
    model.flatMap(_.property(property.name)) match
      case Some(s: LogicalProperty.Scalar[?]) => PropertyValueAccess.erasedClass(s.valueType)
      case Some(_: LogicalProperty.ListOf[?]) => Some(classOf[Vector[?]])
      case Some(_: LogicalProperty.SetOf[?])  => Some(classOf[Vector[?]])
      case Some(_: LogicalProperty.MapOf[?])  => Some(classOf[VectorMap[?, ?]])
      case _                                  => ValueAccess.Default.valueClass(owner, property)

object PropertyValueAccess:
  /** One instance with its own resolver, for applications that need no other. */
  lazy val default: PropertyValueAccess = new PropertyValueAccess(new PropertyResolver)

  private val named: Map[String, Class[?]] = Map(
    "scala/Int#"            -> classOf[Int],
    "scala/Long#"           -> classOf[Long],
    "scala/Double#"         -> classOf[Double],
    "scala/Float#"          -> classOf[Float],
    "scala/Short#"          -> classOf[Short],
    "scala/Byte#"           -> classOf[Byte],
    "scala/Char#"           -> classOf[Char],
    "scala/Boolean#"        -> classOf[Boolean],
    "java/lang/String#"     -> classOf[String],
    "scala/Predef.String#"  -> classOf[String],
    "java/lang/Integer#"    -> classOf[java.lang.Integer],
    "java/lang/Long#"       -> classOf[java.lang.Long],
    "java/lang/Double#"     -> classOf[java.lang.Double],
    "java/lang/Float#"      -> classOf[java.lang.Float],
    "java/lang/Short#"      -> classOf[java.lang.Short],
    "java/lang/Byte#"       -> classOf[java.lang.Byte],
    "java/lang/Character#"  -> classOf[java.lang.Character],
    "java/lang/Boolean#"    -> classOf[java.lang.Boolean]
  )

  /** The class a value type erases to, where it can be named on every platform without loading classes by name. */
  private[property] def erasedClass(t: Type): Option[Class[?]] = t match
    case Type.Annotated(u, _)             => erasedClass(u)
    case Type.Class(sym)                  => named.get(sym.value).orElse(Reflection.registry.bySymbol(sym).map(_.runtimeClass))
    case Type.Applied(Type.Class(sym), _) => Reflection.registry.bySymbol(sym).map(_.runtimeClass)
    case _                                => None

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
