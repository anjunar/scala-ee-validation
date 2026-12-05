package com.anjunar.scalaee.validation.extras.internal

import com.anjunar.scalaee.validation.ConstraintDeclarationException
import com.anjunar.scalaee.validation.extras.*
import com.anjunar.scalaee.validation.spi.*

// The validators of -extras (ARCHITECTURE.md 4.4). The algorithms are Hibernate Validator 9.1.4's (Apache 2.0;
// org.hibernate.validator.internal.constraintvalidators.hv.ModCheckBase, LuhnCheckValidator, Mod10CheckValidator,
// Mod11CheckValidator, EANValidator and ISBNValidator, and internal.util.ModUtil), ported (Q-V9; see NOTICE.md).
// Hibernate takes the digits with `substring` and `charAt` and reads their exceptions as an invalid value; the port
// checks the indexes first, since on Scala.js an index out of bounds is undefined behaviour, not an exception.

/** Where a value's digits and its check digit are (Hibernate's `ModCheckBase`). */
final class ModRange(val startIndex: Int, val endIndex: Int, val checkDigitIndex: Int, val ignoreNonDigits: Boolean)

private[extras] object ModRange:
  /** Hibernate's `validateOptions`; what it rejects is V109. */
  def apply(name: String, startIndex: Int, endIndex: Int, checkDigitIndex: Int, ignoreNonDigits: Boolean): ModRange =
    def fail(why: String) =
      throw new ConstraintDeclarationException(
        s"V109: @$name(startIndex = $startIndex, endIndex = $endIndex, checkDigitIndex = $checkDigitIndex): $why"
      )
    if startIndex < 0 then fail("the start index cannot be negative")
    if endIndex < 0 then fail("the end index cannot be negative")
    if startIndex > endIndex then fail("the start index must not be after the end index")
    if checkDigitIndex > 0 && startIndex <= checkDigitIndex && endIndex > checkDigitIndex then
      fail("the check digit must not lie inside the range")
    new ModRange(startIndex, endIndex, checkDigitIndex, ignoreNonDigits)

/** Hibernate's `ModCheckBase.isValid`: the digits and the check digit of `value`, then `valid` on them. */
private[extras] object ModCheck:
  def isValid(value: CharSequence, r: ModRange, context: ConstraintContext)(valid: (Array[Int], Char) => Boolean): Boolean =
    val s = value.toString
    val n = s.length
    // extractVerificationString, extractCheckDigit
    val (from, until) =
      if r.endIndex == Int.MaxValue then (0, n - 1)
      else if r.checkDigitIndex == -1 then (r.startIndex, r.endIndex)
      else (r.startIndex, r.endIndex + 1)
    val checkAt =
      if r.checkDigitIndex == -1 then (if r.endIndex == Int.MaxValue then n - 1 else r.endIndex)
      else r.checkDigitIndex
    val ok =
      from >= 0 && from <= until && until <= n && checkAt >= 0 && checkAt < n && {
        val digits = extractDigits(s.substring(from, until), r.ignoreNonDigits)
        digits != null && valid(digits, s.charAt(checkAt))
      }
    if !ok then context.parameter("validatedValue", s)
    ok

  /** The digits, without the characters other than 0 to 9 if `ignore`; `null` if a character is not a digit. */
  private def extractDigits(s: String, ignore: Boolean): Array[Int] =
    val out = Array.newBuilder[Int]
    var i   = 0
    while i < s.length do
      val c = s.charAt(i)
      if !(ignore && (c < '0' || c > '9')) then
        if !Character.isDigit(c) then return null
        out += Character.digit(c, 10)
      i += 1
    out.result()

  /** Hibernate's `extractDigit` on the check digit: its value, or -1 if it is not a digit. */
  def digit(c: Char): Int = if Character.isDigit(c) then Character.digit(c, 10) else -1

/** Hibernate's `ModUtil`. */
private[extras] object ModUtil:
  def luhn(digits: Array[Int]): Int =
    var sum  = 0
    var even = true
    var i    = digits.length - 1
    while i >= 0 do
      var d = digits(i)
      if even then d <<= 1
      if d > 9 then d -= 9
      sum += d
      even = !even
      i -= 1
    (10 - (sum % 10)) % 10

  def mod10(digits: Array[Int], multiplier: Int, weight: Int): Int =
    var sum  = 0
    var even = true
    var i    = digits.length - 1
    while i >= 0 do
      sum += digits(i) * (if even then multiplier else weight)
      even = !even
      i -= 1
    (10 - (sum % 10)) % 10

  /** `calculateModXCheckWithWeights` without custom weights, as `@Mod11Check` calls it. */
  def mod11(digits: Array[Int], threshold: Int): Int =
    var sum        = 0
    var multiplier = 1
    var i          = digits.length - 1
    while i >= 0 do
      multiplier += 1
      if multiplier > threshold then multiplier = 2
      sum += digits(i) * multiplier
      i -= 1
    11 - (sum % 11)

object LuhnCheckValidator extends PreparingValidator[LuhnCheck, CharSequence, ModRange]:
  def prepare(c: LuhnCheck): ModRange = ModRange("LuhnCheck", c.startIndex, c.endIndex, c.checkDigitIndex, c.ignoreNonDigitCharacters)
  def check(value: CharSequence, r: ModRange, context: ConstraintContext): Boolean =
    ModCheck.isValid(value, r, context)((digits, check) => ModCheck.digit(check) == ModUtil.luhn(digits))

final class Mod10Prepared(val range: ModRange, val multiplier: Int, val weight: Int)

object Mod10CheckValidator extends PreparingValidator[Mod10Check, CharSequence, Mod10Prepared]:
  def prepare(c: Mod10Check): Mod10Prepared =
    val r = ModRange("Mod10Check", c.startIndex, c.endIndex, c.checkDigitIndex, c.ignoreNonDigitCharacters)
    if c.multiplier < 0 then throw new ConstraintDeclarationException(s"V109: @Mod10Check(multiplier = ${c.multiplier}): cannot be negative")
    if c.weight < 0 then throw new ConstraintDeclarationException(s"V109: @Mod10Check(weight = ${c.weight}): cannot be negative")
    new Mod10Prepared(r, c.multiplier, c.weight)
  def check(value: CharSequence, p: Mod10Prepared, context: ConstraintContext): Boolean =
    ModCheck.isValid(value, p.range, context)((digits, check) => ModCheck.digit(check) == ModUtil.mod10(digits, p.multiplier, p.weight))

final class Mod11Prepared(val range: ModRange, val threshold: Int, val treatCheck10As: Char, val treatCheck11As: Char, val reverse: Boolean)

object Mod11CheckValidator extends PreparingValidator[Mod11Check, CharSequence, Mod11Prepared]:
  def prepare(c: Mod11Check): Mod11Prepared =
    val r = ModRange("Mod11Check", c.startIndex, c.endIndex, c.checkDigitIndex, c.ignoreNonDigitCharacters)
    for (name, ch) <- Seq("treatCheck10As" -> c.treatCheck10As, "treatCheck11As" -> c.treatCheck11As) do
      if !Character.isLetterOrDigit(ch) then
        throw new ConstraintDeclarationException(s"V109: @Mod11Check($name = '$ch'): must be a letter or a digit")
    new Mod11Prepared(r, c.threshold, c.treatCheck10As, c.treatCheck11As, c.processingDirection == Mod11Check.ProcessingDirection.LEFT_TO_RIGHT)
  def check(value: CharSequence, p: Mod11Prepared, context: ConstraintContext): Boolean =
    ModCheck.isValid(value, p.range, context) { (digits, check) =>
      val ds = if p.reverse then digits.reverse else digits
      ModUtil.mod11(ds, p.threshold) match
        case 10 => check == p.treatCheck10As
        case 11 => check == p.treatCheck11As
        case r  => ModCheck.digit(check) == r
    }

/** The length of an EAN; its check digit is the composing `@Mod10Check`'s. */
object EANValidator extends ConstraintValidator[EAN, CharSequence]:
  def isValid(value: CharSequence, c: EAN, context: ConstraintContext): Boolean =
    value.length == (c.`type` match
      case EAN.Type.EAN13 => 13
      case EAN.Type.EAN8  => 8)

object ISBNValidator extends ConstraintValidator[ISBN, CharSequence]:
  def isValid(value: CharSequence, c: ISBN, context: ConstraintContext): Boolean =
    // Hibernate's `[^\dX]` removed; `\d` is 0 to 9 without UNICODE_CHARACTER_CLASS
    val b = new java.lang.StringBuilder
    var i = 0
    while i < value.length do
      val ch = value.charAt(i)
      if (ch >= '0' && ch <= '9') || ch == 'X' then b.append(ch)
      i += 1
    val digits = b.toString
    c.`type` match
      case ISBN.Type.ISBN_10 => digits.length == 10 && isbn10(digits)
      case ISBN.Type.ISBN_13 => digits.length == 13 && isbn13(digits)
      case ISBN.Type.ANY     => (digits.length == 10 && isbn10(digits)) || (digits.length == 13 && isbn13(digits))

  private def isbn10(s: String): Boolean =
    var sum = 0
    var i   = 0
    while i < s.length - 1 do
      sum += (s.charAt(i) - '0') * (10 - i)
      i += 1
    sum += (if s.charAt(9) == 'X' then 10 else s.charAt(9) - '0')
    sum % 11 == 0

  private def isbn13(s: String): Boolean =
    var sum = 0
    var i   = 0
    while i < s.length do
      sum += (s.charAt(i) - '0') * (if i % 2 == 0 then 1 else 3)
      i += 1
    sum % 10 == 0
