package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.internal.validators.Shortest
import Conformance.check

/** The shortest decimal of floating point, which `@Digits`, the decimal bounds and messages read (ARCHITECTURE.md 4.4,
  * 8.5), against the JDK's `Double.toString` and `Float.toString`: edge values and random bit patterns from a fixed
  * seed, the same on every platform. The benchmark module writes the JDK's forms to `shortest-jdk.txt`; Scala.js computes
  * its own (`Shortest`), and must agree.
  */
object FloatingPoint:

  val doubles: Vector[Double] =
    val edges = Vector(
      Double.MinPositiveValue, 2 * Double.MinPositiveValue, Double.MaxValue, java.lang.Double.MIN_NORMAL, 0.1, 0.2, 0.3,
      1e23, 1e22, 1e21, 1e-7, 123.45, 9.223372036854776e18, 4.35, 2.0, 100.0, 1.0e10, 5e-324, 1.7976931348623157e308,
      -0.1, 0.1f.toDouble, 123.45f.toDouble, 2.2250738585072014e-308, 9007199254740993.0
    )
    val random = new java.util.Random(20261204L)
    edges ++ Iterator.continually(java.lang.Double.longBitsToDouble(random.nextLong())).filter(d => !d.isNaN && !d.isInfinite).take(1000)

  val floats: Vector[Float] =
    val edges = Vector(
      Float.MinPositiveValue, Float.MaxValue, java.lang.Float.MIN_NORMAL, 0.1f, 0.2f, 123.45f, 1e10f, 16777216f, 3.4e38f,
      1.0e-45f, 1.17549435e-38f, 3.3554432e7f, 8.589973e9f, -0.1f
    )
    val random = new java.util.Random(4122026L)
    edges ++ Iterator.continually(java.lang.Float.intBitsToFloat(random.nextInt())).filter(f => !f.isNaN && !f.isInfinite).take(500)

  /** `double <bits> <decimal>` and `float <bits> <decimal>`, the decimal without trailing zeros. */
  def lines(double: Double => java.math.BigDecimal, float: Float => java.math.BigDecimal): Vector[String] =
    doubles.map(d => s"double ${java.lang.Long.toHexString(java.lang.Double.doubleToLongBits(d))} ${double(d).stripTrailingZeros}") ++
      floats.map(f => s"float ${Integer.toHexString(java.lang.Float.floatToIntBits(f))} ${float(f).stripTrailingZeros}")

  def run(): Unit =
    val golden = ShortestGolden.lines
    val ours   = lines(Shortest.double, Shortest.float)
    val diffs  = ours.zip(golden).filter(_ != _)
    check("shortest-decimal")(
      golden.nonEmpty && golden.size == ours.size && diffs.isEmpty,
      s"golden ${golden.size}, ours ${ours.size}; ${diffs.size} differ: ${diffs.take(5).map((o, g) => s"ours $o, jdk $g").mkString("; ")}"
    )
    // A message parameter that is an Int prints its digits on every platform (8.5), also where a Float holds it only
    // approximately: on Scala.js an Int is a number that Float matches too (XR-UI8 of Scala EE UI).
    val ints    = Vector(0, 40, -7, 16777216, 16777217, 1073741888, 2147483520, Int.MaxValue, Int.MinValue)
    val printed = ints.map(i => com.anjunar.scalaee.validation.internal.Interpolator.formatDefault(i))
    check("format-int-digits")(printed == ints.map(_.toString), printed.mkString(", "))
