package com.anjunar.scalaee.validation.internal.validators

import java.math.BigDecimal as JBigDecimal
import scala.scalajs.js

/** The shortest decimal that rounds to a `Double` or a `Float`, as the JDK's `Double.toString` and `Float.toString`
  * choose it (JDK 19 and later; ARCHITECTURE.md 4.4): of the decimals that round to the value, take the shortest length
  * `m`, then among those of length `max(m, 2)` the one closest to the value, the even significand on a tie.
  *
  * Scala.js prints a number as JavaScript does: a `Float` as the double it is (`0.1f` as `0.10000000149011612`), and a
  * double whose shortest form has one digit without the JDK's second (`5e-324`, not `4.9E-324`). JavaScript's own
  * shortest form is right for a double whose shortest form has two digits or more; the rest is computed here from
  * `toExponential`, which rounds the exact value, with exact comparisons, and without `BigDecimal`'s rounding and
  * division, which would add to the bundle (8.5, 10.3).
  */
private[validation] object Shortest:
  private val Half = new JBigDecimal("0.5")

  def double(d: Double): JBigDecimal =
    if d == 0 || d.isNaN || d.isInfinite then JBigDecimal.valueOf(0L, 1)
    else
      val x = math.abs(d)
      val s = js.Dynamic.global.String(x).asInstanceOf[String]
      val r =
        if significant(s) >= 2 then new JBigDecimal(s)
        else
          val above = Math.nextUp(x)
          val up    = if above.isInfinite then new JBigDecimal(x).add(new JBigDecimal(Math.ulp(x))) else new JBigDecimal(above)
          choose(x, new JBigDecimal(Math.nextDown(x)), up, (java.lang.Double.doubleToLongBits(x) & 1L) == 0L, 2, 2)
      if d < 0 then r.negate else r

  def float(f: Float): JBigDecimal =
    if f == 0 || f.isNaN || f.isInfinite then JBigDecimal.valueOf(0L, 1)
    else
      val x     = math.abs(f)
      val above = Math.nextUp(x)
      val r = choose(
        x.toDouble,
        new JBigDecimal(Math.nextDown(x).toDouble),
        if above.isInfinite then new JBigDecimal(x.toDouble).add(new JBigDecimal(Math.ulp(x).toDouble)) else new JBigDecimal(above.toDouble),
        (java.lang.Float.floatToIntBits(x) & 1) == 0,
        1,
        9
      )
      if f < 0 then r.negate else r

  /** The number of significant digits of a JavaScript number's string form (`"1.25e-7"`, `"100"`, `"0.001"`). */
  private def significant(s: String): Int =
    val mantissa = s.indexOf('e') match
      case -1 => s
      case e  => s.substring(0, e)
    var first = -1
    var last  = -1
    var i     = 0
    while i < mantissa.length do
      val c = mantissa.charAt(i)
      if c >= '1' && c <= '9' then
        if first < 0 then first = i
        last = i
      i += 1
    if first < 0 then 1
    else mantissa.substring(first, last + 1).count(c => c >= '0' && c <= '9')

  /** The JDK's decimal for `x`, whose neighbours are `below` and `above` (above the largest finite value, where it
    * would be infinite, `x` plus its ulp, so that half way is where rounding overflows), searching lengths from `from`
    * to `to`.
    */
  private def choose(x: Double, below: JBigDecimal, above: JBigDecimal, even: Boolean, from: Int, to: Int): JBigDecimal =
    val exact = new JBigDecimal(x)
    val lo    = exact.add(below).multiply(Half)
    val hi    = exact.add(above).multiply(Half)
    def rounds(c: JBigDecimal): Boolean =
      val a = c.compareTo(lo)
      val b = c.compareTo(hi)
      (a > 0 && b < 0) || (even && (a == 0 || b == 0))
    def candidates(p: Int): List[(Long, JBigDecimal)] = neighbours(x, exact, p).filter((_, c) => rounds(c))
    var m = from
    while m < to && candidates(m).isEmpty do m += 1
    candidates(math.max(m, 2)) match
      case List((da, a), (db, b)) =>
        val c = a.subtract(exact).abs.compareTo(b.subtract(exact).abs)
        if c < 0 then a else if c > 0 then b else if (da & 1L) == 0L then a else b
      case List((_, a)) => a
      case _            => new JBigDecimal(js.Dynamic.global.String(x).asInstanceOf[String])

  /** The decimals of `p` digits around `x`: the closest, as `toExponential` rounds the exact value, and the one on the
    * other side of `x`; each with its significand.
    */
  private def neighbours(x: Double, exact: JBigDecimal, p: Int): List[(Long, JBigDecimal)] =
    val s        = x.asInstanceOf[js.Dynamic].toExponential(p - 1).asInstanceOf[String]
    val e        = s.indexOf('e')
    val digits   = s.substring(0, e).replace(".", "").toLong
    val exponent = Integer.parseInt(s.substring(e + 1).replace("+", "")) - (p - 1)
    def decimal(d: Long) = d -> JBigDecimal.valueOf(d, -exponent)
    val closest = decimal(digits)
    val cmp     = closest._2.compareTo(exact)
    if cmp == 0 then List(closest) else List(closest, decimal(if cmp > 0 then digits - 1 else digits + 1))
