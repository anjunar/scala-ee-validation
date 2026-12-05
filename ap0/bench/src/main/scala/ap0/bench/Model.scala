package ap0.bench

import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.ConstraintContext

import java.util

// The benchmark's model for X5 (ARCHITECTURE.md 16.2): the probe's booking with three addresses and its two
// cross-property constraints, without the container element constraints that Hibernate cannot read from Scala types.
// ap0.oracle.HBooking is the same model for Hibernate Validator, its cross-property constraints as one class-level
// constraint, as anjunar writes them.

final case class BSeason(name: String, end: Int)

final case class BAddress(@NotBlank street: String, @Size(min = 5, max = 5) zip: String)

object BEndWithinSeason extends PropertyRule[BBooking, Int]:
  private val season = dependency(_.season)
  def isValid(end: Int, in: Snapshot[BBooking], context: ConstraintContext): Boolean =
    val s = in(season)
    s == null || end <= s.end

final case class BBooking(
    @NotBlank name: String,
    @NotBlank @Size(min = 3, max = 8) @Pattern(regexp = "[a-z0-9_]*") login: String,
    @Email email: String,
    @Min(0) start: Int,
    @GreaterThan("start", message = "{app.booking.end-after-start}")
    @Satisfies(BEndWithinSeason, message = "{app.booking.end-in-season}") end: Int,
    season: BSeason,
    @Valid addresses: List[BAddress]
)

object Fixtures:
  private val addresses = List(BAddress("Main St 1", "12345"), BAddress("Side St 2", "23456"), BAddress("Back St 3", "34567"))

  val valid: BBooking = BBooking("Ada", "ada_l", "ada@example.org", 10, 20, BSeason("summer", 30), addresses)

  /** Four violations: name, one zip, end not after start, the e-mail. */
  val invalid: BBooking =
    valid.copy(name = " ", email = "ada@", end = 10, addresses = addresses.updated(1, BAddress("Side St 2", "1")))

  def hv(b: BBooking): ap0.oracle.HBooking =
    val h = new ap0.oracle.HBooking
    h.name = b.name
    h.login = b.login
    h.email = b.email
    h.start = b.start
    h.end = b.end
    h.season = new ap0.oracle.HSeason
    h.season.name = b.season.name
    h.season.end = b.season.end
    h.addresses = new util.ArrayList[ap0.oracle.HAddress]()
    b.addresses.foreach { a =>
      val x = new ap0.oracle.HAddress
      x.street = a.street
      x.zip = a.zip
      h.addresses.add(x)
    }
    h
