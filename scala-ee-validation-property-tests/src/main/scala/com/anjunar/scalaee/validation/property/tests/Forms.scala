package com.anjunar.scalaee.validation.property.tests

import com.anjunar.scalaee.property.{ListProperty, MapProperty, Property, SetProperty}
import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}

import scala.annotation.StaticAnnotation
import scala.collection.mutable

// The forms of V4's suite (ARCHITECTURE.md 9.3): properties as holders of the Property Framework.

/** Counts its evaluations per `key`, and is always valid: what a change re-runs. */
@reflect @Constraint(validatedBy = Array(CountedValidator))
final class Counted(
    val key: String,
    val message: String = "counted",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object CountedValidator extends ConstraintValidator[Counted, Any]:
  val counts: mutable.HashMap[String, Int] = mutable.HashMap.empty
  def reset(): Unit                        = counts.clear()
  def isValid(value: Any, constraint: Counted, context: ConstraintContext): Boolean =
    counts(constraint.key) = counts.getOrElse(constraint.key, 0) + 1
    true

/** The booking form of 9.3, with numbers for dates, so that it runs on Scala.js without a time-zone database. */
final class BookingForm:
  @Counted("start") val start: Property[Int] = Property(1)
  @Counted("end") @GreaterThan("start", orEqual = true) val end: Property[Int] = Property(1)
  @Counted("title") @NotBlank @Size(max = 10) val title: Property[String] = Property("")

final class Address:
  @NotBlank @Size(min = 5, max = 5) val zip: Property[String] = Property("")
  @NotBlank val city: Property[String]                        = Property("x")

final class CustomerForm:
  @NotBlank val name: Property[String] = Property("")
  @Size(max = 3) @Each(Array(new NotBlank(), new Size(max = 5))) val tags: ListProperty[String] = ListProperty()
  @Valid val addresses: ListProperty[Address]           = ListProperty()
  @Valid val billing: Property[Option[Address]]         = Property(None)
  @Size(max = 2) val roles: SetProperty[String]         = SetProperty()
  @EachValue(Array(new Min(0))) val quotas: MapProperty[String, Int] = MapProperty()
  @Min(18) val age: Property[Int]                       = Property(30)
  @GreaterThan("age") val retirement: Property[Int]     = Property(65)

/** Members live validation cannot observe: a plain `var`, and a holder that is not stable. */
final class Unobservable:
  @NotBlank var plain: String = ""
  @NotBlank def computed: Property[String] = Property("")
  @NotBlank val fine: Property[String] = Property("ok")

/** A plain object (no holders) for the value access alone. */
final case class Plain(@NotBlank name: String, @Size(max = 1) items: List[Int])

/** XR-V1 (ARCHITECTURE.md 15.4): constraints declared on a case class's constructor parameters that hold properties,
  * a cross-property constraint among them.
  */
final case class SignupForm(
    @NotBlank name: Property[String],
    @Min(18) age: Property[Int],
    @GreaterThan("age") retirement: Property[Int]
)

/** A-V2: rules on holders. Each dependency is typed as the rule is handed it, the holder's value (an `Int`, not a
  * `Property[Int]`), so the rules need no cast; the rule on a list property checks its elements as a `Vector`.
  */
final class Schedule:
  val start: Property[Int]                                = Property(10)
  @Satisfies(EndNotBeforeStart) val end: Property[Int]    = Property(5)
  val limit: Property[Int]                                = Property(2)
  @Satisfies(WithinLimit) val slots: ListProperty[String] = ListProperty()

object EndNotBeforeStart extends PropertyRule[Schedule, Int]:
  private val start = dependency(_.start)
  def isValid(end: Int, in: Snapshot[Schedule], context: ConstraintContext): Boolean =
    val from: Int = in(start)
    end >= from

object WithinLimit extends PropertyRule[Schedule, Vector[String]]:
  private val limit = dependency(_.limit)
  def isValid(slots: Vector[String], in: Snapshot[Schedule], context: ConstraintContext): Boolean =
    val most: Int = in(limit)
    slots.size <= most

/** A rule whose value type is not what the holder holds: V106 when the metadata is built. */
object NotACount extends PropertyRule[Mismatched, String]:
  def isValid(value: String, in: Snapshot[Mismatched], context: ConstraintContext): Boolean = true

final class Mismatched:
  @Satisfies(NotACount) val count: Property[Int] = Property(1)

/** Q-V21: rules whose dependencies are canonical paths, on holders: typed as by the selector, a holder's value or the
  * `Vector` of a list property's elements.
  */
final class PathSchedule:
  val start: Property[Int]                               = Property(10)
  @Satisfies(EndAfterStartByPath) val end: Property[Int] = Property(5)
  @Satisfies(LimitCoversSlots) val limit: Property[Int]  = Property(2)
  val slots: ListProperty[String]                        = ListProperty()

object EndAfterStartByPath extends PropertyRule[PathSchedule, Int]:
  private val start = dependency(PropertyPath[PathSchedule](_.start))
  def isValid(end: Int, in: Snapshot[PathSchedule], context: ConstraintContext): Boolean =
    val from: Int = in(start)
    end >= from

object LimitCoversSlots extends PropertyRule[PathSchedule, Int]:
  private val slots = dependency(PropertyPath[PathSchedule](_.slots))
  def isValid(limit: Int, in: Snapshot[PathSchedule], context: ConstraintContext): Boolean =
    val all: Vector[String] = in(slots)
    all.size <= limit
