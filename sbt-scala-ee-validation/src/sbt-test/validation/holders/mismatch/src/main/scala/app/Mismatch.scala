package app

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.ConstraintContext

// V106: a rule on String values declared on a holder of Int.
object NotACount extends PropertyRule[Counter, String]:
  def isValid(value: String, in: Snapshot[Counter], context: ConstraintContext): Boolean = true

final class Counter:
  @Satisfies(NotACount) val count: Property[Int] = Property(1)
