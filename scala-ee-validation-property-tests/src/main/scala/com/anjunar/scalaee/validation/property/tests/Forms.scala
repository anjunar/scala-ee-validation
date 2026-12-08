package com.anjunar.scalaee.validation.property.tests

import com.anjunar.scalaee.property.{ListProperty, MapProperty, Property, SetProperty}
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
