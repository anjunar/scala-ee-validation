package com.anjunar.scalaee.validation.extras

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.{Constraint, OverridesAttribute, ReportAsSingleViolation}
import com.anjunar.scalaee.validation.extras.internal.*

import scala.annotation.StaticAnnotation

// The check-digit constraints (ARCHITECTURE.md 4.4): Hibernate Validator's, with its names, attributes and defaults
// (Q-V9, Q-V14). Their messages are in ExtrasMessages, which a factory registers like an application's catalog:
// `ValidatorFactory.builder.messages(app, ExtrasMessages)`. @Normalized is in the JVM's sources only: Scala.js has no
// java.text.Normalizer (scalajvm/.../Normalized.scala).
//
// The digits of a value: by default all characters but the last, which is the check digit. `startIndex` and `endIndex`
// select the characters `[startIndex, endIndex)` instead, and the check digit is the one at `endIndex`, unless
// `checkDigitIndex` names another. With `ignoreNonDigitCharacters`, characters other than 0 to 9 among the digits are
// left out; otherwise they make the value invalid. A value too short for the indexes is invalid. Indexes that cannot
// be right are V109: a negative start or end, an end before the start, a check digit inside the range.

/** The Luhn algorithm (Modulo 10, doubling every second digit from the right), as credit card numbers use it. */
@reflect @Constraint(validatedBy = Array(LuhnCheckValidator))
final class LuhnCheck(
    val startIndex: Int = 0,
    val endIndex: Int = Int.MaxValue,
    val checkDigitIndex: Int = -1,
    val ignoreNonDigitCharacters: Boolean = true,
    val message: String = "{scalaee.validation.LuhnCheck.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Modulo 10 with weights: from the right, digits alternately multiplied by `multiplier` and by `weight` (EAN, GTIN,
  * ISBN-13 with the defaults 3 and 1). A negative `multiplier` or `weight` is V109.
  */
@reflect @Constraint(validatedBy = Array(Mod10CheckValidator))
final class Mod10Check(
    val multiplier: Int = 3,
    val weight: Int = 1,
    val startIndex: Int = 0,
    val endIndex: Int = Int.MaxValue,
    val checkDigitIndex: Int = -1,
    val ignoreNonDigitCharacters: Boolean = true,
    val message: String = "{scalaee.validation.Mod10Check.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Modulo 11: from the right, digits multiplied by 2, 3, … up to `threshold`, then from 2 again; a remainder that leaves
  * 10 or 11 is written `treatCheck10As` or `treatCheck11As`, each a letter or digit (else V109). `LEFT_TO_RIGHT` weighs
  * the digits from the left.
  */
@reflect @Constraint(validatedBy = Array(Mod11CheckValidator))
final class Mod11Check(
    val threshold: Int = Int.MaxValue,
    val startIndex: Int = 0,
    val endIndex: Int = Int.MaxValue,
    val checkDigitIndex: Int = -1,
    val ignoreNonDigitCharacters: Boolean = false,
    val treatCheck10As: Char = 'X',
    val treatCheck11As: Char = '0',
    val processingDirection: Mod11Check.ProcessingDirection = Mod11Check.ProcessingDirection.RIGHT_TO_LEFT,
    val message: String = "{scalaee.validation.Mod11Check.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object Mod11Check:
  enum ProcessingDirection:
    case RIGHT_TO_LEFT, LEFT_TO_RIGHT

/** A credit card number: `@LuhnCheck` over the whole value, by default without ignoring other characters. A composed
  * constraint reported as one violation, as in Hibernate.
  */
@reflect @Constraint() @ReportAsSingleViolation @LuhnCheck()
final class CreditCardNumber(
    @OverridesAttribute(classOf[LuhnCheck], "ignoreNonDigitCharacters") val ignoreNonDigitCharacters: Boolean = false,
    val message: String = "{scalaee.validation.CreditCardNumber.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** An EAN-13 or EAN-8 barcode: exactly 13 or 8 characters, and `@Mod10Check` with its defaults. A composed constraint
  * reported as one violation, as in Hibernate.
  */
@reflect @Constraint(validatedBy = Array(EANValidator)) @ReportAsSingleViolation @Mod10Check()
final class EAN(
    val `type`: EAN.Type = EAN.Type.EAN13,
    val message: String = "{scalaee.validation.EAN.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object EAN:
  enum Type:
    case EAN13, EAN8

/** An ISBN-10, an ISBN-13, or either (`ANY`): its digits and `X`, other characters left out, of the right number and
  * with the right checksum.
  */
@reflect @Constraint(validatedBy = Array(ISBNValidator))
final class ISBN(
    val `type`: ISBN.Type = ISBN.Type.ISBN_13,
    val message: String = "{scalaee.validation.ISBN.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object ISBN:
  enum Type:
    case ISBN_10, ISBN_13, ANY
