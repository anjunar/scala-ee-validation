package com.anjunar.scalaee.validation.time

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.Constraint
import com.anjunar.scalaee.validation.time.internal.*

import scala.annotation.StaticAnnotation

// The temporal constraints (ARCHITECTURE.md 4.4, 10.3): Jakarta's @Past, @PastOrPresent, @Future and @FutureOrPresent
// on java.time types, and Hibernate Validator's @DurationMin and @DurationMax. "Now" comes from the factory's
// ClockProvider, shifted by its temporal validation tolerance (ClockProvider.scala). Their messages are in TimeMessages,
// which a factory registers like an application's catalog: `ValidatorFactory.builder.messages(app, TimeMessages)`.

/** Before now. `Instant`, `LocalDate` and the other `ChronoLocalDate`s (`HijrahDate`, `MinguoDate`, `ThaiBuddhistDate`;
  * `JapaneseDate` on the JVM), `LocalDateTime`, `LocalTime`, `MonthDay`, `OffsetDateTime`, `OffsetTime`, `Year`,
  * `YearMonth`, `ZonedDateTime`, each compared with now in its own type, as Hibernate Validator compares it.
  */
@reflect @Constraint(validatedBy = Array(PastValidator))
final class Past(
    val message: String = "{scalaee.validation.Past.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Before now, or now; types as `@Past`. */
@reflect @Constraint(validatedBy = Array(PastOrPresentValidator))
final class PastOrPresent(
    val message: String = "{scalaee.validation.PastOrPresent.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** After now; types as `@Past`. */
@reflect @Constraint(validatedBy = Array(FutureValidator))
final class Future(
    val message: String = "{scalaee.validation.Future.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** After now, or now; types as `@Past`. */
@reflect @Constraint(validatedBy = Array(FutureOrPresentValidator))
final class FutureOrPresent(
    val message: String = "{scalaee.validation.FutureOrPresent.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** A `java.time.Duration` at least as long as the sum of the attributes, or longer with `inclusive = false`. A sum that
  * a `Duration` cannot hold is V109.
  */
@reflect @Constraint(validatedBy = Array(DurationMinValidator))
final class DurationMin(
    val days: Long = 0L,
    val hours: Long = 0L,
    val minutes: Long = 0L,
    val seconds: Long = 0L,
    val millis: Long = 0L,
    val nanos: Long = 0L,
    val inclusive: Boolean = true,
    val message: String = "{scalaee.validation.DurationMin.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** A `java.time.Duration` at most as long as the sum of the attributes, or shorter with `inclusive = false`. */
@reflect @Constraint(validatedBy = Array(DurationMaxValidator))
final class DurationMax(
    val days: Long = 0L,
    val hours: Long = 0L,
    val minutes: Long = 0L,
    val seconds: Long = 0L,
    val millis: Long = 0L,
    val nanos: Long = 0L,
    val inclusive: Boolean = true,
    val message: String = "{scalaee.validation.DurationMax.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation
