package com.anjunar.scalaee.validation

import com.anjunar.scalaee.validation.spi.ConstraintContext

import scala.collection.mutable.ArrayBuffer
import scala.quoted.*
import scala.reflect.ClassTag

/** A typed reference to the property `name` of `T`, whose value type is `W` (ARCHITECTURE.md 5.4). Only the framework
  * creates dependencies.
  */
final class Dependency[T, W] private[validation] (val name: String):
  override def toString: String = s"Dependency($name)"

/** The owner as a rule may see it: only through declared dependencies (5.3). */
trait Snapshot[T]:
  def apply[W](dependency: Dependency[T, W]): W

/** A cross-property rule on a property of type `V` of an owner of type `T` (5.3). Stateless; one instance per rule.
  * Dependencies are declared during initialisation with `dependency(_.p)`; after the metadata is built the rule is
  * sealed and a later declaration throws (5.4).
  */
abstract class PropertyRule[T, V](using val ownerClass: ClassTag[T], val valueClass: ClassTag[V]):

  private val declared   = ArrayBuffer.empty[Dependency[T, ?]]
  private var sealedRule = false

  /** Declares a dependency on the property that `selector` selects; checked by the compiler (5.4). Its type is what the
    * rule is handed: the member's type, or for a holder of Scala EE Property what `PropertyValueAccess` reads it as
    * (9.3): the value `W` of a `Property[W]` or `ReadOnlyProperty[W]`, a `Vector` of the elements of a list or set
    * property, a `VectorMap` of a map property (A-V2). A rule on holders is validated through `PropertyValueAccess`.
    */
  protected transparent inline def dependency[W](inline selector: T => W): Dependency[T, ?] =
    ${ PropertyRule.dependencyImpl[T, W]('this, 'selector) }

  protected final def register[W](name: String): Dependency[T, W] = synchronized {
    if sealedRule then
      throw new IllegalStateException(
        s"${getClass.getName}: dependency($name) declared after the rule was sealed; declare dependencies as vals during initialisation"
      )
    val d = new Dependency[T, W](name)
    declared += d
    d
  }

  final def dependencies: Vector[Dependency[T, ?]] = synchronized(declared.toVector)
  final def isSealed: Boolean                      = synchronized(sealedRule)
  private[validation] final def seal(): Unit       = synchronized { sealedRule = true }

  def isValid(value: V, in: Snapshot[T], context: ConstraintContext): Boolean
  def isValidAbsent(in: Snapshot[T], context: ConstraintContext): Boolean = true

object PropertyRule:

  /** The holder types of Scala EE Property by their full names, as its resolution engine recognises them (a closed
    * table, Prop. 12.3), with the type arguments they take. Named, not referenced: the core does not depend on Property.
    */
  private val Scalars = Set("com.anjunar.scalaee.property.Property", "com.anjunar.scalaee.property.ReadOnlyProperty")
  private val Sequences = Set(
    "com.anjunar.scalaee.property.ListProperty",
    "com.anjunar.scalaee.property.ReadOnlyListProperty",
    "com.anjunar.scalaee.property.SetProperty",
    "com.anjunar.scalaee.property.ReadOnlySetProperty"
  )
  private val Maps = Set("com.anjunar.scalaee.property.MapProperty", "com.anjunar.scalaee.property.ReadOnlyMapProperty")

  /** The macro of `dependency`: public because a macro implementation must be reachable from every call site. */
  def dependencyImpl[T: Type, W: Type](rule: Expr[PropertyRule[T, ?]], selector: Expr[T => W])(using
      Quotes
  ): Expr[Dependency[T, ?]] =
    import quotes.reflect.*
    val name = PropertyRef.selected[T, W](selector)
    def bounded(t: TypeRepr): TypeRepr = t match
      case TypeBounds(_, hi) => hi
      case other             => other
    def read(t: TypeRepr): TypeRepr = t.dealias match
      case AnnotatedType(u, _) => read(u)
      case AppliedType(tycon, args) =>
        val holder = tycon.typeSymbol.fullName
        if args.size == 1 && Scalars(holder) then bounded(args.head)
        else if args.size == 1 && Sequences(holder) then TypeRepr.of[Vector].appliedTo(bounded(args.head))
        else if args.size == 2 && Maps(holder) then TypeRepr.of[scala.collection.immutable.VectorMap].appliedTo(args.map(bounded))
        else t
      case _ => t
    read(TypeRepr.of[W]).asType match
      case '[u] => '{ $rule.register[u](${ Expr(name) }) }

/** A compile-time checked property reference: `PropertyRef.name[Booking, LocalDate](_.start)` is the literal
  * `"start"`, and anything but the selection of a parameterless member of `T` is a compile error (5.4, E-V16).
  */
object PropertyRef:
  inline def name[T, W](inline selector: T => W): String = ${ nameImpl[T, W]('selector) }

  private def nameImpl[T: Type, W: Type](selector: Expr[T => W])(using Quotes): Expr[String] = Expr(selected[T, W](selector))

  /** The name `selector` selects, or a compile error. */
  private[validation] def selected[T: Type, W: Type](selector: Expr[T => W])(using Quotes): String =
    import quotes.reflect.*
    def member(body: Term, param: Symbol): Option[String] = body match
      case Inlined(_, Nil, inner) => member(inner, param)
      case Typed(inner, _)        => member(inner, param)
      case sel @ Select(Ident(_), name) if sel.qualifier.symbol == param =>
        val s = sel.symbol
        Option.when(s.isValDef || (s.isDefDef && s.paramSymss.isEmpty))(name)
      case _ => None
    def lambda(t: Term): Option[String] = t match
      case Inlined(_, Nil, inner) => lambda(inner)
      case Block(List(DefDef(_, List(TermParamClause(List(p))), _, Some(body))), _: Closure) => member(body, p.symbol)
      case _                                                                                  => None
    lambda(selector.asTerm) match
      case Some(n) => n
      case None =>
        report.errorAndAbort(s"expected the selection of a property of ${Type.show[T]}, such as _.start, but got ${selector.show}")
