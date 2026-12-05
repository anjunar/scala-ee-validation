package com.anjunar.scalaee.validation.time

import com.anjunar.scalaee.validation.ExtensionKey

import java.time.{Clock, Duration, Instant, ZoneId}

/** The clock of the temporal constraints (ARCHITECTURE.md 6.6, 12.4; BV 9.2.5): an extension of the factory, set with
  * `ValidatorFactory.builder.extension(ClockProvider.Key, provider)`. Without one, the system clock in the default zone;
  * on Scala.js without scala-java-time-tzdb, which names no zone but UTC, in the default zone's current offset.
  */
trait ClockProvider:
  def clock: Clock

object ClockProvider:
  /** The system clock in the system's default zone, read at every evaluation (on Scala.js, see above). */
  val System: ClockProvider = new ClockProvider:
    def clock: Clock = internal.SystemClock()

  val Key: ExtensionKey[ClockProvider] = ExtensionKey.withDefault[ClockProvider]("scalaee.validation.time.ClockProvider")(System)

  /** Hibernate Validator's temporal validation tolerance (HV-1493): how far a value may lie on the wrong side of now and
    * still pass. `@Past` and `@PastOrPresent` compare with now plus it, `@Future` and `@FutureOrPresent` with now minus
    * it; its sign does not matter. Zero by default; set with `builder.extension(ClockProvider.ToleranceKey, duration)`.
    */
  val ToleranceKey: ExtensionKey[Duration] =
    ExtensionKey.withDefault[Duration]("scalaee.validation.time.TemporalValidationTolerance")(Duration.ZERO)

  def of(c: Clock): ClockProvider = new ClockProvider:
    val clock: Clock = c

  /** A clock that stands still at `instant`, in `zone`. */
  def fixed(instant: Instant, zone: ZoneId): ClockProvider = of(Clock.fixed(instant, zone))
