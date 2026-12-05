package com.anjunar.scalaee.validation.check

/** What a pattern needs of Scala.js's `java.util.regex` (V111, ARCHITECTURE.md 10.3, 13.6): the rules of Scala.js
  * 1.23's `PatternCompiler`, which translates a Java pattern into an ECMAScript `RegExp` and rejects, at run time, what
  * the module's ECMAScript version cannot express, or what it cannot translate at all.
  *
  * The check runs on the JVM, after `java.util.regex` has compiled the pattern (V110), so a pattern that reaches the
  * gate is valid Java; the gate looks only for what Scala.js treats differently:
  *
  *  - **ECMAScript 2018**: the `MULTILINE` flag or `(?m)`; `UNICODE_CHARACTER_CLASS` or `(?U)`; look-behind (`(?<=`,
  *    `(?<!`); `\b` and `\B` under `UNICODE_CASE`; `\p{…}` and `\P{…}`, except the POSIX classes (`Lower`, `Upper`,
  *    `ASCII`, `Alpha`, `Digit`, `Alnum`, `Punct`, `Graph`, `Print`, `Blank`, `Cntrl`, `XDigit`, `Space`) without
  *    `UNICODE_CHARACTER_CLASS`.
  *  - **ECMAScript 2015**: `UNICODE_CASE` or `(?u)`.
  *  - **Never**: `CANON_EQ`; `\X`, `\b{g}`, `\N{…}`; `\G` anywhere but at the start; Unicode blocks (`\p{InGreek}`,
  *    `blk=`, `block=`); embedded flags anywhere but in one group at the start, and every `(?flags:X)`; the letter
  *    escapes Java does not define but Scala.js rejects instead of ignoring.
  *
  * Versions are years, ECMAScript 5.1 being 2011, as Scala.js's `ESVersion` editions map to them (edition 5 is 5.1,
  * edition 6 is 2015, edition 9 is 2018).
  */
object RegexGate:

  // java.util.regex.Pattern's flags; LITERAL and UNICODE_CHARACTER_CLASS have no `Pattern.Flag` of their own, but the
  // embedded `(?U)` sets the latter.
  final val UnixLines             = 0x01
  final val CaseInsensitive       = 0x02
  final val Comments              = 0x04
  final val Multiline             = 0x08
  final val Literal               = 0x10
  final val Dotall                = 0x20
  final val UnicodeCase           = 0x40
  final val CanonEq               = 0x80
  final val UnicodeCharacterClass = 0x100

  /** The lowest version Scala.js supports at all; what a pattern without any of the features above needs. */
  final val Baseline = 2011

  enum Verdict:
    /** Supported from ECMAScript `es` on; `because` names the features that need more than the baseline. */
    case Supported(es: Int, because: Vector[String])
    /** Not supported by Scala.js at any version. */
    case Unsupported(reason: String)

  /** The name Scala.js gives a version: `ECMAScript 5.1`, `ECMAScript 2018`. */
  def name(es: Int): String = if es <= 2011 then "ECMAScript 5.1" else s"ECMAScript $es"

  private val Posix = Set("Lower", "Upper", "ASCII", "Alpha", "Digit", "Alnum", "Punct", "Graph", "Print", "Blank", "Cntrl", "XDigit", "Space")

  // Letter escapes that Java rejects anyway, or that Scala.js rejects; those Scala.js translates are handled below.
  private val Rejected = "CEFgIiJjKLlMmOoqTUYy".toSet

  private val Leading = "^\\(\\?([idmsuxU]*)(?:-([idmsuxU]*))?\\)".r

  private def flagOf(c: Char): Int = c match
    case 'i' => CaseInsensitive
    case 'd' => UnixLines
    case 'm' => Multiline
    case 's' => Dotall
    case 'u' => UnicodeCase
    case 'x' => Comments
    case 'U' => UnicodeCharacterClass
    case _   => 0

  /** The verdict on `regexp` compiled with `flags` (`java.util.regex.Pattern`'s values). */
  def verdict(regexp: String, flags: Int): Verdict =
    var f    = flags
    var body = regexp
    if (f & Literal) == 0 then
      Leading.findPrefixMatchOf(regexp) match
        case Some(m) =>
          Option(m.group(1)).foreach(_.foreach(c => f |= flagOf(c)))
          Option(m.group(2)).foreach(_.foreach(c => f &= ~flagOf(c)))
          body = regexp.substring(m.end)
        case None => ()
    if (f & UnicodeCharacterClass) != 0 then f |= UnicodeCase
    if (f & CanonEq) != 0 then return Verdict.Unsupported("the flag CANON_EQ")
    var es      = Baseline
    val because = Vector.newBuilder[String]
    def need(version: Int, what: String): Unit =
      if version > Baseline then because += what
      if version > es then es = version
    if (f & Multiline) != 0 then need(2018, "the flag MULTILINE")
    if (f & UnicodeCharacterClass) != 0 then need(2018, "the flag UNICODE_CHARACTER_CLASS")
    if (f & UnicodeCase) != 0 then need(2015, "the flag UNICODE_CASE")
    if (f & Literal) != 0 then return Verdict.Supported(es, because.result().distinct)

    val n        = body.length
    var i        = 0
    var inClass  = 0 // nesting of character classes
    val comments = (f & Comments) != 0
    while i < n do
      val c = body.charAt(i)
      if c == '\\' && i + 1 < n then
        val e = body.charAt(i + 1)
        e match
          case 'Q' =>
            val end = body.indexOf("\\E", i + 2)
            i = if end < 0 then n else end + 2
          case 'p' | 'P' =>
            val (property, next) =
              if i + 2 < n && body.charAt(i + 2) == '{' then
                val close = body.indexOf('}', i + 3)
                if close < 0 then (body.substring(i + 3), n) else (body.substring(i + 3, close), close + 1)
              else if i + 2 < n then (body.substring(i + 2, i + 3), i + 3)
              else ("", n)
            if property.startsWith("In") || property.startsWith("blk=") || property.startsWith("block=") then
              return Verdict.Unsupported(s"the Unicode block \\$e{$property}")
            if !(Posix(property) && (f & UnicodeCharacterClass) == 0) then need(2018, s"the character property \\$e{$property}")
            i = next
          case 'b' | 'B' =>
            if e == 'b' && i + 2 < n && body.charAt(i + 2) == '{' then return Verdict.Unsupported("the boundary \\b{g}")
            if inClass == 0 && (f & (UnicodeCase | UnicodeCharacterClass)) != 0 then
              need(2018, s"the boundary \\$e under UNICODE_CASE")
            i += 2
          case 'X' => return Verdict.Unsupported("the grapheme cluster \\X")
          case 'N' => return Verdict.Unsupported("the named character \\N{…}")
          case 'G' =>
            if i != 0 then return Verdict.Unsupported("\\G anywhere but at the start")
            i += 2
          case 'c' => i += 3 // a control character: \cX
          case x if Rejected(x) => return Verdict.Unsupported(s"the escape \\$x")
          case _ => i += 2
      else if inClass > 0 then
        if c == '[' then inClass += 1
        else if c == ']' then inClass -= 1
        i += 1
      else if c == '[' then
        inClass = 1
        i += 1
        // A `]` or `^]` right after the opening bracket is a literal.
        if i < n && body.charAt(i) == '^' then i += 1
        if i < n && body.charAt(i) == ']' then i += 1
      else if comments && c == '#' then
        val eol = body.indexOf('\n', i)
        i = if eol < 0 then n else eol + 1
      else if c == '(' && i + 1 < n && body.charAt(i + 1) == '?' then
        if body.startsWith("(?<=", i) || body.startsWith("(?<!", i) then
          need(2018, "look-behind")
          i += 4
        else if body.startsWith("(?<", i) then
          val close = body.indexOf('>', i + 3)
          val group = if close < 0 then body.substring(i + 3) else body.substring(i + 3, close)
          if group.isEmpty || !isAsciiLetter(group.charAt(0)) || !group.forall(ch => isAsciiLetter(ch) || (ch >= '0' && ch <= '9')) then
            return Verdict.Unsupported(s"the group name '$group'")
          i = if close < 0 then n else close + 1
        else if i + 2 < n && (flagOf(body.charAt(i + 2)) != 0 || body.charAt(i + 2) == '-') then
          return Verdict.Unsupported("embedded flags anywhere but in one group at the start, or a (?flags:X) group")
        else i += 2
      else i += 1
    Verdict.Supported(es, because.result().distinct)

  private def isAsciiLetter(c: Char): Boolean = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
