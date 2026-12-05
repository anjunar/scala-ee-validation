package probe.constraints

import com.anjunar.scalaee.reflection.annotation.reflect

import scala.annotation.StaticAnnotation

// Stand-ins for the constraint model of docs/ARCHITECTURE.md section 4. Only their shape matters to the probe.

/** Meta-annotation that makes an annotation class a constraint (ARCHITECTURE.md 4.1). */
@reflect final class constraint extends StaticAnnotation

/** Groups are types; `Default` is implied when none is given. */
trait Default
trait Strict

@reflect @constraint final class NotBlank(
    val message: String = "{scalaee.validation.NotBlank}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @constraint final class Size(
    val min: Int = 0,
    val max: Int = Int.MaxValue,
    val message: String = "{scalaee.validation.Size}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

@reflect @constraint final class Email(val message: String = "{scalaee.validation.Email}") extends StaticAnnotation

/** A composed constraint: its meta-annotations NotBlank and Size are its composing constraints. */
@reflect @NotBlank @Size(min = 3, max = 20) @constraint final class Username(
    val message: String = "{probe.Username}"
) extends StaticAnnotation

/** Cross-property constraint, form 1: the other property by name; checked when the metadata is built. */
@reflect @constraint final class After(
    val property: String,
    val orEqual: Boolean = false,
    val message: String = "{scalaee.validation.After}"
) extends StaticAnnotation

/** Cross-property constraint, form 2: a stable rule object with typed code and macro-checked dependencies. */
@reflect @constraint final class Satisfies(val rule: PropertyRule[?, ?], val message: String = "")
    extends StaticAnnotation

/** Cascade marker, the counterpart of @Valid. */
@reflect final class valid extends StaticAnnotation

/** A function as an annotation argument, outside Reflection's argument subset (Refl. 8.6). Deliberately not @reflect:
  * with @reflect the generator would fail the build instead of warning.
  */
final class SatisfiesFn(val f: Any => Boolean) extends StaticAnnotation

/** Container element constraints without type annotations: the constraints every element must meet, as nested
  * annotation instantiations (Refl. 8.6). `eachKey` is the same for map keys.
  */
@reflect final class each(val constraints: Array[StaticAnnotation]) extends StaticAnnotation
@reflect final class eachKey(val constraints: Array[StaticAnnotation]) extends StaticAnnotation

/** A marker trait carrying @reflect: are its implementations roots of reflectionScope := Annotated? */
@reflect trait ValidatorMarker

/** The type of a cross-property rule: `T` is the owning class, `V` the type of the constrained property. */
abstract class PropertyRule[T, V]:
  /** The properties of `T`, besides the constrained one, that the rule reads. */
  def dependsOn: Seq[String]
  def isValid(value: V, owner: T): Boolean
