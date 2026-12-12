package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.validation.ConstraintDeclarationException
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}

import java.math.BigDecimal as JBigDecimal

/** A number as the built-ins read it: a finite `value`, or an infinity (`value` null) of `sign` +1 or -1. A plain
  * class rather than an `Either`, which a Scala.js bundle would otherwise link for this alone (10.3).
  */
final class Reading(val sign: Int, val value: JBigDecimal):
  /** The sign of this minus `bound`. */
  def compareTo(bound: JBigDecimal): Int = if value == null then sign else value.compareTo(bound)
  /** The sign of this minus `that`. */
  def compareTo(that: Reading): Int =
    if value != null && that.value != null then value.compareTo(that.value)
    else if value == null && that.value == null then Integer.compare(sign, that.sign)
    else if value == null then sign
    else -that.sign
  def signum: Int = if value == null then sign else value.signum

/** Numbers as the built-ins read them (ARCHITECTURE.md 4.4). */
object Numbers:
  def isNumber(v: Any): Boolean = v match
    case _: Byte | _: Short | _: Int | _: Long | _: Float | _: Double                  => true
    case _: BigInt | _: BigDecimal | _: java.math.BigInteger | _: JBigDecimal         => true
    case _                                                                             => false

  /** Whether a property declared with class `c` can hold a number of `isNumber` (V104). */
  def isNumberClass(c: Class[?]): Boolean =
    ConstraintValidator.related(
      c,
      classOf[java.lang.Byte], classOf[java.lang.Short], classOf[java.lang.Integer], classOf[java.lang.Long],
      classOf[java.lang.Float], classOf[java.lang.Double], classOf[BigInt], classOf[BigDecimal],
      classOf[java.math.BigInteger], classOf[JBigDecimal]
    )

  /** The exact value; `None` for NaN and for what is not a number. Floating point is converted exactly, `0.1` to
    * `0.1000000000000000055511151231257827…`: what `@Min` and `@Max` compare (4.4).
    */
  def exact(v: Any): Option[Reading] = v match
    case d: Double => floating(d, new JBigDecimal(d))
    case f: Float  => floating(f.toDouble, new JBigDecimal(f.toDouble))
    case other     => integral(other)

  /** As `exact`, but floating point by its shortest decimal form (`BigDecimal.valueOf`), as Hibernate Validator reads it
    * against a decimal bound: what `@DecimalMin`, `@DecimalMax` and the sign constraints compare, so that `0.1` meets
    * `@DecimalMin("0.1")`. A `Float` is read as the double it widens to, as Hibernate reads it (`0.1f` as
    * `0.10000000149011612`); on Scala.js the two cannot be told apart anyway.
    */
  def decimal(v: Any): Option[Reading] = v match
    case d: Double => floating(d, Shortest.double(d))
    case f: Float  => floating(f.toDouble, Shortest.double(f.toDouble))
    case other     => integral(other)

  /** `d`, read as `finite` unless it is NaN or infinite; `finite` is evaluated only for a finite `d`. */
  private def floating(d: Double, finite: => JBigDecimal): Option[Reading] =
    if d.isNaN then None
    else if d.isInfinite then Some(new Reading(if d > 0 then 1 else -1, null))
    else Some(new Reading(0, finite))

  private def integral(v: Any): Option[Reading] =
    val d: JBigDecimal = v match
      case b: Byte                 => JBigDecimal.valueOf(b.toLong)
      case s: Short                => JBigDecimal.valueOf(s.toLong)
      case i: Int                  => JBigDecimal.valueOf(i.toLong)
      case l: Long                 => JBigDecimal.valueOf(l)
      case b: BigInt               => new JBigDecimal(b.bigInteger)
      case b: BigDecimal           => b.bigDecimal
      case b: java.math.BigInteger => new JBigDecimal(b)
      case b: JBigDecimal          => b
      case _                       => null
    if d == null then None else Some(new Reading(0, d))

  /** The sign of `v - bound`, from `read` (`exact` or `decimal`); `None` for NaN, which satisfies no bound. */
  def compare(v: Any, bound: JBigDecimal, read: Any => Option[Reading]): Option[Int] = read(v).map(_.compareTo(bound))

  /** A decimal written in an annotation or a value: `None` unless it parses. A text of more than [[MaxText]] characters
    * does not: the conversion costs the square of its length.
    */
  def parse(s: String): Option[JBigDecimal] =
    if s.length > MaxText then None
    else
      try Some(new JBigDecimal(s))
      catch case _: NumberFormatException => None

  private val MaxText = 4096

/** Helpers over values shared by the built-ins. */
object Values:
  def present(v: Any): Option[Any] = v match
    case null    => None
    case None    => None
    case Some(x) => present(x)
    case x       => Some(x)

  /** Whether a property declared with class `c` can hold a value of `sizeOf` (V104). */
  def hasSize(c: Class[?]): Boolean =
    isArrayClass(c) ||
      ConstraintValidator.related(c, classOf[CharSequence], classOf[Iterable[?]], classOf[java.util.Collection[?]], classOf[java.util.Map[?, ?]])

  /** Whether a property declared with class `c` can hold an array: an array class, or `Object` (V104). */
  def isArrayClass(c: Class[?]): Boolean = c.isArray || c == classOf[Object]

  def sizeOf(v: Any): Option[Int] = v match
    case s: CharSequence            => Some(s.length)
    case i: Iterable[?]             => Some(i.size)
    case c: java.util.Collection[?] => Some(c.size)
    case m: java.util.Map[?, ?]     => Some(m.size)
    case a: Array[?]                => Some(a.length)
    case _                          => None

  /** The elements of an `Iterable`, a Java `Collection` or an array; `None` for anything else. Arrays and Java
    * collections are walked by hand: `ArrayOps.iterator` and `asScala` would link an iterator per primitive array type
    * and the converters into a Scala.js bundle (10.3).
    */
  def elements(v: Any): Option[Iterator[Any]] = v match
    case i: Iterable[?] => Some(i.iterator)
    case c: java.util.Collection[?] =>
      val it = c.iterator()
      Some(new Iterator[Any]:
        def hasNext: Boolean = it.hasNext
        def next(): Any      = it.next())
    case a: Array[?] =>
      Some(new Iterator[Any]:
        private var i        = 0
        private val n        = scala.runtime.ScalaRunTime.array_length(a)
        def hasNext: Boolean = i < n
        def next(): Any =
          val x = scala.runtime.ScalaRunTime.array_apply(a, i)
          i += 1
          x)
    case _ => None

  /** Equality of the built-ins: numbers by value (`1 == 1L == BigDecimal("1.0")`), everything else by `==`. */
  def same(v: Any, w: Any): Boolean =
    if Numbers.isNumber(v) && Numbers.isNumber(w) then
      (Numbers.exact(v), Numbers.exact(w)) match
        case (Some(a), Some(b)) => a.compareTo(b) == 0
        case _                  => false // NaN equals nothing
    else v == w

  /** The sign of `v` compared with `w`: numbers exactly, otherwise through `Comparable` of the same class. */
  def compare(v: Any, w: Any): Int =
    if Numbers.isNumber(v) && Numbers.isNumber(w) then
      (Numbers.exact(v), Numbers.exact(w)) match
        case (Some(a), Some(b)) => a.compareTo(b)
        case _                  => throw new ConstraintDeclarationException("NaN cannot be compared")
    else
      (v, w) match
        case (a: Comparable[?], b) if a.getClass.isInstance(b) || b.getClass.isInstance(a) =>
          a.asInstanceOf[Comparable[Any]].compareTo(b)
        case _ =>
          throw new ConstraintDeclarationException(s"cannot compare a ${v.getClass.getName} with a ${w.getClass.getName}")

  private val MaxZeros = 1000

  /** The string form of 5.2: an enum by its name, a Boolean as true or false, a number by its decimal form. */
  def stringForm(v: Any): String = v match
    case e: java.lang.Enum[?] => e.name()
    case s: CharSequence      => s.toString
    case b: Boolean           => b.toString
    case n if Numbers.isNumber(n) =>
      Numbers.exact(n) match
        // In plain notation, as a declaration writes it, but for an exponent that no declaration spells out: 1e300000000
        // would be 300 million characters.
        case Some(r) if r.value != null =>
          val d = r.value.stripTrailingZeros
          if d.signum == 0 then "0" else if Math.abs(d.scale.toLong) > MaxZeros + d.precision then d.toString else d.toPlainString
        case _                          => String.valueOf(n)
    case other => String.valueOf(other) // a Scala enum case's toString is its name

  /** The condition of `@RequiredWhen` and `@NullWhen`: `w` present, and its string form in `in` / not in `notIn`. */
  def condition(w: Any, in: Array[String], notIn: Array[String], context: ConstraintContext): Boolean =
    present(w) match
      case None => false
      case Some(x) =>
        val s = stringForm(x)
        context.parameter("propertyValue", s)
        (in.isEmpty || in.contains(s)) && (notIn.isEmpty || !notIn.contains(s))
