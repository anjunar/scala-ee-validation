package com.anjunar.scalaee.validation.size

import com.anjunar.scalaee.reflection.{Property, Reflection}
import com.anjunar.scalaee.validation.ValidatorFactory
import com.anjunar.scalaee.validation.constraints.{Min, NotBlank}

// size/base's form with two constraints, validated with the built-in catalog: the difference to size/base is what the
// core adds to an application that already uses Reflection (10.3, Q-V15), measured as AP0 measured it (16.2).

final case class Form(@NotBlank title: String, @Min(1) count: Int)

object Main:
  def main(args: Array[String]): Unit =
    val form = Form(args.headOption.getOrElse(""), args.length)
    println(Reflection.of[Form].properties.map(p => s"${p.name}=${p.asInstanceOf[Property[Form, Any]].get(form)}").mkString(", "))
    println(ValidatorFactory.default.validator.validate(form).lines.mkString("\n"))
