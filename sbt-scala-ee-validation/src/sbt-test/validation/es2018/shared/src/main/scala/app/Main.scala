package app

import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*

final case class Login(@Pattern(regexp = "(?<=@)[a-z]+") domain: String)

object Main:
  def main(args: Array[String]): Unit =
    val v = ValidatorFactory.default.validator.validate(Login("x1"))
    println("violations: " + v.all.map(x => x.path.render + ": " + x.message).mkString(" | "))
