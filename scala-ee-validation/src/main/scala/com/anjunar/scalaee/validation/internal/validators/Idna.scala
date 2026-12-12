package com.anjunar.scalaee.validation.internal.validators

/** IDNA ToASCII (RFC 3490) with Punycode (RFC 3492), as `java.net.IDN.toASCII(s)` with no flags, which Scala.js lacks
  * (ARCHITECTURE.md 4.4): one implementation on every platform, so that they agree.
  *
  * Nameprep (RFC 3491) is followed in part. It removes the characters of table B.1, lower-cases where table B.2 folds,
  * rejects the prohibited characters of tables C.1.2 to C.9 and checks the bidirectional rule of RFC 3454 section 6.
  * What needs Unicode's tables is left out: B.2's folding beyond `Character.toLowerCase` (`ß` stays `ß` where the JDK
  * writes `ss`), NFKC (a full-width `ｅ` stays full-width), the check against Unicode 3.2's unassigned code points
  * (table A.1), and `LCat` of table D.2, which only the Latin letters stand for here. Prohibited characters that NFKC
  * maps to others (`U+00A0` to a space, `U+0340` to `U+0300`) are not rejected, since the JDK normalises them first.
  * The e-mail check reads only whether the conversion succeeds and how long its result is. The conformance suite
  * compares this with the JDK and lists every difference (V3's `IdnaDeviations`, ARCHITECTURE.md 4.4).
  */
object Idna:
  private val MaxLabelLength = 63

  /** The ASCII form of `domain`, or `None` where `java.net.IDN.toASCII` would throw. As there, a trailing separator
    * stays, as '.', and an empty label before it fails.
    */
  def toAscii(domain: String): Option[String] =
    val labels = splitLabels(domain)
    val out    = new StringBuilder
    var i      = 0
    while i < labels.size do
      label(labels(i)) match
        case Some(l) => out ++= l
        case None    => return None
      if i < labels.size - 1 then out += '.'
      i += 1
    if domain.nonEmpty && isSeparator(domain.charAt(domain.length - 1)) then out += '.'
    Some(out.result())

  /** The labels between the separators of RFC 3490 3.1; a trailing separator yields no empty last label. */
  private def splitLabels(s: String): Vector[String] =
    val labels = Vector.newBuilder[String]
    var start  = 0
    var i      = 0
    while i < s.length do
      if isSeparator(s.charAt(i)) then
        labels += s.substring(start, i)
        start = i + 1
      i += 1
    if start < s.length then labels += s.substring(start)
    labels.result()

  private def isSeparator(c: Char): Boolean = c == '.' || c == '。' || c == '．' || c == '｡'

  private def isAscii(s: CharSequence): Boolean =
    var i = 0
    while i < s.length do
      if s.charAt(i) >= 0x80 then return false
      i += 1
    true

  /** Characters nameprep maps to nothing (RFC 3454, table B.1). */
  private def mappedToNothing(cp: Int): Boolean =
    cp == 0x00ad || cp == 0x034f || cp == 0x1806 || (cp >= 0x180b && cp <= 0x180d) || (cp >= 0x200b && cp <= 0x200d) ||
      cp == 0x2060 || (cp >= 0xfe00 && cp <= 0xfe0f) || cp == 0xfeff

  /** The code points of `s`, without `String.codePoints`: Scala.js has no `java.util.stream` (17.2). */
  private[validators] def codePoints(s: String): Array[Int] =
    val out = Array.newBuilder[Int]
    var i   = 0
    while i < s.length do
      val cp = s.codePointAt(i)
      out += cp
      i += Character.charCount(cp)
    out.result()

  /** Ranges, as pairs of first and last code point: the prohibited characters of RFC 3491 section 5 (RFC 3454 tables
    * C.1.2, C.2.2, C.3 to C.9) that remain after B.1 and NFKC, so without the spaces NFKC maps to U+0020, `U+0340` and
    * `U+0341`, and the characters B.1 removes. The non-characters of the planes above the first are `isNonCharacter`.
    */
  private val Prohibited: Array[Int] = Array(
    0x0080, 0x009f, 0x06dd, 0x06dd, 0x070f, 0x070f, 0x1680, 0x1680, 0x180e, 0x180e, 0x200e, 0x200f, 0x2028, 0x202e,
    0x2061, 0x2063, 0x206a, 0x206f, 0x2ff0, 0x2ffb, 0xd800, 0xdfff, 0xe000, 0xf8ff, 0xfdd0, 0xfdef, 0xfff9, 0xffff,
    0x1d173, 0x1d17a, 0xe0001, 0xe0001, 0xe0020, 0xe007f, 0xf0000, 0xffffd, 0x100000, 0x10fffd
  )

  /** RFC 3454 table D.1: the characters with bidirectional property R or AL, as ranges. */
  private val RandAL: Array[Int] = Array(
    0x05be, 0x05be, 0x05c0, 0x05c0, 0x05c3, 0x05c3, 0x05d0, 0x05ea, 0x05f0, 0x05f4, 0x061b, 0x061b, 0x061f, 0x061f,
    0x0621, 0x063a, 0x0640, 0x064a, 0x066d, 0x066f, 0x0671, 0x06d5, 0x06dd, 0x06dd, 0x06e5, 0x06e6, 0x06fa, 0x06fe,
    0x0700, 0x070d, 0x0710, 0x0710, 0x0712, 0x072c, 0x0780, 0x07a5, 0x07b1, 0x07b1, 0x200f, 0x200f, 0xfb1d, 0xfb1d,
    0xfb1f, 0xfb28, 0xfb2a, 0xfb36, 0xfb38, 0xfb3c, 0xfb3e, 0xfb3e, 0xfb40, 0xfb41, 0xfb43, 0xfb44, 0xfb46, 0xfbb1,
    0xfbd3, 0xfd3d, 0xfd50, 0xfd8f, 0xfd92, 0xfdc7, 0xfdf0, 0xfdfc, 0xfe70, 0xfe74, 0xfe76, 0xfefc
  )

  private def in(ranges: Array[Int], cp: Int): Boolean =
    var i = 0
    while i < ranges.length do
      if cp < ranges(i) then return false
      if cp <= ranges(i + 1) then return true
      i += 2
    false

  private def isNonCharacter(cp: Int): Boolean = cp > 0xffff && (cp & 0xfffe) == 0xfffe

  /** RFC 3454 table D.2 (`LCat`), approximated by the Latin letters: ASCII and U+00C0 to U+024F but `×` and `÷`. */
  private def isLCat(cp: Int): Boolean =
    (cp >= 'A' && cp <= 'Z') || (cp >= 'a' && cp <= 'z') || (cp >= 0x00c0 && cp <= 0x024f && cp != 0x00d7 && cp != 0x00f7)

  /** Nameprep as far as it is followed here (see above); `None` where a character is prohibited or the bidirectional
    * rule of RFC 3454 section 6 fails: a label with a character of D.1 has none of D.2, and begins and ends with one
    * of D.1. Loops rather than collection operations, which would cost the core's Scala.js bundle more (10.3).
    */
  private def nameprep(l: String): Option[String] =
    val b      = new java.lang.StringBuilder
    var randAL = false
    var lCat   = false
    var first  = 0 // 1 where the first character is of D.1, -1 where it is not, 0 before it
    var last   = false
    var i      = 0
    while i < l.length do
      val cp = l.codePointAt(i)
      i += Character.charCount(cp)
      if !mappedToNothing(cp) then
        val c = Character.toLowerCase(cp)
        if in(Prohibited, c) || isNonCharacter(c) then return None
        val r = in(RandAL, c)
        randAL ||= r
        lCat ||= isLCat(c)
        if first == 0 then first = if r then 1 else -1
        last = r
        b.appendCodePoint(c)
    if randAL && (lCat || first != 1 || !last) then None else Some(b.toString)

  private def label(l: String): Option[String] =
    val dest =
      if isAscii(l) then l
      else
        nameprep(l) match
          case Some(d) => d
          case None    => return None
    if dest.isEmpty then return None
    // Every code point takes at least one character of the result, also of Punycode's, so a label with more of them than
    // a result may have fails as it would below. Punycode's cost is the square of their number, which the sender of an
    // address would choose.
    if Character.codePointCount(dest, 0, dest.length) > MaxLabelLength then return None
    val ascii =
      if isAscii(dest) then Some(dest)
      else if dest.regionMatches(true, 0, "xn--", 0, 4) then None
      else Punycode.encode(dest).map(p => "xn--" + p.toLowerCase)
    ascii.filter(_.length <= MaxLabelLength)

/** Punycode encoding (RFC 3492, 6.3). */
object Punycode:
  private val Base        = 36
  private val TMin        = 1
  private val TMax        = 26
  private val Skew        = 38
  private val Damp        = 700
  private val InitialBias = 72
  private val InitialN    = 128

  private def digit(d: Int): Char = if d < 26 then ('a' + d).toChar else ('0' + d - 26).toChar

  private def adapt(d: Int, numPoints: Int, first: Boolean): Int =
    var delta = if first then d / Damp else d / 2
    delta += delta / numPoints
    var k = 0
    while delta > ((Base - TMin) * TMax) / 2 do
      delta /= Base - TMin
      k += Base
    k + (Base - TMin + 1) * delta / (delta + Skew)

  /** `None` on overflow. */
  def encode(input: String): Option[String] =
    val cps    = Idna.codePoints(input)
    val output = new StringBuilder
    cps.foreach(cp => if cp < 0x80 then output += cp.toChar)
    val b = output.length
    var h = b
    if b > 0 then output += '-'
    var n        = InitialN
    var delta    = 0L
    var bias     = InitialBias
    var overflow = false
    while h < cps.length && !overflow do
      var m = Int.MaxValue
      cps.foreach(cp => if cp >= n && cp < m then m = cp)
      delta += (m - n).toLong * (h + 1)
      n = m
      var i = 0
      while i < cps.length && !overflow do
        val cp = cps(i)
        if cp < n then delta += 1
        if delta > Int.MaxValue then overflow = true
        else if cp == n then
          var q    = delta.toInt
          var k    = Base
          var done = false
          while !done do
            val t = if k <= bias then TMin else if k >= bias + TMax then TMax else k - bias
            if q < t then done = true
            else
              output += digit(t + (q - t) % (Base - t))
              q = (q - t) / (Base - t)
              k += Base
          output += digit(q)
          bias = adapt(delta.toInt, h + 1, h == b)
          delta = 0
          h += 1
        i += 1
      delta += 1
      n += 1
    if overflow then None else Some(output.result())
