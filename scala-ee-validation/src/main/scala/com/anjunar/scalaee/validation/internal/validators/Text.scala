package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.validation.ConstraintDeclarationException
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import java.util.regex.Pattern as JPattern

// The text built-ins (ARCHITECTURE.md 4.4): @Pattern, @Email, @URL and @UUID. The algorithms of @Email, @URL and @UUID
// are Hibernate Validator 9.1.4's (Apache 2.0; org.hibernate.validator.internal.constraintvalidators.AbstractEmailValidator,
// internal.util.DomainNameUtil, hv.URLValidator and hv.UUIDValidator), ported without java.net (Q-V9; see NOTICE.md).

/** Compiles `regexp` with `flags`; a pattern that does not compile, or a flag the platform lacks, is V110. */
private def compile(constraint: String, regexp: String, flags: Array[Pattern.Flag]): JPattern =
  try JPattern.compile(regexp, flags.foldLeft(0)(_ | _.value))
  catch
    case e: IllegalArgumentException => // PatternSyntaxException, or a flag Scala.js does not support
      throw new ConstraintDeclarationException(s"V110: @$constraint(regexp = $regexp) does not compile: ${e.getMessage}")
    case e: UnsupportedOperationException =>
      throw new ConstraintDeclarationException(s"V110: @$constraint(regexp = $regexp) does not compile here: ${e.getMessage}")

/** `regexp` with `flags`, unless it is the default `.*` without flags, which matches everything (Hibernate's rule). */
private def narrowing(constraint: String, regexp: String, flags: Array[Pattern.Flag]): Option[JPattern] =
  if regexp == ".*" && flags.isEmpty then None else Some(compile(constraint, regexp, flags))

object PatternValidator extends PreparingValidator[Pattern, CharSequence, JPattern]:
  def prepare(c: Pattern): JPattern = compile("Pattern", c.regexp, c.flags)
  def check(value: CharSequence, prepared: JPattern, context: ConstraintContext): Boolean = prepared.matcher(value).matches()

/** Hibernate's domain check (DomainNameUtil). Its label pattern is possessive, `c++(?:-++c++)*+`; the greedy form here
  * matches the same strings, since `c` excludes '-', and needs no possessive quantifiers on Scala.js.
  */
object Domains:
  private val MaxDomainLength = 255
  private val Chars           = "[a-z\u0080-￿0-9!#$%&'*+/=?^_`{|}~]"
  private val Label           = s"$Chars+(?:-+$Chars+)*"
  private val Domain          = s"$Label(?:\\.$Label)*"
  private val Ip4             = "[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}"
  private val Ip6 =
    "(?:(?:[0-9a-fA-F]{1,4}:){7,7}[0-9a-fA-F]{1,4}|(?:[0-9a-fA-F]{1,4}:){1,7}:|(?:[0-9a-fA-F]{1,4}:){1,6}:[0-9a-fA-F]{1,4}|" +
      "(?:[0-9a-fA-F]{1,4}:){1,5}(?::[0-9a-fA-F]{1,4}){1,2}|(?:[0-9a-fA-F]{1,4}:){1,4}(?::[0-9a-fA-F]{1,4}){1,3}|" +
      "(?:[0-9a-fA-F]{1,4}:){1,3}(?::[0-9a-fA-F]{1,4}){1,4}|(?:[0-9a-fA-F]{1,4}:){1,2}(?::[0-9a-fA-F]{1,4}){1,5}|" +
      "[0-9a-fA-F]{1,4}:(?:(?::[0-9a-fA-F]{1,4}){1,6})|:(?:(?::[0-9a-fA-F]{1,4}){1,7}|:)|fe80:(?::[0-9a-fA-F]{0,4}){0,4}%[0-9a-zA-Z]{1,}|" +
      "::(?:ffff(:0{1,4}){0,1}:){0,1}(?:(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9])\\.){3,3}(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9])|" +
      "(?:[0-9a-fA-F]{1,4}:){1,4}:(?:(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9])\\.){3,3}(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9]))"
  private val EmailDomain = JPattern.compile(s"$Domain|\\[$Ip4\\]|\\[IPv6:$Ip6\\]", JPattern.CASE_INSENSITIVE)

  def isValidEmailDomain(domain: String): Boolean =
    !domain.endsWith(".") &&
      Idna.toAscii(domain).exists(_.length <= MaxDomainLength) &&
      EmailDomain.matcher(domain).matches()

object EmailValidator extends PreparingValidator[Email, CharSequence, Option[JPattern]]:
  private val MaxLocalPartLength = 64
  private val Atom               = "[a-z0-9!#$%&'*+/=?^_`{|}~\u0080-￿-]"
  private val QuotedAtom         = "(?:[a-z0-9!#$%&'*.(),<>\\[\\]:;  @+/=?^_`{|}~\u0080-￿-]|\\\\\\\\|\\\\\\\")"
  private val LocalPart = JPattern.compile(
    s"(?:$Atom+|\"$QuotedAtom+\")(?:\\.(?:$Atom+|\"$QuotedAtom+\"))*",
    JPattern.CASE_INSENSITIVE
  )

  def prepare(c: Email): Option[JPattern] = narrowing("Email", c.regexp, c.flags)

  def check(value: CharSequence, prepared: Option[JPattern], context: ConstraintContext): Boolean =
    val s = value.toString
    if s.isEmpty then return true
    val at = s.lastIndexOf('@') // the local part may contain a quoted '@'
    if at < 0 then return false
    val local = s.substring(0, at)
    local.length <= MaxLocalPartLength && LocalPart.matcher(local).matches() &&
    Domains.isValidEmailDomain(s.substring(at + 1)) &&
    prepared.forall(_.matcher(s).matches())

/** Hibernate's `URLValidator` reads a value through `new URI(value).toURL()` and compares protocol, host and port. This
  * port parses the same parts itself: an absolute URI with a scheme the JDK has a handler for, only characters a URI
  * may contain, and an authority whose port, if any, is a number.
  */
object URLValidator extends PreparingValidator[URL, CharSequence, URLValidator.Check]:
  /** The protocols of the JDK's built-in URL stream handlers. */
  private val Protocols = Set("http", "https", "ftp", "file", "jar", "mailto", "jrt")
  private val Scheme    = JPattern.compile("[A-Za-z][A-Za-z0-9+.-]*")

  final class Parts(val protocol: String, val host: String, val port: Int)

  /** A declaration, prepared: what the URL must have, and the narrowing pattern. */
  final class Check(val protocol: String, val host: String, val port: Int, val pattern: Option[JPattern])

  def prepare(c: URL): Check = new Check(c.protocol, c.host, c.port, narrowing("URL", c.regexp, c.flags))

  def check(value: CharSequence, c: Check, context: ConstraintContext): Boolean =
    val s = value.toString
    s.isEmpty || (parse(s).exists { p =>
      (c.protocol.isEmpty || p.protocol == c.protocol) && (c.host.isEmpty || p.host == c.host) && (c.port == -1 || p.port == c.port)
    } && c.pattern.forall(_.matcher(s).matches()))

  /** Parses `s` as `new URI(s).toURL()` would accept it; `None` where that throws. */
  def parse(s: String): Option[Parts] =
    if !legal(s) then return None
    val colon = s.indexOf(':')
    if colon <= 0 || !Scheme.matcher(s.substring(0, colon)).matches() then return None
    val protocol = s.substring(0, colon).toLowerCase
    if !Protocols(protocol) then return None
    val rest = s.substring(colon + 1)
    // `URI`: a scheme-specific part is required, and "//" an authority unless a path, query or fragment follows.
    if rest.isEmpty || rest.startsWith("#") || rest == "//" then return None
    if protocol == "jar" && !rest.contains("!/") then return None
    if !rest.startsWith("//") then return Some(new Parts(protocol, "", -1)) // opaque, or a path without authority
    val end       = rest.indexWhere(c => c == '/' || c == '?' || c == '#', 2)
    val authority = rest.substring(2, if end < 0 then rest.length else end)
    val hostPort  = authority.substring(authority.lastIndexOf('@') + 1)
    if hostPort.startsWith("[") then
      val close = hostPort.indexOf(']')
      if close < 0 then return None
      port(hostPort.substring(close + 1)).map(new Parts(protocol, hostPort.substring(0, close + 1), _))
    else
      val c = hostPort.indexOf(':') // the JDK's URLStreamHandler reads the port from the first colon
      if c < 0 then Some(new Parts(protocol, hostPort, -1))
      else port(hostPort.substring(c)).map(new Parts(protocol, hostPort.substring(0, c), _))

  /** As `URL` reads a port: `":8080"` is 8080, `""` and `":"` are -1, then `Integer.parseInt` (a sign allowed, no
    * overflow), and nothing below -1. `URI` takes an authority whose port is not digits as registry-based, and `URL`
    * parses it again, so `":-1"` passes.
    */
  private def port(s: String): Option[Int] =
    if s.isEmpty || s == ":" then Some(-1)
    else if s.charAt(0) != ':' then None
    else
      try Some(Integer.parseInt(s.substring(1))).filter(_ >= -1)
      catch case _: NumberFormatException => None

  /** The characters `java.net.URI` accepts: ASCII letters, digits and URI punctuation, `%` with two hex digits, one `#`,
    * and non-ASCII characters that are neither controls nor spaces.
    */
  private def legal(s: String): Boolean =
    var i      = 0
    var hashes = 0
    while i < s.length do
      val c = s.charAt(i)
      if c == '%' then
        if i + 2 >= s.length || Character.digit(s.charAt(i + 1), 16) < 0 || Character.digit(s.charAt(i + 2), 16) < 0 then return false
        i += 2
      else if c == '#' then
        hashes += 1
        if hashes > 1 then return false
      else if c < 0x80 then
        if !(Character.isLetterOrDigit(c) || "-_.!~*'();/?:@&=+$,[]".indexOf(c) >= 0) then return false
      else if Character.isISOControl(c) || Character.isSpaceChar(c) then return false
      i += 1
    true

/** Hibernate's `UUIDValidator`: 36 characters in groups of 8, 4, 4, 4 and 12 hex digits (`Character.digit`, so other
  * scripts' digits count, as there), letters in the case `letterCase` asks; the nil UUID as `allowNil` says; otherwise
  * the version (the 15th character) and the variant (from the 20th) must be listed.
  */
object UUIDValidator extends ConstraintValidator[UUID, CharSequence]:
  private val GroupLengths = Array(8, 4, 4, 4, 12)

  def isValid(value: CharSequence, c: UUID, context: ConstraintContext): Boolean =
    val length = value.length
    if length == 0 then return c.allowEmpty
    if length != 36 then return false
    var group       = 0
    var groupLength = 0
    var checksum    = 0
    var version     = -1
    var variant     = -1
    var i           = 0
    while i < length do
      val ch = value.charAt(i)
      if ch == '-' then
        group += 1
        groupLength = 0
        if group >= GroupLengths.length then return false
      else
        groupLength += 1
        if groupLength > GroupLengths(group) then return false
        val digit = Character.digit(ch, 16)
        if digit == -1 then return false
        if digit > 9 && !letterCase(ch, c.letterCase) then return false
        checksum += digit
        if i == 14 then version = digit
        if i == 19 then variant = if digit >> 3 == 0 then 0 else if digit >> 2 == 2 then 1 else if digit >> 1 == 6 then 2 else variant
      i += 1
    if checksum == 0 then c.allowNil
    else c.version.contains(version) && c.variant.contains(variant)

  private def letterCase(ch: Char, lc: UUID.LetterCase): Boolean = lc match
    case UUID.LetterCase.LOWER_CASE  => Character.isLowerCase(ch)
    case UUID.LetterCase.UPPER_CASE  => Character.isUpperCase(ch)
    case UUID.LetterCase.INSENSITIVE => true
