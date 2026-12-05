package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}

import scala.annotation.StaticAnnotation

// The generic fixtures of AP0 (ARCHITECTURE.md 16.2): the probe's Booking and Tagged grown to every feature the
// prototype implements, a cyclic graph, Option semantics, the cross-property built-ins, and declaration errors.

// ---------------------------------------------------------------------------------------------------------------
// Groups (4.5)

/** A group that extends Default: validating it also validates the default constraints. */
trait Publication extends Default
trait Basic
trait Expensive

@reflect @GroupSequence(Array(classOf[Basic], classOf[Expensive])) trait Complete

@reflect @GroupSequence(Array(classOf[CycleB])) trait CycleA
@reflect @GroupSequence(Array(classOf[CycleA])) trait CycleB

// ---------------------------------------------------------------------------------------------------------------
// Composed constraints (4.3)

/** Composed, every failing part reported; its `max` overrides the composing `@Size`'s. */
@reflect @Constraint() @NotBlank @Size(min = 3, max = 20) @Pattern(regexp = "[a-z0-9_]*")
final class Username(
    @OverridesAttribute(classOf[Size], "max") val max: Int = 20,
    val message: String = "{app.Username.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** Composed, reported as one violation with its own message. */
@reflect @Constraint() @ReportAsSingleViolation @Pattern(regexp = "[a-z]+(-[a-z]+)*") @Size(max = 12)
final class Slug(
    val message: String = "{app.Slug.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

// ---------------------------------------------------------------------------------------------------------------
// The booking

trait Named:
  @NotBlank def name: String

final case class Address(@NotBlank street: String, @Size(min = 5, max = 5) zip: String)

final case class Season(name: String, end: Int)

/** A cross-property rule with typed code and a typed dependency (5.3, 5.4). */
object EndWithinSeason extends PropertyRule[Booking, Int]:
  private val season = dependency(_.season)

  def isValid(end: Int, in: Snapshot[Booking], context: ConstraintContext): Boolean =
    val s = in(season)
    if s == null || end <= s.end then true
    else
      context.parameter("seasonEnd", s.end)
      false

final case class Booking(
    name: String,
    @Username(max = 8) login: String,
    @Email email: String,
    @Min(0) start: Int,
    @GreaterThan("start") @Satisfies(EndWithinSeason, message = "{app.booking.end-in-season}") end: Int,
    season: Season,
    @Valid addresses: List[Address],
    @Each(Array(new NotBlank(), new Size(max = 10))) tags: List[String],
    @EachKey(Array(new Size(min = 2, max = 2))) @EachValue(Array(new Min(0))) quotas: Map[String, Int],
    @NotBlank(groups = Array(classOf[Publication])) teaser: String,
    @Valid home: Option[Address],
    @Slug(groups = Array(classOf[Basic])) @Size(max = 5, groups = Array(classOf[Expensive])) slug: String
) extends Named

object Booking:
  val valid: Booking = Booking(
    name = "Ada",
    login = "ada_l",
    email = "ada@example.org",
    start = 10,
    end = 20,
    season = Season("summer", 30),
    addresses = List(Address("Main St 1", "12345")),
    tags = List("jazz"),
    quotas = Map("DE" -> 3),
    teaser = "Live",
    home = Some(Address("Home 2", "54321")),
    slug = "gig"
  )

// ---------------------------------------------------------------------------------------------------------------
// Containers (6.4), cycles (6.3), Option (Q-V5), the cross-property built-ins (5.2)

final case class Tagged(
    @Each(Array(new Each(Array(new NotBlank())))) grid: List[List[String]],
    @Each(Array(new Size(max = 3))) codes: Array[String],
    @Size(min = 1) numbers: Array[Int],
    @Each(Array(new Min(1))) maybe: Option[Int]
)

final case class Node(@NotBlank label: String, @Valid var next: Node = null)

final case class Profile(
    @NotNull nick: Option[String],
    @Size(max = 3, message = "{max} chars, literally \\{max\\}") code: Option[String],
    @NotBlank bio: Option[String]
)

final case class TrackSource(
    kind: String,
    @RequiredWhen("kind", in = Array("url")) @Pattern(regexp = "https://.+") url: String,
    @NullWhen("kind", notIn = Array("file")) file: String,
    @BothOrNeither("targetType") targetId: String,
    targetType: String
)

// ---------------------------------------------------------------------------------------------------------------
// Extensions (6.6) and explicitly registered validators (4.2)

val ReservedWords: ExtensionKey[Set[String]] = ExtensionKey("tests.reserved-words")

@reflect @Constraint(validatedBy = Array(NotReservedValidator))
final class NotReserved(
    val message: String = "{app.NotReserved.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object NotReservedValidator extends ConstraintValidator[NotReserved, String]:
  def isValid(value: String, constraint: NotReserved, context: ConstraintContext): Boolean =
    !context.extension(ReservedWords).contains(value)

/** No validator of its own: one is registered on the factory. */
@reflect @Constraint()
final class Even(
    val message: String = "{app.Even.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object EvenValidator extends ConstraintValidator[Even, Int]:
  def isValid(value: Int, constraint: Even, context: ConstraintContext): Boolean = value % 2 == 0

final case class Handle(@NotReserved value: String, @Even number: Int)

// ---------------------------------------------------------------------------------------------------------------
// Declaration errors: each is reported when the metadata of its class is built, or at the first value (V104)

final case class UnknownDependency(@GreaterThan("nope") a: Int)        // V105
final case class WrongOwner(@Satisfies(EndWithinSeason) end: Int)      // V106
final case class BadSize(@Size(min = 5, max = 1) s: String)            // V109
final case class BadPattern(@Pattern(regexp = "(") s: String)          // V110
final case class SizeOnInt(@Size(max = 1) n: Int)                      // V104

@reflect @Constraint()
final class NoMessage(val groups: Array[Class[?]] = Array()) extends StaticAnnotation
final case class UsesNoMessage(@NoMessage a: String)                   // V101

/** A rule that declares a dependency after it was sealed (5.4). */
object LateRule extends PropertyRule[Late, Int]:
  def isValid(value: Int, in: Snapshot[Late], context: ConstraintContext): Boolean = true
  def declareLate(): Dependency[Late, Int] = dependency(_.a)

final case class Late(@Satisfies(LateRule) a: Int)

// ---------------------------------------------------------------------------------------------------------------
// Inherited members in a class hierarchy of mutable entities (A-V2)

abstract class Entity:
  var id: String = "e-1"
  @NotBlank var createdBy: String = ""

class Article extends Entity:
  @NotBlank var title: String = ""
  @NotBlank var body: String = ""
