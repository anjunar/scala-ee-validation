package probe.constraints

import scala.quoted.*

/** A compile-time checked property reference: `PropertyRef.name[Booking](_.start)` is the literal "start", and anything
  * but the selection of a parameterless member of `T` is a compile error (ARCHITECTURE.md 5.3).
  */
object PropertyRef:
  inline def name[T](inline selector: T => Any): String = ${ nameImpl[T]('selector) }

  private def nameImpl[T: Type](selector: Expr[T => Any])(using Quotes): Expr[String] =
    import quotes.reflect.*

    def member(body: Term, param: Symbol): Option[String] = body match
      case Inlined(_, Nil, inner) => member(inner, param)
      case Typed(inner, _)        => member(inner, param)
      case sel @ Select(Ident(_), name) if sel.qualifier.symbol == param =>
        val s = sel.symbol
        val parameterless =
          s.isValDef || (s.isDefDef && s.paramSymss.forall(_.forall(_.isTypeParam)) && s.paramSymss.isEmpty)
        Option.when(parameterless)(name)
      case _ => None

    def lambda(t: Term): Option[String] = t match
      case Inlined(_, Nil, inner) => lambda(inner)
      case Block(List(d @ DefDef(_, List(TermParamClause(List(p))), _, Some(body))), _: Closure) =>
        member(body, p.symbol)
      case _ => None

    lambda(selector.asTerm) match
      case Some(n) => Expr(n)
      case None =>
        report.errorAndAbort(
          s"expected the selection of a property of ${Type.show[T]}, such as _.start, but got ${selector.show}"
        )
