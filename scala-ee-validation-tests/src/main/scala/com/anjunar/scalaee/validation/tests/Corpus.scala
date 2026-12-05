package com.anjunar.scalaee.validation.tests

import java.math.{BigDecimal as JBigDecimal, BigInteger}
import java.util.Arrays

/** The built-ins' edge cases (ARCHITECTURE.md 17.2), as data that every platform shares. A case names a property of a
  * holder class; `BuiltinHolders` declares the property with our constraint, the benchmark module's `HolderS` with
  * Hibernate Validator's, both with the same declared type, since Hibernate picks its validator by that type. The
  * benchmark module writes Hibernate's verdict for every input to `src/main/golden/builtins-hibernate.txt`, which
  * `Builtins` compares with ours on the JVM, on Node.js and in a native image.
  *
  * Inputs are Java values, so that both sides see the same object: an `Int` is a `java.lang.Integer`, a `Double` a
  * `java.lang.Double`, and so on. Phase V3 adds Hibernate's own test vectors (Q-V9).
  */
object Corpus:

  /** The holder classes: what a case's property is declared on. `Es2018` holds the patterns Scala.js compiles only for
    * ECMAScript 2018 and later (10.3), which the suite's Scala.js build does not target: there each of its inputs must
    * fail with V110.
    */
  enum Holder:
    case Basics, Numbers, Texts, Containers, Es2018

  final case class Case(holder: Holder, property: String, inputs: Vector[Any])

  private def dec(s: String): JBigDecimal = new JBigDecimal(s)
  private def int(s: String): BigInteger  = new BigInteger(s)
  private def list(xs: Any*): java.util.List[Any] = Arrays.asList(xs*)
  private def map(xs: (Any, Any)*): java.util.Map[Any, Any] =
    val m = new java.util.LinkedHashMap[Any, Any]()
    xs.foreach((k, v) => m.put(k, v))
    m
  private def array(xs: AnyRef*): Array[AnyRef] = xs.toArray

  private def b(x: Boolean): java.lang.Boolean = java.lang.Boolean.valueOf(x)
  private def i(x: Int): java.lang.Integer     = java.lang.Integer.valueOf(x)
  private def l(x: Long): java.lang.Long       = java.lang.Long.valueOf(x)
  private def d(x: Double): java.lang.Double   = java.lang.Double.valueOf(x)
  private def f(x: Float): java.lang.Float     = java.lang.Float.valueOf(x)
  private def s(x: Short): java.lang.Short     = java.lang.Short.valueOf(x)
  private def by(x: Byte): java.lang.Byte      = java.lang.Byte.valueOf(x)

  private val aroundTen: Vector[Any] = Vector(
    null, i(9), i(10), i(11), l(9), l(10), d(9.99), d(10.0), d(10.000001), d(9.999999999999998), f(9.5f), f(10f),
    s(10), by(9), dec("9.999999999999999999"), dec("10"), dec("10.0000000000000000001"), int("9"), int("10"),
    d(Double.NaN), d(Double.PositiveInfinity), d(Double.NegativeInfinity), f(Float.NaN)
  )

  private val aroundTenAndAHalf: Vector[Any] = Vector(
    null, d(10.5), d(10.4999), d(10.50000001), i(10), i(11), l(10), dec("10.50"), dec("10.49999999999999999999"),
    dec("10.50000000000000000001"), f(10.5f), f(10.4f), int("11"), d(Double.NaN), d(Double.PositiveInfinity),
    d(Double.NegativeInfinity)
  )

  private val signs: Vector[Any] = Vector(
    null, i(1), i(0), i(-1), l(0), d(0.0), d(-0.0), f(0f), f(-0f), d(1e-300), d(-1e-300), d(Double.MinPositiveValue),
    d(Double.NaN), d(Double.PositiveInfinity), d(Double.NegativeInfinity), dec("0.000"), dec("-0.0001"), dec("1E-50"),
    int("0"), int("-1"), s(0), by(-1), dec("1E-400")
  )

  /** For properties declared `Double` or `Float`, which Hibernate validates with its validators for those types. */
  private val doubleSigns: Vector[Any] = Vector(
    d(1.0), d(0.0), d(-0.0), d(Double.NaN), d(Double.PositiveInfinity), d(Double.NegativeInfinity), d(1e-300), d(-1e-300)
  )
  private val floatSigns: Vector[Any] = Vector(f(1f), f(0f), f(-0f), f(Float.NaN), f(Float.NegativeInfinity))

  private val decimalTexts: Vector[Any] = Vector(
    null, "10.5", "10.4", "11", "10.5000", "1e2", "-1e2", "abc", "", " 11", "NaN", "Infinity", "+11", "1_000"
  )

  private val digits: Vector[Any] = Vector(
    null, d(123.45), d(1234.5), d(123.456), d(0.01), d(0.001), i(100), i(1000), d(-123.45), dec("123.450"),
    dec("1.23E2"), dec("1E+3"), dec("0.0010"), d(1e21), d(1.0e-5), d(100.0), f(123.45f), f(0.1f), d(Double.NaN),
    d(Double.PositiveInfinity), l(999), int("1000"), i(0), d(-0.0)
  )

  private val digitTexts: Vector[Any] = Vector(null, "123.45", "123.450", "1234", "abc", "", "-0.01", "1e2", "00123.45", "0.001")

  private val blanks: Vector[Any] = Vector(
    null, "", " ", "\t\n", "\u0000", "\u001f", "\u001c", " ", " ", "　", " ", "​", "\u0085",
    "x", " x "
  )

  private val longLabel = "a" * 63
  private val emails: Vector[Any] = Vector(
    null, "", "a@b", "a@b.c", "a.b@c.d", "a..b@c.d", ".a@b.c", "a.@b.c", "a@b..c", "a@-b.c", "a@b-.c", "a@b.c-",
    "a@localhost", "a b@c.d", "\"a b\"@c.d", "\"a\\\"b\"@c.d", "a@[127.0.0.1]", "a@[IPv6:::1]", "a@[::1]",
    "a@[IPv6:2001:db8::1]", "a@[300.0.0.1]", "a@ex ample.com", "ä@example.com", "a@bücher.de", "a@xn--bcher-kva.de",
    "a@ä.de", s"a@$longLabel.de", s"a@${longLabel}a.de", s"${"a" * 64}@b.c", s"${"a" * 65}@b.c", "a@b.c.", "@b.c",
    "a@@b.c", "a@", "a+tag@b.c", "a!#$%&'*+/=?^_`{|}~-@b.c", "a@123.45.67.89", "a@1.2.3", "a@b_c.d", "a@а.com",
    "a@example.com\n", "a@b.c。de", "A@B.C", "a@b.co.uk", "a@" + ("b." * 125) + "c", "a@" + ("b." * 127) + "c"
  )

  private val urls: Vector[Any] = Vector(
    null, "", "http://example.com", "https://example.com:8080/path?q=1#f", "ftp://ftp.example.com", "file:///tmp/x",
    "file:/tmp/x", "jar:file:/x.jar!/a", "jar:file:/x.jar", "mailto:a@b.c", "jrt:/java.base", "example.com",
    "http//example.com", "htp://example.com", "http://", "http:", "http://exa mple.com", "http://example.com:-1",
    "http://example.com:65536", "http://example.com:99999999999", "http://[::1]:80/", "http://[::1", "http://bücher.de",
    "http://user:pw@host/", "custom://x", "HTTP://EXAMPLE.COM", "http://example.com/a b", "http://a_b.com",
    "urn:isbn:123", "http://example.com/%zz", "http://example.com/ä", "http://example.com:/", "https://:80",
    "http://127.0.0.1/", "//example.com"
  )

  private val uuids: Vector[Any] = Vector(
    null, "", "123e4567-e89b-12d3-a456-426614174000", "123E4567-E89B-12D3-A456-426614174000",
    "00000000-0000-0000-0000-000000000000", "123e4567e89b12d3a456426614174000", "123e4567-e89b-62d3-a456-426614174000",
    "123e4567-e89b-02d3-a456-426614174000", "123e4567-e89b-12d3-c456-426614174000", "123e4567-e89b-12d3-e456-426614174000",
    "123e4567-e89b-12d3-7456-426614174000", "123e4567-e89b-12d3-a456-42661417400", "123e4567-e89b-12d3-a456-4266141740000",
    "g23e4567-e89b-12d3-a456-426614174000", "123e4567-e89b-12d3-a456_426614174000", "ffffffff-ffff-ffff-ffff-ffffffffffff",
    "f47ac10b-58cc-4372-a567-0e02b2c3d479", "123e4567-e89b-12d3-a456-42661417400g", "{123e4567-e89b-12d3-a456-426614174000}",
    " 123e4567-e89b-12d3-a456-426614174000"
  )

  val cases: Vector[Case] = Vector(
    // Basics
    Case(Holder.Basics, "notNull", Vector(null, "", "x")),
    Case(Holder.Basics, "isNull", Vector(null, "", "x")),
    Case(Holder.Basics, "assertTrue", Vector(null, b(true), b(false))),
    Case(Holder.Basics, "assertFalse", Vector(null, b(true), b(false))),
    // Numbers
    Case(Holder.Numbers, "min10", aroundTen),
    Case(Holder.Numbers, "max10", aroundTen),
    Case(Holder.Numbers, "minNegative", Vector(i(-6), i(-5), l(-5), d(-4.5), d(-5.000001), int("-6"), dec("-5.0"), l(Long.MinValue), d(Double.NegativeInfinity))),
    Case(Holder.Numbers, "maxLong", Vector(l(Long.MaxValue), int("9223372036854775808"), d(9.223372036854775807e18), d(9.2233720368547748e18), f(Float.MaxValue), d(Double.PositiveInfinity))),
    Case(Holder.Numbers, "minLong", Vector(l(Long.MinValue), int("-9223372036854775809"), d(-9.223372036854775807e18), d(-9.2233720368547748e18))),
    Case(Holder.Numbers, "maxLarge", Vector(l(16777217L), f(16777216f), f(16777218f), d(16777217.0), d(9007199254740993.0), l(9007199254740993L))),
    Case(Holder.Numbers, "decimalMin", aroundTenAndAHalf),
    Case(Holder.Numbers, "decimalMinExclusive", aroundTenAndAHalf),
    Case(Holder.Numbers, "decimalMax", aroundTenAndAHalf),
    Case(Holder.Numbers, "decimalMaxExclusive", aroundTenAndAHalf),
    Case(Holder.Numbers, "decimalMinTenth", Vector(d(0.1), f(0.1f), d(0.09999999999999999), dec("0.1"), dec("0.09999999999999999999"))),
    Case(Holder.Numbers, "positive", signs),
    Case(Holder.Numbers, "positiveOrZero", signs),
    Case(Holder.Numbers, "negative", signs),
    Case(Holder.Numbers, "negativeOrZero", signs),
    Case(Holder.Numbers, "digits", digits),
    Case(Holder.Numbers, "digitsNone", Vector(i(0), d(0.0), i(1), dec("0.00"), dec("0E+3"), d(0.5))),
    Case(Holder.Numbers, "minDouble", Vector(d(9.99), d(10.0), d(-0.0), d(Double.NaN), d(Double.PositiveInfinity), d(9.999999999999998))),
    Case(Holder.Numbers, "maxDouble", Vector(d(10.0), d(10.000001), d(Double.NaN), d(Double.NegativeInfinity))),
    Case(Holder.Numbers, "minZeroDouble", Vector(d(0.0), d(-0.0), d(-1e-300))),
    Case(Holder.Numbers, "decimalMinDouble", Vector(d(10.5), d(10.4999), d(Double.NaN), d(Double.PositiveInfinity))),
    Case(Holder.Numbers, "positiveDouble", doubleSigns),
    Case(Holder.Numbers, "positiveOrZeroDouble", doubleSigns),
    Case(Holder.Numbers, "negativeDouble", doubleSigns),
    Case(Holder.Numbers, "negativeOrZeroDouble", doubleSigns),
    Case(Holder.Numbers, "positiveOrZeroFloat", floatSigns),
    Case(Holder.Numbers, "digitsDouble", Vector(d(123.45), d(123.456), d(1e21), d(Double.NaN), d(Double.PositiveInfinity))),
    Case(Holder.Numbers, "range", Vector(null, i(0), i(1), i(10), i(11), d(0.5), d(10.5), dec("10.0000001"), l(Long.MaxValue), d(Double.NaN))),
    // Texts
    Case(Holder.Texts, "decimalMinText", decimalTexts),
    Case(Holder.Texts, "decimalMaxText", decimalTexts),
    Case(Holder.Texts, "digitsText", digitTexts),
    Case(Holder.Texts, "size", Vector(null, "", "a", "ab", "abcd", "abcde", "😀", "😀😀😀")),
    Case(Holder.Texts, "notEmpty", Vector(null, "", " ", "a")),
    Case(Holder.Texts, "notBlank", blanks),
    Case(Holder.Texts, "length", Vector(null, "", "a", "ab", "abcd", "abcde", "😀", "😀😀😀")),
    Case(Holder.Texts, "codePointLength", Vector(null, "a", "ab", "😀", "😀😀", "😀" * 4, "😀" * 5, "é", "\ud83d")),
    Case(Holder.Texts, "pattern", Vector(null, "", "abc", "abc1", "abc12", "ABC", "abc\n", "äbc")),
    Case(Holder.Texts, "patternCaseInsensitive", Vector("ABC", "abc", "ÄBC", "äbc")),
    Case(Holder.Texts, "patternUnicodeCase", Vector("ÄÖ", "äö", "ÄX")),
    Case(Holder.Texts, "patternDotAll", Vector("a\nb", "axb", "a\r\nb")),
    Case(Holder.Texts, "patternDot", Vector("a\nb", "axb", "a\rb", "a b", "a\u0085b")),
    Case(Holder.Es2018, "patternMultiline",Vector("x\nab", "ab\nx", "ab")),
    Case(Holder.Texts, "patternComments", Vector("ab", "a b", "a")),
    Case(Holder.Texts, "patternUnixLines", Vector("a\rb", "a\nb")),
    Case(Holder.Texts, "email", emails),
    Case(Holder.Texts, "emailRegexp", Vector("a@example.org", "a@example.com", "a@b", "A@EXAMPLE.ORG")),
    Case(Holder.Texts, "emailRegexpCaseInsensitive", Vector("a@example.org", "A@EXAMPLE.ORG", "a@example.com")),
    Case(Holder.Texts, "url", urls),
    Case(Holder.Texts, "urlProtocol", Vector("https://a.b", "http://a.b", "HTTPS://a.b", "ftp://a.b")),
    Case(Holder.Texts, "urlHost", Vector("http://example.com", "http://www.example.com", "http://EXAMPLE.com", "mailto:a@example.com")),
    Case(Holder.Texts, "urlPort", Vector("http://a.b:8080", "http://a.b", "http://a.b:80", "https://a.b:8080/x")),
    Case(Holder.Texts, "urlRegexp", Vector("http://a.org", "http://a.com", "custom://a.org", "http://a.org/x")),
    Case(Holder.Texts, "uuid", uuids),
    Case(Holder.Texts, "uuidInsensitive", uuids),
    Case(Holder.Texts, "uuidUpper", uuids),
    Case(Holder.Texts, "uuidVersion4", uuids),
    // Containers
    Case(Holder.Containers, "sizeList", Vector(null, list(), list(i(1)), list(i(1), i(2)), list(i(1), i(2), i(3)))),
    Case(Holder.Containers, "sizeMap", Vector(map(), map("a" -> i(1)), map("a" -> i(1), "b" -> i(2)))),
    Case(Holder.Containers, "sizeArray", Vector(array(), array("a"), array("a", "b"))),
    Case(Holder.Containers, "notEmptyList", Vector(null, list(), list(null))),
    Case(Holder.Containers, "notEmptyMap", Vector(map(), map("a" -> null))),
    Case(Holder.Containers, "notEmptyArray", Vector(array(), array(null))),
    Case(
      Holder.Containers,
      "unique",
      Vector(
        null, list(), list(i(1), i(2), i(3)), list(i(1), i(2), i(1)), list(null, null), list("a", "A"), list(i(1), l(1)),
        list(dec("1.0"), dec("1.00")), list(d(0.0), d(-0.0)), list(d(Double.NaN), d(Double.NaN))
      )
    )
  )

  /** A readable form of an input, for the golden file: its class and value, the text escaped. */
  def render(x: Any): String = x match
    case null                    => "null"
    case s: String               => "String " + quote(s)
    case l: java.util.List[?]    => "List" + l.toArray.map(render).mkString("(", ", ", ")")
    case m: java.util.Map[?, ?]  => "Map" + m.entrySet.toArray.map { e =>
        val en = e.asInstanceOf[java.util.Map.Entry[?, ?]]
        s"${render(en.getKey)} -> ${render(en.getValue)}"
      }.mkString("(", ", ", ")")
    case a: Array[?]             => "Array" + a.map(render).mkString("(", ", ", ")")
    case n                       => s"${n.getClass.getSimpleName} $n"

  private def quote(s: String): String =
    s.flatMap {
      case '"'                       => "\\\""
      case '\\'                      => "\\\\"
      case c if c < ' ' || c > '~'   => f"\\u${c.toInt}%04x"
      case c                         => c.toString
    }.mkString("\"", "", "\"")
