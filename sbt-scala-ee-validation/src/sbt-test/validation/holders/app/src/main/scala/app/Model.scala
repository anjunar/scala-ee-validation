package app

import com.anjunar.scalaee.property.{ListProperty, MapProperty, Property, SetProperty}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.ConstraintContext

import java.time.LocalDate

final class Address:
  @NotBlank val city: Property[String] = Property("")

/** A rule on a holder of a LocalDate. Its dependency is typed as the value the rule is handed, a LocalDate. */
object EndAfterStart extends PropertyRule[Booking, LocalDate]:
  private val start = dependency(_.start)
  def isValid(end: LocalDate, in: Snapshot[Booking], context: ConstraintContext): Boolean =
    val from: LocalDate = in(start)
    from == null || !end.isBefore(from)

final class Booking:
  @NotBlank val title: Property[String]                      = Property("")
  @Size(max = 2) val tags: ListProperty[String]              = ListProperty()
  @Valid val addresses: ListProperty[Address]                = ListProperty()
  @Size(max = 3) val roles: SetProperty[String]              = SetProperty()
  @EachValue(Array(new Min(0))) val quotas: MapProperty[String, Int] = MapProperty()
  @Min(1) val guests: Property[Int]                          = Property(1)
  val start: Property[LocalDate]                             = Property(LocalDate.of(2026, 12, 10))
  @Satisfies(EndAfterStart) val end: Property[LocalDate]     = Property(LocalDate.of(2026, 12, 1))
