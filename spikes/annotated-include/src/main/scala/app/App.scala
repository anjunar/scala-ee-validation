package app

import com.anjunar.scalaee.reflection.Reflection
import com.anjunar.scalaee.reflection.annotation.reflect

import scala.annotation.StaticAnnotation

/** A stand-in for a constraint class: its class carries @reflect, as the built-ins do. */
@reflect final class Check extends StaticAnnotation

/** Constraints on properties only: the case of RR-V1 and of the include list (13.3). */
final class Plain(@Check val name: String)

/** A class-level annotation whose class carries @reflect: a root of the Annotated scope. */
@Check final class Marked(val name: String)

object Main:
  def main(args: Array[String]): Unit =
    for n <- Seq("app.Check", "app.Plain", "app.Marked") do
      println(s"$n described=${Reflection.registry.find(n).isDefined}")
