//> using scala 3.9.0
package dep

import scala.quoted.*

/** A typed, compile-time checked reference to a property of `T` whose value type is `V` (ARCHITECTURE.md 5.4). */
final case class Dependency[T, V](name: String)

/** A view of the owning object that only lets a rule read the dependencies it declared (ARCHITECTURE.md 5.4). */
trait Snapshot[T]:
  def apply[V](d: Dependency[T, V]): V

object Snapshot:
  /** `read` gives a property's value by name: from pending changes first, else from the instance. */
  def of[T](read: String => Any): Snapshot[T] = new Snapshot[T]:
    def apply[V](d: Dependency[T, V]): V = read(d.name).asInstanceOf[V]

/** A cross-property rule on a property of type `V` in a class `T`. */
abstract class PropertyRule[T, V]:
  private val declared = collection.mutable.ArrayBuffer.empty[Dependency[T, ?]]
  final def dependencies: Seq[Dependency[T, ?]] = declared.toSeq
  protected final def register[W](d: Dependency[T, W]): Dependency[T, W] = { declared += d; d }
  protected inline def dependency[W](inline selector: T => W): Dependency[T, W] =
    register(Dependency[T, W](PropertyRef.name[T, W](selector)))
  def isValid(value: V, in: Snapshot[T]): Boolean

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
      case _ => None
    lambda(selector.asTerm) match
      case Some(n) => Expr(n)
      case None    => report.errorAndAbort(s"expected the selection of a property of ${Type.show[T]}, such as _.start, but got ${selector.show}")
