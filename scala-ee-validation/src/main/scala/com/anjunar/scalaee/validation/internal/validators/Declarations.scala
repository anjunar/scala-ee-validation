package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.validation.constraints.*

/** V109: the attribute values of the built-ins that cannot be right, checked when the metadata is built
  * (ARCHITECTURE.md 13.6). Patterns that do not compile are V110, checked by their validators' `prepare`.
  */
object Declarations:
  // Checked at every declaration's metadata build, mostly cold: plain conditions, no closures (A-V8).
  private def bounds(name: String, min: Long, max: Long): Option[String] =
    if min < 0 || max < 0 || max < min then Some(s"@$name(min = $min, max = $max): the bounds must be non-negative and min <= max")
    else None

  /** The problem with `a`'s attributes, if any. */
  def check(a: Any): Option[String] = a match
    case c: Size            => bounds("Size", c.min, c.max)
    case c: Length          => bounds("Length", c.min, c.max)
    case c: CodePointLength => bounds("CodePointLength", c.min, c.max)
    case c: Range           => if c.max < c.min then Some(s"@Range(min = ${c.min}, max = ${c.max}): min > max") else None
    case c: Digits =>
      if c.integer < 0 || c.fraction < 0 then Some(s"@Digits(integer = ${c.integer}, fraction = ${c.fraction}): a limit is negative")
      else None
    case c: DecimalMin => if Numbers.parse(c.value).isEmpty then Some(s"@DecimalMin(${c.value}): not a decimal") else None
    case c: DecimalMax => if Numbers.parse(c.value).isEmpty then Some(s"@DecimalMax(${c.value}): not a decimal") else None
    case c: UUID =>
      if c.version.isEmpty || c.version.exists(v => v < 1 || v > 15) then Some(s"@UUID(version = ${c.version.mkString("[", ", ", "]")}): each between 1 and 15")
      else if c.variant.isEmpty || c.variant.exists(v => v < 0 || v > 2) then Some(s"@UUID(variant = ${c.variant.mkString("[", ", ", "]")}): each between 0 and 2")
      else None
    case c: URL => if c.port < -1 then Some(s"@URL(port = ${c.port}): -1 or a port") else None
    case _      => None
