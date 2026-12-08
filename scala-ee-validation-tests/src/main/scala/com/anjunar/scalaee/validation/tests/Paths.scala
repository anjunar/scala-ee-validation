package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath, each, eachKey, eachValue}
import com.anjunar.scalaee.reflection.ClassDescriptor
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.{ConstraintContext, PropertyNameProvider}

// ---------------------------------------------------------------------------------------------------------------
// Canonical paths (Q-V21, 1.1): fixtures

/** A rule whose dependency is a canonical path: typed as `dependency(_.season)` is (5.4). */
object EndBySeasonPath extends PropertyRule[PathBooking, Int]:
  private val season = dependency(PropertyPath[PathBooking](_.season))

  def isValid(end: Int, in: Snapshot[PathBooking], context: ConstraintContext): Boolean =
    val s = in(season)
    s == null || end <= s.end

/** A dependency that reaches past its owner, refused when the rule is built (5.3). */
final class TwoStepRule extends PropertyRule[PathBooking, Int]:
  private val seasonEnd = dependency(PropertyPath[PathBooking](_.season.end))
  def isValid(end: Int, in: Snapshot[PathBooking], context: ConstraintContext): Boolean = true

/** A dependency on elements, refused when the rule is built. */
final class ElementRule extends PropertyRule[PathBooking, Int]:
  private val tags = dependency(PropertyPath[PathBooking](_.tags.each))
  def isValid(end: Int, in: Snapshot[PathBooking], context: ConstraintContext): Boolean = true

final case class PathBooking(@Satisfies(EndBySeasonPath) end: Int, season: Season, @Each(Array(new NotBlank())) tags: List[String])

/** The checks of canonical paths: each violation's `propertyPath`, `Violations.at(path)`, rules by path (Q-V21). */
object Paths:
  import Conformance.{check, throws}

  private val v = ValidatorFactory.builder.messages(AppMessages).build().validator

  private def canonical(vs: Violations): Vector[String] = vs.all.map(x => s"${x.path.render} ${x.propertyPath.fold("none")(_.render)}")

  def run(): Unit =
    val b = Booking.valid

    // Every kind of node: a property, a cascade by index, an element, a map key and a map value, an Option looked through.
    val bad = b.copy(
      login = "Ada Lovelace",
      addresses = List(Address("Main St 1", "12345"), Address("", "1")),
      tags = List("jazz", ""),
      quotas = Map("DEU" -> -1),
      home = Some(Address("", "54321"))
    )
    val vs = v.validate(bad)
    check("paths-every-violation-has-one")(vs.nonEmpty && vs.all.forall(_.propertyPath.isDefined), canonical(vs).mkString(" | "))
    check("paths-property")(
      vs.at(Path.of("login")).forall(_.propertyPath.contains(PropertyPath[Booking](_.login))) && vs.at(Path.of("login")).nonEmpty,
      canonical(vs).mkString(" | ")
    )
    check("paths-cascade-index")(
      vs.at(PropertyPath[Booking](_.addresses.each.street)).map(_.path.render) == Vector("addresses[1].street") &&
        vs.at(PropertyPath[Booking](_.addresses.each.zip)).map(_.path.render) == Vector("addresses[1].zip"),
      canonical(vs).mkString(" | ")
    )
    check("paths-element")(vs.at(PropertyPath[Booking](_.tags.each)).map(_.path.render) == Vector("tags[1]"), canonical(vs).mkString(" | "))
    check("paths-map-key-and-value")(
      vs.at(PropertyPath[Booking](_.quotas.eachKey)).map(_.path.render) == Vector("quotas<key>[DEU]") &&
        vs.at(PropertyPath[Booking](_.quotas.eachValue)).map(_.path.render) == Vector("quotas[DEU]"),
      canonical(vs).mkString(" | ")
    )
    check("paths-option")(vs.at(PropertyPath[Booking](_.home.get.street)).map(_.path.render) == Vector("home.street"), canonical(vs).mkString(" | "))
    check("paths-render")(
      vs.at(PropertyPath[Booking](_.addresses.each.zip)).headOption.flatMap(_.propertyPath).map(_.render).contains(
        PropertyPath[Booking](_.addresses.each.zip).render
      ),
      canonical(vs).mkString(" | ")
    )

    // Nested containers: one step per level.
    val grid = v.validate(Tagged(List(List("a", ""), List("")), Array("ok"), Array(1), None))
    check("paths-nested-elements")(
      grid.at(PropertyPath[Tagged](_.grid.each.each)).map(_.path.render).sorted == Vector("grid[0][1]", "grid[1][0]") &&
        grid.all.forall(_.propertyPath.exists(_.steps == Vector(PathStep.Member("grid"), PathStep.Element, PathStep.Element))),
      canonical(grid).mkString(" | ")
    )

    // A name provider renames the path's nodes, not the canonical steps.
    val upper   = new PropertyNameProvider:
      def name(owner: ClassDescriptor[?], property: String): String = property.toUpperCase
    val renamed = ValidatorFactory.builder.messages(AppMessages).names(upper).build().validator.validate(bad)
    check("paths-names-keep-members")(
      renamed.at(Path.of("LOGIN")).nonEmpty && renamed.at(Path.of("LOGIN")).forall(_.propertyPath.contains(PropertyPath[Booking](_.login))) &&
        renamed.at(PropertyPath[Booking](_.addresses.each.zip)).map(_.path.render) == Vector("ADDRESSES[1].ZIP"),
      canonical(renamed).mkString(" | ")
    )

    // The partial entry points: validateValue's root is the type it names.
    val value = v.validateValue[Booking]("start", -1)
    check("paths-validate-value")(value.size == 1 && value.all.head.propertyPath.contains(PropertyPath[Booking](_.start)), canonical(value).mkString(" | "))
    val prop = v.validateProperty(bad, "tags")
    check("paths-validate-property")(
      prop.nonEmpty && prop.at(PropertyPath[Booking](_.tags.each)) == prop.all,
      canonical(prop).mkString(" | ")
    )

    // render keeps it; copy does not; withPropertyPath gives it, outside equality.
    val de = vs.render(LocaleTag("de"))
    check("paths-render-keeps")(de.all.map(_.propertyPath) == vs.all.map(_.propertyPath))
    val first = vs.all.head
    check("paths-copy-has-none")(first.copy().propertyPath.isEmpty && first.copy() == first)
    check("paths-with-property-path")(first.copy().withPropertyPath(PropertyPath[Booking](_.name)).propertyPath.contains(PropertyPath[Booking](_.name)))

    // Rules by path: typed and checked as by the selector; a path that is not one member of the owner is refused.
    check("paths-rule-dependency")(
      v.validate(PathBooking(10, Season("s", 20), Nil)).isEmpty &&
        v.validate(PathBooking(30, Season("s", 20), Nil)).at(PropertyPath[PathBooking](_.end)).size == 1
    )
    throws[IllegalArgumentException]("paths-rule-two-steps", "names no property of its owner")(new TwoStepRule)
    throws[IllegalArgumentException]("paths-rule-elements", "names no property of its owner")(new ElementRule)
