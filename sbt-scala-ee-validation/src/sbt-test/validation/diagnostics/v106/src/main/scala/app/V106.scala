package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// V106: a rule on Booking declared on another class.
final case class Booking(end: Int, season: Int)
object EndWithinSeason extends PropertyRule[Booking, Int]:
  private val season = dependency(_.season)
  def isValid(end: Int, in: Snapshot[Booking], context: ConstraintContext): Boolean = end <= in(season)
final case class WrongOwner(@Satisfies(EndWithinSeason) end: Int)
