package com.anjunar.scalaee.validation.internal

import com.anjunar.scalaee.validation.LocaleTag
import com.anjunar.scalaee.validation.spi.{MessageCatalog, MessageFragment, ValueFormatter}

import java.util.concurrent.ConcurrentHashMap

/** Message interpolation without EL (ARCHITECTURE.md 8.1, 8.2): `{key}` from the catalogs, then `{name}` from the
  * parameters, then the escapes `\{`, `\}` and `\\`. A pure function of template, parameters, locale and catalogs.
  */
private[validation] final class Interpolator(user: Vector[MessageCatalog], defaultLocale: LocaleTag, formatter: ValueFormatter):

  private val MaxDepth = 10

  /** Per locale: the chain, and the templates with their catalog keys resolved (step 1), which depend on nothing else. */
  private val chains     = new ConcurrentHashMap[String, Vector[LocaleTag]]()
  private val resolved   = new ConcurrentHashMap[String, ConcurrentHashMap[String, String]]()
  private val MaxCached  = 4096 // per locale; a template built from data is resolved every time
  private val MaxLocales = 256  // a request may name any locale: the caches start anew when they hold that many

  /** `de-CH`, `de`, then the default locale's chain, then the root; without the system locale (8.4). */
  def chain(locale: LocaleTag): Vector[LocaleTag] =
    val hit = chains.get(locale.value)
    if hit != null then hit
    else
      val built = (locale.parents ++ defaultLocale.parents :+ LocaleTag.Root).distinct
      if chains.size >= MaxLocales then chains.clear()
      chains.putIfAbsent(locale.value, built)
      built

  private def lookup(catalogs: Seq[MessageCatalog], key: String, locale: LocaleTag): Option[String] =
    val locales = chain(locale)
    locales.iterator.flatMap(l => catalogs.iterator.flatMap(_.message(key, l))).nextOption()

  def interpolate(template: String, parameters: Map[String, Any], locale: LocaleTag, labelKey: Option[String]): String =
    // 1. catalog keys, cached per locale and template; 2. parameters; 3. escapes
    Interpolator.unescape(substitute(resolve(template, locale), parameters, locale, labelKey, Nil))

  /** Step 2: the validator's parameters, the constraint's attributes, the standard ones of the cross-property built-ins.
    * A `MessageFragment` is interpolated in place, steps 1 and 2, but not inside itself (`expanding`, the fragments
    * being interpolated; a list rather than `parameters - name`, which would link the maps' removal on Scala.js).
    */
  private def substitute(s: String, parameters: Map[String, Any], locale: LocaleTag, labelKey: Option[String], expanding: List[String]): String =
    Interpolator.replace(
      s,
      name =>
        parameters.get(name) match
          case Some(f: MessageFragment) =>
            if expanding.contains(name) || expanding.lengthCompare(MaxDepth) >= 0 then None
            else Some(substitute(resolve(f.template, locale), parameters, locale, labelKey, name :: expanding))
          case Some(v) => Some(format(v, locale))
          case None if name == "propertyLabel" =>
            labelKey.flatMap(k => lookup(user :+ BuiltInMessages, k, locale)).orElse(parameters.get("property").map(format(_, locale)))
          case None => None
    )._1

  /** Step 1: the user's catalogs repeatedly, then the built-in catalog; again while anything changed. */
  private def resolve(template: String, locale: LocaleTag): String =
    if template.indexOf('{') < 0 then return template
    var perLocale = resolved.get(locale.value)
    if perLocale == null then
      if resolved.size >= MaxLocales then resolved.clear()
      val fresh = new ConcurrentHashMap[String, String]()
      val other = resolved.putIfAbsent(locale.value, fresh)
      perLocale = if other == null then fresh else other // not read again: another thread may have emptied the cache
    val hit = perLocale.get(template)
    if hit != null then return hit
    var s      = template
    var depth  = 0
    var again  = true
    while again && depth < MaxDepth do
      depth += 1
      val (u, changedUser) = Interpolator.replace(s, k => lookup(user, k, locale))
      if changedUser then s = u
      else
        val (b, changedBuiltIn) = Interpolator.replace(s, k => lookup(Seq(BuiltInMessages), k, locale))
        s = b
        again = changedBuiltIn
    if perLocale.size < MaxCached then perLocale.putIfAbsent(template, s)
    s

  def format(value: Any, locale: LocaleTag): String =
    formatter.format(value, locale).getOrElse(Interpolator.formatDefault(value))

private[validation] object Interpolator:
  def apply(user: Vector[MessageCatalog], defaultLocale: LocaleTag, formatter: ValueFormatter): Interpolator =
    new Interpolator(user, defaultLocale, formatter)

  /** Replaces every unescaped `{token}` for which `f` answers; escapes are kept for step 3. */
  def replace(s: String, f: String => Option[String]): (String, Boolean) =
    if s.indexOf('{') < 0 then return (s, false)
    val b       = new StringBuilder
    var changed = false
    var i       = 0
    while i < s.length do
      val c = s.charAt(i)
      if c == '\\' && i + 1 < s.length then
        b += c; b += s.charAt(i + 1); i += 2
      else if c == '{' then
        val end = s.indexOf('}', i + 1)
        if end < 0 then
          b ++= s.substring(i); i = s.length
        else
          val token = s.substring(i + 1, end)
          f(token) match
            case Some(r) => b ++= r; changed = true
            case None    => b += '{'; b ++= token; b += '}'
          i = end + 1
      else
        b += c; i += 1
    (b.result(), changed)

  def unescape(s: String): String =
    if s.indexOf('\\') < 0 then s
    else
      val b = new StringBuilder
      var i = 0
      while i < s.length do
        val c = s.charAt(i)
        if c == '\\' && i + 1 < s.length && "{}\\".indexOf(s.charAt(i + 1).toInt) >= 0 then
          b += s.charAt(i + 1); i += 2
        else
          b += c; i += 1
      b.result()

  /** Locale-independent formatting, the same on every platform (8.5). */
  def formatDefault(value: Any): String = value match
    case null                      => "null"
    case s: CharSequence           => s.toString
    // First: on Scala.js an Int is a number that Float and Double match too, and an Int a Float holds only
    // approximately must print as the JVM prints it (8.5). A whole Float or Double in Int's range prints as its digits.
    case i: Int                    => Integer.toString(i)
    case f: Float                  => formatFloat(f) // before Double: on Scala.js a number a Float can hold is both
    case d: Double                 => formatDouble(d)
    case b: java.math.BigDecimal   => b.toPlainString
    case b: BigDecimal             => b.bigDecimal.toPlainString
    case Some(x)                   => formatDefault(x)
    case None                      => "None"
    case c: Class[?]               => c.getName
    case a: Array[?]               => validators.Values.elements(a).get.map(formatDefault).mkString(", ")
    case m: scala.collection.Map[?, ?] => m.iterator.map((k, v) => s"${formatDefault(k)}=${formatDefault(v)}").mkString(", ")
    case i: Iterable[?]            => i.iterator.map(formatDefault).mkString(", ")
    case c: java.util.Collection[?] =>
      val it = c.iterator()
      val b  = Vector.newBuilder[String]
      while it.hasNext do b += formatDefault(it.next())
      b.result().mkString(", ")
    case other => String.valueOf(other)

  /** The shortest decimal form, without exponent: `2.0` prints as `2`, `1.0E-7` as `0.0000001`, alike on the JVM and on
    * Scala.js, whose `Double.toString` differ (8.5).
    */
  private def formatDouble(d: Double): String =
    if d.isNaN || d.isInfinite then d.toString
    else if d == 0 then "0"
    else com.anjunar.scalaee.validation.internal.validators.Shortest.double(d).stripTrailingZeros.toPlainString

  /** As `formatDouble`, by the shortest decimal of the `Float`: `0.1f` prints as `0.1`. */
  private def formatFloat(f: Float): String =
    if f.isNaN || f.isInfinite then f.toDouble.toString
    else if f == 0 then "0"
    else com.anjunar.scalaee.validation.internal.validators.Shortest.float(f).stripTrailingZeros.toPlainString
