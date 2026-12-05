package com.anjunar.scalaee.validation.size

import com.anjunar.scalaee.reflection.{Property, Reflection}

// The baseline of the size measurement (ARCHITECTURE.md 10.3, Q-V15), as in AP0 (16.2): a small form, described by
// Reflection and printed through it, without validation. size/core is the same form with constraints, validated.

final case class Form(title: String, count: Int)

object Main:
  def main(args: Array[String]): Unit =
    val form = Form(args.headOption.getOrElse(""), args.length)
    println(Reflection.of[Form].properties.map(p => s"${p.name}=${p.asInstanceOf[Property[Form, Any]].get(form)}").mkString(", "))
