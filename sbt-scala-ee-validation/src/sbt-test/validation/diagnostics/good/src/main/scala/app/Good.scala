package app

import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation

// No diagnostic but the summary: constraints, composition, cascading, container elements, a pattern, a cross-property
// constraint.
final case class Address(@NotBlank street: String)
final case class Person(
    @NotBlank @Size(max = 80) name: String,
    @Min(0) age: Int,
    @Valid address: Address,
    @Each(Array(new NotBlank())) tags: List[String],
    @Pattern(regexp = "[a-z]+") login: String,
    start: Int,
    @GreaterThan("start") end: Int,
    @Range(min = 1, max = 9) rank: Long,
    @Valid previous: Option[Address]
)
