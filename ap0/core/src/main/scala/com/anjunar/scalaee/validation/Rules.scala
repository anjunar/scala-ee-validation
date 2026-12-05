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
abstract class PropertyRule[T, V](using ownerTag: ClassTag[T], valueTag: ClassTag[V]):
  final val ownerClass: Class[?] = ownerTag.runtimeClass
  final val valueClass: Class[?] = valueTag.runtimeClass

  private val declared   = ArrayBuffer.empty[Dependency[T, ?]]
  private var sealedRule = false

  /** Declares a dependency on the property that `selector` selects; checked by the compiler (5.4). */
  protected inline def dependency[W](inline selector: T => W): Dependency[T, W] =
    register[W](PropertyRef.name[T, W](selector))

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

/** A compile-time checked property reference: `PropertyRef.name[Booking, LocalDate](_.start)` is the literal
  * `"start"`, and anything but the selection of a parameterless member of `T` is a compile error (5.4, E-V16).
  */
object PropertyRef:
  inline def name[T, W](inline selector: T => W): String = ${ nameImpl[T, W]('selector) }

  private def nameImpl[T: Type, W: Type](selector: Expr[T => W])(using Quotes): Expr[String] =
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
      case Some(n) => Expr(n)
      case None =>
        report.errorAndAbort(s"expected the selection of a property of ${Type.show[T]}, such as _.start, but got ${selector.show}")
