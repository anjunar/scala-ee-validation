package com.anjunar.scalaee.validation.constraints

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.{Constraint, PropertyRule}
import com.anjunar.scalaee.validation.internal.validators.*

import scala.annotation.StaticAnnotation

// The built-in constraints of AP0 (ARCHITECTURE.md 16.2): Jakarta's names and attributes (Q-V14), the cross-property
// built-ins of 5.2 and the container element constraints of 6.4.

@reflect @Constraint(validatedBy = Array(NotNullValidator))
final class NotNull(
    val message: String = "{scalaee.validation.NotNull.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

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

@reflect @Constraint(validatedBy = Array(NotBlankValidator))
final class NotBlank(
    val message: String = "{scalaee.validation.NotBlank.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @Constraint(validatedBy = Array(NotEmptyValidator))
final class NotEmpty(
    val message: String = "{scalaee.validation.NotEmpty.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Several validators, chosen by the value's class: the array of stable objects of A-V1. */
@reflect @Constraint(validatedBy = Array(SizeOfCharSequence, SizeOfIterable, SizeOfJavaCollection, SizeOfJavaMap, SizeOfArray))
final class Size(
    val min: Int = 0,
    val max: Int = Int.MaxValue,
    val message: String = "{scalaee.validation.Size.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** The whole value must match `regexp`; the expression is compiled once per declaration (4.2). */
@reflect @Constraint(validatedBy = Array(PatternValidator))
final class Pattern(
    val regexp: String,
    val message: String = "{scalaee.validation.Pattern.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @Constraint(validatedBy = Array(MinValidator))
final class Min(
    val value: Long,
    val message: String = "{scalaee.validation.Min.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @Constraint(validatedBy = Array(MaxValidator))
final class Max(
    val value: Long,
    val message: String = "{scalaee.validation.Max.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Hibernate Validator's algorithm, approximated for AP0; `regexp` narrows it further. */
@reflect @Constraint(validatedBy = Array(EmailValidator))
final class Email(
    val regexp: String = ".*",
    val message: String = "{scalaee.validation.Email.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

// ---------------------------------------------------------------------------------------------------------------
// Cross-property built-ins (5.2): the other property by name, checked when the metadata is built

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

// ---------------------------------------------------------------------------------------------------------------
// Container element constraints (6.4): nested annotation instantiations, not constraints themselves

/** The constraints every element of an `Iterable`, an `Array` or a Java `Collection` must meet, and the content of an
  * `Option`; `new Valid()` among them cascades into the elements.
  */
@reflect final class Each(val constraints: Array[StaticAnnotation]) extends StaticAnnotation

/** The constraints every key of a map must meet. */
@reflect final class EachKey(val constraints: Array[StaticAnnotation]) extends StaticAnnotation

/** The constraints every value of a map must meet. */
@reflect final class EachValue(val constraints: Array[StaticAnnotation]) extends StaticAnnotation
