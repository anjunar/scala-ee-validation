package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import java.math.BigDecimal as JBigDecimal

// The numeric built-ins (ARCHITECTURE.md 4.4). @Min and @Max compare floating point exactly (4.4); @DecimalMin,
// @DecimalMax, the sign constraints and @Digits read it by its shortest decimal form, as Hibernate Validator does.

/** A validator of every number class of 4.4. */
abstract class NumberValidator[A <: scala.annotation.StaticAnnotation] extends ConstraintValidator[A, Any]:
  override def accepts(value: Any): Boolean = Numbers.isNumber(value)
  override def acceptsDeclared(declared: Class[?]): Boolean = Numbers.isNumberClass(declared)

/** A decimal bound, prepared once per declaration: the bound, whether it is inclusive, and the template of the
  * exclusive message if the declaration uses the default message (8.1: no EL chooses between the two).
  */
final class DecimalBound(val bound: JBigDecimal, val inclusive: Boolean, val exclusiveMessage: Option[String])

/** A validator of numbers and of `CharSequence`s that parse as decimals (an unparsable one is invalid). */
abstract class DecimalValidator[A <: scala.annotation.StaticAnnotation] extends PreparingValidator[A, Any, DecimalBound]:
  override def accepts(value: Any): Boolean = Numbers.isNumber(value) || value.isInstanceOf[CharSequence]
  override def acceptsDeclared(declared: Class[?]): Boolean =
    Numbers.isNumberClass(declared) || ConstraintValidator.related(declared, classOf[CharSequence])

  /** The sign of `value - bound`; `None` for NaN and an unparsable text. */
  protected def compare(value: Any, b: DecimalBound): Option[Int] =
    val read = value match
      case s: CharSequence => Numbers.parse(s.toString).map(new Reading(0, _))
      case n               => Numbers.decimal(n)
    read.map(_.compareTo(b.bound))

  protected def failed(b: DecimalBound, context: ConstraintContext): Boolean =
    if !b.inclusive then b.exclusiveMessage.foreach(m => context.violation(m).add())
    false

object MinValidator extends NumberValidator[Min]:
  def isValid(value: Any, c: Min, context: ConstraintContext): Boolean =
    Numbers.compare(value, JBigDecimal.valueOf(c.value), Numbers.exact).exists(_ >= 0)

object MaxValidator extends NumberValidator[Max]:
  def isValid(value: Any, c: Max, context: ConstraintContext): Boolean =
    Numbers.compare(value, JBigDecimal.valueOf(c.value), Numbers.exact).exists(_ <= 0)

/** The bound of `@DecimalMin` and `@DecimalMax`, parsed once; a bad one is V109 (Declarations), checked before. */
private def bound(value: String): JBigDecimal = Numbers.parse(value).getOrElse(JBigDecimal.ZERO)

object DecimalMinValidator extends DecimalValidator[DecimalMin]:
  def prepare(c: DecimalMin): DecimalBound =
    new DecimalBound(bound(c.value), c.inclusive, Option.when(c.message == "{scalaee.validation.DecimalMin.message}")("{scalaee.validation.DecimalMin.exclusive.message}"))
  def check(value: Any, b: DecimalBound, context: ConstraintContext): Boolean =
    compare(value, b).exists(r => if b.inclusive then r >= 0 else r > 0) || failed(b, context)

object DecimalMaxValidator extends DecimalValidator[DecimalMax]:
  def prepare(c: DecimalMax): DecimalBound =
    new DecimalBound(bound(c.value), c.inclusive, Option.when(c.message == "{scalaee.validation.DecimalMax.message}")("{scalaee.validation.DecimalMax.exclusive.message}"))
  def check(value: Any, b: DecimalBound, context: ConstraintContext): Boolean =
    compare(value, b).exists(r => if b.inclusive then r <= 0 else r < 0) || failed(b, context)

private def sign(value: Any): Option[Int] = Numbers.decimal(value).map(_.signum)

object PositiveValidator extends NumberValidator[Positive]:
  def isValid(value: Any, c: Positive, context: ConstraintContext): Boolean = sign(value).exists(_ > 0)

object PositiveOrZeroValidator extends NumberValidator[PositiveOrZero]:
  def isValid(value: Any, c: PositiveOrZero, context: ConstraintContext): Boolean = sign(value).exists(_ >= 0)

object NegativeValidator extends NumberValidator[Negative]:
  def isValid(value: Any, c: Negative, context: ConstraintContext): Boolean = sign(value).exists(_ < 0)

object NegativeOrZeroValidator extends NumberValidator[NegativeOrZero]:
  def isValid(value: Any, c: NegativeOrZero, context: ConstraintContext): Boolean = sign(value).exists(_ <= 0)

/** Hibernate's reading: a `BigDecimal` as it is, any other number by its string form without trailing zeros, a
  * `CharSequence` parsed; infinities and NaN have no digits and are invalid. A `Float` by `Float.toString` (`0.1f` has
  * one digit), before a `Double`: on Scala.js every number is a `Double`, and one a `Float` can hold is read as a `Float`
  * (10.3).
  */
object DigitsValidator extends ConstraintValidator[Digits, Any]:
  override def accepts(value: Any): Boolean = Numbers.isNumber(value) || value.isInstanceOf[CharSequence]
  override def acceptsDeclared(declared: Class[?]): Boolean =
    Numbers.isNumberClass(declared) || ConstraintValidator.related(declared, classOf[CharSequence])
  def isValid(value: Any, c: Digits, context: ConstraintContext): Boolean =
    val digits: Option[JBigDecimal] = value match
      case s: CharSequence => Numbers.parse(s.toString)
      case b: JBigDecimal  => Some(b)
      case b: BigDecimal   => Some(b.bigDecimal)
      case f: Float        => if f.isNaN || f.isInfinite then None else Some(Shortest.float(f).stripTrailingZeros)
      case d: Double       => if d.isNaN || d.isInfinite then None else Some(Shortest.double(d).stripTrailingZeros)
      case n               => Numbers.parse(n.toString).map(_.stripTrailingZeros)
    digits.exists { d =>
      val integerPart  = d.precision - d.scale
      val fractionPart = if d.scale < 0 then 0 else d.scale
      c.integer >= integerPart && c.fraction >= fractionPart
    }
