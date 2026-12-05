package probe.app

import com.anjunar.scalaee.reflection.annotation.reflect
import probe.constraints.*

/** A trait constraint that the implementing case class inherits along the override chain (Refl. 8.7). */
trait Named:
  @NotBlank def name: String

final case class Address(@NotBlank street: String, @Size(min = 5, max = 5) zip: String)

/** Cross-property rule with typed code; its dependency is a macro-checked selector. */
object EndAfterStart extends PropertyRule[Booking, Int]:
  val dependsOn: Seq[String] = Seq(PropertyRef.name[Booking](_.start))
  def isValid(end: Int, booking: Booking): Boolean = end >= booking.start

final case class Booking(
    name: String,
    @Username login: String,
    @Email email: String,
    start: Int,
    @After("start") @Satisfies(EndAfterStart) end: Int,
    @valid addresses: List[Address @valid],
    tags: List[String @NotBlank],
    labels: Map[String @NotBlank, Int],
    @NotBlank(groups = Array(classOf[Strict])) notes: String,
    @valid home: Option[Address]
) extends Named

/** A function as an annotation argument (outside Refl. 8.6). */
final case class Lambda(@SatisfiesFn(x => x != null) value: String)

/** Container element constraints as nested annotations on the property, not as type annotations. */
final case class Tagged(
    @each(Array(new NotBlank(), new Size(max = 3))) tags: List[String],
    @eachKey(Array(new NotBlank())) labels: Map[String, Int]
)

/** For the Annotated scope: a class whose trait carries @reflect. */
final class ZipCheck extends ValidatorMarker

/** For the Annotated scope: only property constraints, no class annotation. */
final case class PlainForm(@NotBlank title: String)

/** For the Annotated scope: a class marked as a discovery root. */
@reflect final case class MarkedForm(@NotBlank title: String)
