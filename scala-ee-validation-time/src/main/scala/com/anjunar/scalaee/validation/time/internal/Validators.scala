package com.anjunar.scalaee.validation.time.internal

import com.anjunar.scalaee.validation.ConstraintDeclarationException
import com.anjunar.scalaee.validation.spi.*
import com.anjunar.scalaee.validation.time.*

import java.time.*
import java.time.chrono.ChronoLocalDate
import java.time.temporal.TemporalAccessor
import scala.annotation.StaticAnnotation

// The validators of -time (ARCHITECTURE.md 4.4). The algorithms are Hibernate Validator 9.1.4's (Apache 2.0;
// org.hibernate.validator.internal.constraintvalidators.bv.time.AbstractJavaTimeValidator with its subclasses, and
// hv.time.DurationMinValidator and DurationMaxValidator), ported (Q-V9; see NOTICE.md).

/** The java.time types of the temporal constraints, and now in each of them. */
private[time] object Temporal:
  /** Hibernate's types: the non-ISO dates through `ChronoLocalDate`, of which Scala.js's scala-java-time has
    * `HijrahDate`, `MinguoDate` and `ThaiBuddhistDate`, and the JVM `JapaneseDate` as well.
    */
  val Classes: Seq[Class[?]] = Seq(
    classOf[Instant], classOf[ChronoLocalDate], classOf[LocalDateTime], classOf[LocalTime], classOf[MonthDay],
    classOf[OffsetDateTime], classOf[OffsetTime], classOf[Year], classOf[YearMonth], classOf[ZonedDateTime]
  )

  def accepts(v: Any): Boolean = v match
    case _: Instant | _: ChronoLocalDate | _: LocalDateTime | _: LocalTime | _: MonthDay => true
    case _: OffsetDateTime | _: OffsetTime | _: Year | _: YearMonth | _: ZonedDateTime    => true
    case _                                                                               => false

  /** The sign of `value` minus now by `clock`, now taken in `value`'s own type, as Hibernate's `getReferenceValue`. */
  def compare(value: Any, clock: Clock): Int = value match
    case v: Instant         => v.compareTo(Instant.now(clock))
    case v: LocalDate       => v.compareTo(LocalDate.now(clock))
    // ChronoLocalDate.compareTo compares the epoch day, then the chronology, which is the same here. scala-java-time's
    // HijrahDate, MinguoDate and ThaiBuddhistDate lack that method on Scala.js (a link error), so the epoch day directly.
    case v: ChronoLocalDate => java.lang.Long.compare(v.toEpochDay, v.getChronology.dateNow(clock).toEpochDay)
    case v: LocalDateTime   => v.compareTo(LocalDateTime.now(clock))
    case v: LocalTime       => v.compareTo(LocalTime.now(clock))
    case v: MonthDay        => v.compareTo(MonthDay.now(clock))
    case v: OffsetDateTime  => v.compareTo(OffsetDateTime.now(clock))
    case v: OffsetTime      => v.compareTo(OffsetTime.now(clock))
    case v: Year            => v.compareTo(Year.now(clock))
    case v: YearMonth       => v.compareTo(YearMonth.now(clock))
    case v: ZonedDateTime   => v.compareTo(ZonedDateTime.now(clock))
    case other              => throw new IllegalArgumentException(s"not a temporal value: ${other.getClass.getName}")

/** `@Past` and its relatives: the value against now, by the factory's clock shifted by the tolerance, forward for the
  * past and backward for the future (Hibernate's `getEffectiveTemporalValidationTolerance`).
  */
abstract class TemporalValidator[A <: StaticAnnotation](future: Boolean, orPresent: Boolean)
    extends ConstraintValidator[A, TemporalAccessor]:
  override def accepts(value: Any): Boolean                  = Temporal.accepts(value)
  override def acceptsDeclared(declared: Class[?]): Boolean  = ConstraintValidator.related(declared, Temporal.Classes*)

  def isValid(value: TemporalAccessor, constraint: A, context: ConstraintContext): Boolean =
    val base      = context.extension(ClockProvider.Key).clock
    val tolerance = context.extension(ClockProvider.ToleranceKey).abs
    val clock     = if tolerance.isZero then base else Clock.offset(base, if future then tolerance.negated else tolerance)
    val r         = Temporal.compare(value, clock)
    if future then (if orPresent then r >= 0 else r > 0) else (if orPresent then r <= 0 else r < 0)

object PastValidator            extends TemporalValidator[Past](future = false, orPresent = false)
object PastOrPresentValidator   extends TemporalValidator[PastOrPresent](future = false, orPresent = true)
object FutureValidator          extends TemporalValidator[Future](future = true, orPresent = false)
object FutureOrPresentValidator extends TemporalValidator[FutureOrPresent](future = true, orPresent = true)

/** A declaration of `@DurationMin` or `@DurationMax`, prepared: the bound, and how a violation reads. Hibernate's message
  * writes the bound with EL; here it is the parameter `{duration}`, a `MessageFragment` of the non-zero attributes with
  * their units from the catalog, `0` when all are zero (8.1, 8.2).
  */
final class DurationBound(val bound: Duration, val inclusive: Boolean, val exclusiveTemplate: String, val duration: MessageFragment)

private[time] object DurationBound:
  private val Units = Seq("days" -> "day", "hours" -> "hour", "minutes" -> "minute", "seconds" -> "second", "millis" -> "milli", "nanos" -> "nano")

  def apply(
      name: String, days: Long, hours: Long, minutes: Long, seconds: Long, millis: Long, nanos: Long,
      inclusive: Boolean, message: String
  ): DurationBound =
    val bound =
      try Duration.ofNanos(nanos).plusMillis(millis).plusSeconds(seconds).plusMinutes(minutes).plusHours(hours).plusDays(days)
      catch
        case e: ArithmeticException =>
          throw new ConstraintDeclarationException(s"V109: @$name(days = $days, hours = $hours, minutes = $minutes, seconds = $seconds, millis = $millis, nanos = $nanos): not a Duration: ${e.getMessage}")
    val values = Seq(days, hours, minutes, seconds, millis, nanos)
    val parts = Units.zip(values).collect {
      case ((plural, singular), v) if v != 0 => s"{$plural} {scalaee.validation.time.${if v == 1 then singular else plural}}"
    }
    // Without `inclusive`, the default message is replaced by its exclusive variant (as @DecimalMin's, 8.1).
    val exclusive = if !inclusive && message == s"{scalaee.validation.$name.message}" then s"{scalaee.validation.$name.exclusive.message}" else null
    new DurationBound(bound, inclusive, exclusive, new MessageFragment(if parts.isEmpty then "0" else parts.mkString(" ")))

  def check(value: Duration, b: DurationBound, min: Boolean, context: ConstraintContext): Boolean =
    val r  = b.bound.compareTo(value)
    val ok = if min then (if b.inclusive then r <= 0 else r < 0) else (if b.inclusive then r >= 0 else r > 0)
    if !ok then
      context.parameter("duration", b.duration)
      if b.exclusiveTemplate != null then context.violation(b.exclusiveTemplate).add()
    ok

object DurationMinValidator extends PreparingValidator[DurationMin, Duration, DurationBound]:
  def prepare(c: DurationMin): DurationBound =
    DurationBound("DurationMin", c.days, c.hours, c.minutes, c.seconds, c.millis, c.nanos, c.inclusive, c.message)
  def check(value: Duration, b: DurationBound, context: ConstraintContext): Boolean = DurationBound.check(value, b, min = true, context)

object DurationMaxValidator extends PreparingValidator[DurationMax, Duration, DurationBound]:
  def prepare(c: DurationMax): DurationBound =
    DurationBound("DurationMax", c.days, c.hours, c.minutes, c.seconds, c.millis, c.nanos, c.inclusive, c.message)
  def check(value: Duration, b: DurationBound, context: ConstraintContext): Boolean = DurationBound.check(value, b, min = false, context)
