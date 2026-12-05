package com.anjunar.scalaee.validation.constraints

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.{Constraint, OverridesAttribute, PropertyRule, ReportAsSingleViolation}
import com.anjunar.scalaee.validation.internal.validators.*

import scala.annotation.StaticAnnotation

// The built-in constraints of the core (ARCHITECTURE.md 4.4, 5.2, 6.4): Jakarta's names and attributes (Q-V14), the
// constraints taken from Hibernate Validator (Q-V9), the cross-property built-ins and the container element
// constraints. "Absent" is null or None; every constraint but @NotNull, @NotEmpty and @NotBlank accepts null, and every
// constraint but @NotNull accepts None (4.2, Q-V5).

// ---------------------------------------------------------------------------------------------------------------------
// Jakarta's set

/** The value is present; on an `Option`, `Some` (Q-V5). */
@reflect @Constraint(validatedBy = Array(NotNullValidator))
final class NotNull(
    val message: String = "{scalaee.validation.NotNull.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The value is absent. */
@reflect @Constraint(validatedBy = Array(NullValidator))
final class Null(
    val message: String = "{scalaee.validation.Null.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @Constraint(validatedBy = Array(AssertTrueValidator))
final class AssertTrue(
    val message: String = "{scalaee.validation.AssertTrue.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @Constraint(validatedBy = Array(AssertFalseValidator))
final class AssertFalse(
    val message: String = "{scalaee.validation.AssertFalse.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At least `value`. Numbers: `Byte` to `Long`, `BigInt`, `BigDecimal` (Scala and `java.math`), and `Float` and `Double`
  * compared exactly; NaN satisfies no bound.
  */
@reflect @Constraint(validatedBy = Array(MinValidator))
final class Min(
    val value: Long,
    val message: String = "{scalaee.validation.Min.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At most `value`; as `@Min`. */
@reflect @Constraint(validatedBy = Array(MaxValidator))
final class Max(
    val value: Long,
    val message: String = "{scalaee.validation.Max.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At least `value`, a decimal parsed when the metadata is built (V109); exclusive with `inclusive = false`. Numbers as
  * `@Min`, and a `CharSequence` that parses as a decimal (one that does not is invalid).
  */
@reflect @Constraint(validatedBy = Array(DecimalMinValidator))
final class DecimalMin(
    val value: String,
    val inclusive: Boolean = true,
    val message: String = "{scalaee.validation.DecimalMin.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At most `value`; as `@DecimalMin`. */
@reflect @Constraint(validatedBy = Array(DecimalMaxValidator))
final class DecimalMax(
    val value: String,
    val inclusive: Boolean = true,
    val message: String = "{scalaee.validation.DecimalMax.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Greater than 0; numbers as `@Min`. */
@reflect @Constraint(validatedBy = Array(PositiveValidator))
final class Positive(
    val message: String = "{scalaee.validation.Positive.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At least 0; numbers as `@Min`. */
@reflect @Constraint(validatedBy = Array(PositiveOrZeroValidator))
final class PositiveOrZero(
    val message: String = "{scalaee.validation.PositiveOrZero.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Less than 0; numbers as `@Min`. */
@reflect @Constraint(validatedBy = Array(NegativeValidator))
final class Negative(
    val message: String = "{scalaee.validation.Negative.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At most 0; numbers as `@Min`. */
@reflect @Constraint(validatedBy = Array(NegativeOrZeroValidator))
final class NegativeOrZero(
    val message: String = "{scalaee.validation.NegativeOrZero.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** At most `integer` digits before the point and `fraction` after it; values as `@DecimalMin`. Negative limits are V109. */
@reflect @Constraint(validatedBy = Array(DigitsValidator))
final class Digits(
    val integer: Int,
    val fraction: Int,
    val message: String = "{scalaee.validation.Digits.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The size of a `CharSequence` (UTF-16 units), an `Iterable` or Scala `Map`, a Java `Collection` or `Map`, or an array
  * is between `min` and `max`. Several validators, chosen by the value's class: the array of stable objects of A-V1.
  */
@reflect @Constraint(validatedBy = Array(SizeOfCharSequence, SizeOfIterable, SizeOfJavaCollection, SizeOfJavaMap, SizeOfArray))
final class Size(
    val min: Int = 0,
    val max: Int = Int.MaxValue,
    val message: String = "{scalaee.validation.Size.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Present and not empty; values as `@Size`. On `None`, valid (Q-V5). */
@reflect @Constraint(validatedBy = Array(NotEmptyValidator))
final class NotEmpty(
    val message: String = "{scalaee.validation.NotEmpty.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Present and with at least one character that is not `Character.isWhitespace`, as in Hibernate Validator. On `None`,
  * valid (Q-V5).
  */
@reflect @Constraint(validatedBy = Array(NotBlankValidator))
final class NotBlank(
    val message: String = "{scalaee.validation.NotBlank.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The whole value matches `regexp` with `flags`; the expression is compiled when the metadata is built (V110). */
@reflect @Constraint(validatedBy = Array(PatternValidator))
final class Pattern(
    val regexp: String,
    val flags: Array[Pattern.Flag] = Array(),
    val message: String = "{scalaee.validation.Pattern.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object Pattern:
  /** Jakarta's flags, with `java.util.regex.Pattern`'s values. Scala.js supports all but `CANON_EQ` (10.3). */
  enum Flag(val value: Int):
    case UNIX_LINES       extends Flag(0x01)
    case CASE_INSENSITIVE extends Flag(0x02)
    case COMMENTS         extends Flag(0x04)
    case MULTILINE        extends Flag(0x08)
    case DOTALL           extends Flag(0x20)
    case UNICODE_CASE     extends Flag(0x40)
    case CANON_EQ         extends Flag(0x80)

/** A well-formed e-mail address: Hibernate Validator's local-part and domain checks, ported, with its own IDNA ToASCII
  * (Punycode, RFC 3492) on every platform; then `regexp` with `flags`, which narrow it further.
  */
@reflect @Constraint(validatedBy = Array(EmailValidator))
final class Email(
    val regexp: String = ".*",
    val flags: Array[Pattern.Flag] = Array(),
    val message: String = "{scalaee.validation.Email.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

// ---------------------------------------------------------------------------------------------------------------------
// From Hibernate Validator (Q-V9)

/** The length of a `CharSequence` in UTF-16 units is between `min` and `max`. */
@reflect @Constraint(validatedBy = Array(LengthValidator))
final class Length(
    val min: Int = 0,
    val max: Int = Int.MaxValue,
    val message: String = "{scalaee.validation.Length.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The length of a `CharSequence` in code points is between `min` and `max`. Unlike Hibernate's, without normalisation,
  * which needs `java.text` (17.2).
  */
@reflect @Constraint(validatedBy = Array(CodePointLengthValidator))
final class CodePointLength(
    val min: Int = 0,
    val max: Int = Int.MaxValue,
    val message: String = "{scalaee.validation.CodePointLength.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** `@Min(min)` and `@Max(max)` in one, reported once with this message: a composed constraint, as in Hibernate. */
@reflect @Constraint() @ReportAsSingleViolation @Min(0) @Max(Long.MaxValue)
final class Range(
    @OverridesAttribute(classOf[Min], "value") val min: Long = 0L,
    @OverridesAttribute(classOf[Max], "value") val max: Long = Long.MaxValue,
    val message: String = "{scalaee.validation.Range.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** A URL as Hibernate Validator's `URLValidator` reads it, without `java.net`, with an optional `protocol`, `host` and
  * `port` it must have; then `regexp` with `flags`.
  */
@reflect @Constraint(validatedBy = Array(URLValidator))
final class URL(
    val protocol: String = "",
    val host: String = "",
    val port: Int = -1,
    val regexp: String = ".*",
    val flags: Array[Pattern.Flag] = Array(),
    val message: String = "{scalaee.validation.URL.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** A UUID in its 36-character form, as Hibernate Validator checks it: `version` 1 to 15, `variant` 0 to 2. */
@reflect @Constraint(validatedBy = Array(UUIDValidator))
final class UUID(
    val allowEmpty: Boolean = false,
    val allowNil: Boolean = true,
    val version: Array[Int] = Array(1, 2, 3, 4, 5),
    val variant: Array[Int] = Array(0, 1, 2),
    val letterCase: UUID.LetterCase = UUID.LetterCase.LOWER_CASE,
    val message: String = "{scalaee.validation.UUID.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object UUID:
  enum LetterCase:
    case LOWER_CASE, UPPER_CASE, INSENSITIVE

/** No two elements of an `Iterable`, a Java `Collection` or an array are equal (`==`). */
@reflect @Constraint(validatedBy = Array(UniqueElementsOfIterable, UniqueElementsOfJavaCollection, UniqueElementsOfArray))
final class UniqueElements(
    val message: String = "{scalaee.validation.UniqueElements.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

// ---------------------------------------------------------------------------------------------------------------------
// Cross-property built-ins (5.2): the other property by name, checked when the metadata is built (V105)

/** `v > w`, or `v >= w` with `orEqual`; valid when either is absent. Numbers, `CharSequence` and any `Comparable`. */
@reflect @Constraint(validatedBy = Array(GreaterThanValidator))
final class GreaterThan(
    val property: String,
    val orEqual: Boolean = false,
    val message: String = "{scalaee.validation.GreaterThan.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** `v < w`, or `v <= w` with `orEqual`; valid when either is absent. */
@reflect @Constraint(validatedBy = Array(LessThanValidator))
final class LessThan(
    val property: String,
    val orEqual: Boolean = false,
    val message: String = "{scalaee.validation.LessThan.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** `v == w` (numbers by value); valid when either is absent. */
@reflect @Constraint(validatedBy = Array(EqualToValidator))
final class EqualTo(
    val property: String,
    val message: String = "{scalaee.validation.EqualTo.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** `v != w` (numbers by value); valid when either is absent. */
@reflect @Constraint(validatedBy = Array(NotEqualToValidator))
final class NotEqualTo(
    val property: String,
    val message: String = "{scalaee.validation.NotEqualTo.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The value must be present when `property`'s string form is in `in` (or not in `notIn`); with neither, when it is
  * present. An absent `property` requires nothing.
  */
@reflect @Constraint(validatedBy = Array(RequiredWhenValidator))
final class RequiredWhen(
    val property: String,
    val in: Array[String] = Array(),
    val notIn: Array[String] = Array(),
    val message: String = "{scalaee.validation.RequiredWhen.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The value must be absent under the conditions of `@RequiredWhen`. */
@reflect @Constraint(validatedBy = Array(NullWhenValidator))
final class NullWhen(
    val property: String,
    val in: Array[String] = Array(),
    val notIn: Array[String] = Array(),
    val message: String = "{scalaee.validation.NullWhen.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The value is present exactly when `property` is present. */
@reflect @Constraint(validatedBy = Array(BothOrNeitherValidator))
final class BothOrNeither(
    val property: String,
    val message: String = "{scalaee.validation.BothOrNeither.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** A rule object with typed code and typed dependencies (5.3). */
@reflect @Constraint(validatedBy = Array(SatisfiesValidator))
final class Satisfies(
    val rule: PropertyRule[?, ?],
    val message: String = "{scalaee.validation.Satisfies.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

// ---------------------------------------------------------------------------------------------------------------------
// Container element constraints (6.4): nested annotation instantiations, not constraints themselves

/** The constraints every element of an `Iterable`, an array or a Java `Collection` must meet, every value of a map, and
  * the content of an `Option`; `new Valid()` among them cascades into the elements.
  */
@reflect final class Each(val constraints: Array[StaticAnnotation]) extends StaticAnnotation

/** The constraints every key of a map must meet. */
@reflect final class EachKey(val constraints: Array[StaticAnnotation]) extends StaticAnnotation

/** The constraints every value of a map must meet. */
@reflect final class EachValue(val constraints: Array[StaticAnnotation]) extends StaticAnnotation
