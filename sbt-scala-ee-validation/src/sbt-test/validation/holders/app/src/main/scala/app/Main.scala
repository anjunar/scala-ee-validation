package app

import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.property.PropertyValueAccess

object Main:
  def main(args: Array[String]): Unit =
    val validator = ValidatorFactory.builder.valueAccess(PropertyValueAccess.default).build().validator
    val booking   = Booking()
    booking.tags.addAll(Seq("a", "b", "c"))
    booking.addresses.add(Address())
    booking.quotas.put("x", -1)
    val found    = validator.validate(booking).all.map(v => s"${v.path.render} @${v.constraint.name}").toVector.sorted
    val expected = Vector("addresses[0].city @NotBlank", "end @Satisfies", "quotas[x] @Min", "tags @Size", "title @NotBlank")
    println(found.mkString("found: ", ", ", ""))
    if found != expected then throw new AssertionError(s"expected $expected, found $found")
