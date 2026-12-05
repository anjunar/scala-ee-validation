package com.anjunar.scalaee.validation.tests

import java.time.*
import java.time.chrono.{HijrahDate, MinguoDate, ThaiBuddhistDate}
import java.time.temporal.ChronoUnit

/** A `CharSequence` that is not a `String`: Hibernate's tests check every text constraint with one (`MyCustomStringImpl`). */
final class Chars(s: String) extends CharSequence:
  def length: Int                                   = s.length
  def charAt(index: Int): Char                      = s.charAt(index)
  def subSequence(start: Int, end: Int): CharSequence = new Chars(s.substring(start, end))
  override def toString: String                     = s

/** Phase V3's vectors (ARCHITECTURE.md 17.1, 17.2, Q-V9): Hibernate Validator 9.1.4.Final's own unit tests of the
  * constraints of `-extras`, `-time`, `@Email` and `@URL`, ported as data (Apache License 2.0; see NOTICE.md), and edge
  * cases of this project's own. Each case names a property of a holder (`V3Holders`; the benchmark module's
  * `HolderV3` declares the same with Hibernate's constraints), the Hibernate test it comes from, and its inputs with the
  * verdict that test expects: `valid`, `invalid`, or `-` where it says nothing about Hibernate's default validator.
  *
  * Every verdict is also compared with Hibernate's own, which the benchmark module writes to `v3-hibernate.txt`: a
  * transcription error then shows as a disagreement between the two (`V3`).
  */
object V3Corpus:

  enum Holder:
    case Extras, Mail, Web, Durations, Past, PastOrPresent, Future, FutureOrPresent, Jvm

  /** A case. `config` names the `TimeConfig` a temporal holder is validated with; empty for the others. */
  final case class Case(holder: Holder, property: String, source: String, inputs: Vector[(Any, String)], config: String = ""):
    def key: String = s"${holder.toString.head.toLower}${holder.toString.tail}.$property" + (if config.isEmpty then "" else s"@$config")

  private def all(verdict: String, xs: Any*): Vector[(Any, String)] = xs.toVector.map(_ -> verdict)
  private def v(xs: Any*): Vector[(Any, String)]                    = all("valid", xs*)
  private def x(xs: Any*): Vector[(Any, String)]                    = all("invalid", xs*)
  private def n(xs: Any*): Vector[(Any, String)]                    = all("-", xs*)

  private val HV = "hibernate-validator 9.1.4.Final engine/src/test/java/org/hibernate/validator/test/internal/constraintvalidators/"

  // -------------------------------------------------------------------------------------------------------------------
  // -extras: hv/LuhnCheckValidatorTest, Mod10CheckValidatorTest, Mod11CheckValidatorTest, CreditCardNumberValidatorTest,
  // EAN13Test, EAN8Test, ISBNValidatorTest (NormalizedValidatorTest: V3Platform, JVM only)

  private def extras(property: String, test: String, inputs: Vector[(Any, String)]) =
    Case(Holder.Extras, property, HV + "hv/" + test, inputs)

  private val isbn10Valid = Vector(
    "99921-58-10-7", "9971-5-0210-0", "960-425-059-0", "80-902734-1-6", "0-9752298-0-X", "0-85131-041-9", "0-684-84328-5",
    "1-84356-028-3"
  ) ++ (0 to 99).map(i => f"3-598-215$i%02d-" + Isbn10CheckDigits.charAt(i))

  /** The check digits of `3-598-21500-?` to `3-598-21599-?` in Hibernate's list, in order, ten per group. */
  private lazy val Isbn10CheckDigits =
    "2097531X86" + "X864209753" + "7531X86420" + "42097531X8" + "1X86420975" +
      "97531X8642" + "642097531X" + "31X8642097" + "097531X864" + "8642097531"

  val extrasCases: Vector[Case] = Vector(
    extras("luhn", "LuhnCheckValidatorTest#testFailOnNonNumeric, #testValidMod10, #testInvalidMod10",
      x(new Chars("A79927398713")) ++ v("79927398713") ++ x(new Chars("79927398714"))),
    extras("luhnIgnore", "LuhnCheckValidatorTest#testIgnoreNonNumeric", v(new Chars("A79927398713"))),
    extras("luhnRange", "LuhnCheckValidatorTest#testValidMod10WithGivenRange", v("123-7992739871-3")),
    extras("luhnRangeCheckDigit", "LuhnCheckValidatorTest#testValidMod10WithGivenRangeAndCheckDigitIndex", v("123-7992739871-3-456")),
    extras("mod10", "Mod10CheckValidatorTest#testFailOnNonNumeric, #testValidMod10, #testInvalidMod10",
      x(new Chars("A79927398712")) ++ v("79927398712") ++ x(new Chars("79927398713"))),
    extras("mod10Ignore", "Mod10CheckValidatorTest#testIgnoreNonNumeric, #testValidEAN_GTIN_13, #testValidEAN_GTIN_14, #testValidISBN_13",
      v(new Chars("A79927398712"), new Chars("4 007630 00011 6"), new Chars("1 234567 89012 8"), new Chars("0 40 07630 00011 6"),
        new Chars("3 07 12345 00001 0"), new Chars("978-85-61411-03-9"), new Chars("978-1-4302-1957-6"))),
    extras("mod10Range", "Mod10CheckValidatorTest#testValidMod10WithGivenRange", v("xxx-7992739871-x")),
    extras("mod10RangeExplicit", "Mod10CheckValidatorTest#testValidMod10WithGivenRangeAndExplicitCheckDigit", v("xxx-799273987-x1x")),
    extras("mod10RangeCheckDigit", "Mod10CheckValidatorTest#testValidMod10WithGivenRangeAndCheckDigitIndex", v("123-7992739871-2-456")),
    extras("mod10Ean128", "Mod10CheckValidatorTest#testValidEAN_14WithEAN_128", v(new Chars("(01) 1 23 45678 90123 1"))),
    extras("mod10Identcode", "Mod10CheckValidatorTest#testValidIdentcode", v(new Chars("56.310 243.031 3"))),
    extras("mod10Programmatic", "Mod10CheckValidatorTest#testProgrammaticMod11Constraint (Mod10CheckDef)", v("P-79927398712")),
    extras("mod11", "Mod11CheckValidatorTest#testFailOnNonNumeric", x(new Chars("Z54679542616"))),
    extras("mod11Ignore", "Mod11CheckValidatorTest#testIgnoreNonNumeric, #testValidMod11, #testInvalidMod11",
      v(new Chars("Z54679542616"), "23322023583", "378.796.950-01", "331.814.296-43") ++
        x("23322023584", "378.796.950-02", "331.814.296-52")),
    extras("mod11IgnoreCharCheckDigit", "Mod11CheckValidatorTest#testIgnoreNonNumericWithCharCheckDigit", v("123-456-789-X")),
    extras("mod11Chars", "Mod11CheckValidatorTest#testValidMod11CharCheckDigit, #testInvalidMod11CharCheckDigit",
      v("123456Z", "1234575X") ++ x("123458Z", "1234557X")),
    extras("mod11CharsReverse", "Mod11CheckValidatorTest#testValidMod11ReverseOrder, #testInvalidMod11ReverseOrder",
      v("059697873Z", "5754321X") ++ x("378796950Z", "1234557X")),
    extras("mod11Programmatic", "Mod11CheckValidatorTest#testProgrammaticMod11Constraint (Mod11CheckDef)", v("123-456-789-P")),
    extras("creditCard", "CreditCardNumberValidatorTest#testInvalidCreditCardNumber, ...AsCharSequence, #testValidCreditCardNumber, " +
      "...AsCharSequence, ...WithZeroCheckDigit, #testNullValue, #testCharactersAreNotAllowedTest",
      x("1234567890123456", new Chars("1234567890123456")) ++ v("541234567890125", new Chars("541234567890125"), "5105105105105100", null) ++
        x("text not numbers")),
    extras("creditCardNonDigits", "CreditCardNumberValidatorTest#testValidCreditCardNumberWithSpaces, ...WithDashes",
      v("5412 3456 7890 125", "5412-3456-7890-125")),
    extras("ean13", "EAN13Test#testTooShort, #testTooLong, #testCorrectLengthButWrongCheckDigit, #testCorrectEAN, #testProgrammaticConstraint",
      x("12345678910", "123456789101112", "1234567891011") ++ v("4006381333931") ++ x("1234567891011") ++ v("4006381333931")),
    extras("ean8", "EAN8Test#testTooShort, #testTooLong, #testCorrectLengthButWrongCheckDigit, #testCorrectEAN, #testProgrammaticConstraint",
      x("1234567", "123456789", "12345678") ++ v("73513537") ++ x("12345678") ++ v("40123455")),
    extras("isbn10", "ISBNValidatorTest#validISBN10, #invalidISBN10",
      v(null) ++ isbn10Valid.map(_ -> "valid") ++
        x("99921-58-10-8", "9971-5-0210-1", "960-425-059-2", "80-902734-1-8", "0-9752298-0-3", "0-85131-041-X", "0-684-84328-7",
          "1-84356-028-1", "", "978-0-5", "978-0-55555555555555")),
    extras("isbn13", "ISBNValidatorTest#validISBN13, #invalidISBN13, #testProgrammaticDefinition",
      v(null, "978-123-456-789-7", "978-91-983989-1-5", "978-988-785-411-1", "978-1-56619-909-4", "978-1-4028-9462-6",
        "978-0-85131-041-1", "978-0-684-84328-5", "978-1-84356-028-9", "978-0-54560-495-6") ++
        (0 to 99).map(i => f"978-3-598-215$i%02d-" + Isbn13CheckDigits.charAt(i) -> "valid") ++
        x("978-123-456-789-6", "978-91-983989-1-4", "978-988-785-411-2", "978-1-56619-909-1", "978-1-4028-9462-0",
          "978-0-85131-041-5", "978-0-684-84328-1", "978-1-84356-028-1", "978-0-54560-495-4", "", "978-0-54560-4",
          "978-0-55555555555555") ++
        v("978-0-54560-495-6") ++ x("978-0-54560-495-7")),
    extras("isbnAny", "ISBNValidatorTest#testValidISBNAny",
      v(null, "99921-58-10-7", "9971-5-0210-0", "960-425-059-0", "80-902734-1-6", "0-9752298-0-X", "978-123-456-789-7",
        "978-91-983989-1-5", "978-988-785-411-1", "978-1-56619-909-4", "978-1-4028-9462-6", "978-0-85131-041-1") ++
        x("978-0-85131-041-0", "80-902734-1-8", "978-0-85131-0401-0", "80-902734-10-8", "978-0-85", "80-902734-1-877777",
          "978-0-85131-0401-00074", "80-902734-1"))
  )

  /** The check digits of `978-3-598-21500-?` to `978-3-598-21599-?` in Hibernate's list, in order, ten per group. */
  private lazy val Isbn13CheckDigits =
    "1852963074" + "0741852963" + "9630741852" + "8529630741" + "7418529630" +
      "6307418529" + "5296307418" + "4185296307" + "3074185296" + "2963074185"

  // -------------------------------------------------------------------------------------------------------------------
  // @Email: bv/EmailValidatorTest

  private def mail(property: String, test: String, inputs: Vector[(Any, String)]) =
    Case(Holder.Mail, property, HV + "bv/EmailValidatorTest#" + test, inputs)

  /** Hibernate's `stringOfLength`: `n` times `a`. */
  def stringOfLength(n: Int): String = "a" * n

  /** Hibernate's `domainOfLength`: `n` characters, `a` but a dot at every 32nd position that is neither first nor last. */
  def domainOfLength(n: Int): String =
    val b = new StringBuilder
    var i = 0
    while i < n do
      b += (if i % 32 == 0 && i > 0 && i < n - 1 then '.' else 'a')
      i += 1
    b.result()

  val mailCases: Vector[Case] = Vector(
    mail("email", "testNullAndEmptyString", v("", null)),
    mail("email", "testValidEmail", v(
      "emmanuel@hibernate.org", "emmanuel@hibernate", "emma-n_uel@hibernate", "emma+nuel@hibernate.org", "emma=nuel@hibernate.org",
      "emmanuel@[123.12.2.11]", "*@example.net", "fred&barny@example.com", "---@example.com", "foo-bar@example.net",
      "mailbox.sub1.sub2@this-domain", "prettyandsimple@example.com", "very.common@example.com",
      "disposable.style.email.with+symbol@example.com", "other.email-with-dash@example.com", "x@example.com",
      "\"much.more unusual\"@example.com", "\"very.unusual.@.unusual.com\"@example.com",
      "\"very.(),:;<>[]\\\".VERY.\\\"very@\\\\ \\\"very\\\".unusual\"@strange.example.com",
      "\"some \".\" strange \".\" part*:; \"@strange.example.com", "example-indeed@strange-example.com", "admin@mailserver1",
      "#!$%&'*+-/=?^_`{}|~@example.org", "\"()<>[]:,;@\\\"!#$%&'-/=?^_`{}| ~.a\"@example.org", "\" \"@example.org",
      "example@localhost", "example@s.solutions", "user@localserver", "user@tt", "user@[IPv6:2001:DB8::1]",
      "xn--80ahgue5b@xn--p-8sbkgc5ag7bhce.xn--ba-lmcq", "nothing@xn--fken-gra.no"
    )),
    mail("email", "testInValidEmail", x(
      "emmanuel.hibernate.org", "emma nuel@hibernate.org", "emma(nuel@hibernate.org", "emmanuel@", "emma\nnuel@hibernate.org",
      "emma@nuel@hibernate.org", "emma@nuel@.hibernate.org", "Just a string", "string", "me@", "@example.com",
      "me.@example.com", ".me@example.com", "me@example..com", "me\\@example.com", "Abc.example.com", "A@b@c@example.com",
      "a\"b(c)d,e:f;g<h>i[j\\k]l@example.com", "just\"not\"right@example.com", "this is\"not\\allowed@example.com",
      "this\\ still\\\"not\\\\allowed@example.com", "john..doe@example.com", "john.doe@example..com"
    )),
    mail("email", "testAccent", v("Test^Email@example.com")),
    mail("email", "testValidEmailCharSequence", v(new Chars("emmanuel@hibernate.org")) ++ x(new Chars("@example.com"))),
    mail("email", "testMailWithInternationalDomainName", v("myname@östereich.at", "θσερ@εχαμπλε.ψομ") ++ x("θσερ.εχαμπλε.ψομ")),
    mail("email", "testEmailRegExp", v("hardy@hibernate.org")),
    mail("emailNoOrg", "testEmailRegExp (@Email(regexp = \"^((?!\\\\.org).)*$\"), and EmailDef)", x("hardy@hibernate.org", "hardy@hibernate.org")),
    mail("email", "testEmailAddressLength", v("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa@hibernate.org")),
    mail("email", "testEMailWithTrailingAt", x("validation@hibernate.com@", "validation@hibernate.com@@", "validation@hibernate.com@@@")),
    mail("email", "testEmailWithUpTo64CharacterLocalPartIsValid", (1 to 64).map(l => (stringOfLength(l) + "@foo.com") -> "valid").toVector),
    mail("email", "testEmailWith65CharacterLocalPartIsInvalid", x(stringOfLength(65) + "@foo.com")),
    mail("email", "testEmailWithUpTo255CharacterDomainPartIsValid",
      (1 to 251).map(l => ("foo@" + domainOfLength(l) + ".com") -> "valid").toVector),
    mail("email", "testEmailWith63CharactersDomainPartIsValid", v("foo@" + stringOfLength(63) + "." + stringOfLength(63) + ".com")),
    mail("email", "testEmailWith256CharacterDomainPartIsInvalid", x("foo@" + domainOfLength(252) + ".com")),
    // Hibernate calls DomainNameUtil.isValidEmailDomainAddress(stringOfLength(5000) + ".com") directly; here as an address.
    mail("email", "testLongEmail (as the domain of an address)", x("foo@" + stringOfLength(5000) + ".com"))
  )

  // -------------------------------------------------------------------------------------------------------------------
  // @URL: hv/URLValidatorTest. Hibernate's tests run most inputs through its default URLValidator and through
  // RegexpURLValidator, an alternative that only its configuration selects; this project ports the default (4.4). An
  // input that the test checks against RegexpURLValidator alone has `-`: Hibernate's default validator decides it in the
  // golden file.

  private def web(property: String, test: String, inputs: Vector[(Any, String)]) =
    Case(Holder.Web, property, HV + "hv/URLValidatorTest#" + test, inputs)

  val webCases: Vector[Case] = Vector(
    web("url", "valid_urls_pass_validation", v(
      null, "ftp://abc.de", "http://foo.com/blah_blah", "http://foo.com/blah_blah/", "http://foo.com/blah_blah_(wikipedia)",
      "http://foo.com/blah_blah_(wikipedia)_(again)", "http://www.example.com/wpstyle/?p=364",
      "https://www.example.com/foo/?bar=baz&inga=42&quux", "http://✪df.ws/123", "http://userid:password@example.com:8080",
      "http://userid:password@example.com:8080/", "http://userid@example.com", "http://userid@example.com/",
      "http://userid@example.com:8080", "http://userid@example.com:8080/", "http://userid:password@example.com",
      "http://userid:password@example.com/", "http://142.42.1.1/", "http://142.42.1.1:8080/", "http://➡.ws/䨹", "http://⌘.ws",
      "http://⌘.ws/", "http://foo.com/blah_(wikipedia)#cite-1", "http://foo.com/blah_(wikipedia)_blah#cite-1",
      "http://foo.com/unicode_(✪)_in_parens", "http://foo.com/(something)?after=parens", "http://☺.damowmow.com/",
      "http://code.google.com/events/#&product=browser", "http://j.mp", "ftp://foo.bar/baz",
      "http://foo.bar/?q=Test%20URL-encoded%20stuff", "http://مثال.إختبار", "http://例子.测试", "http://उदाहरण.परीक्षा",
      "http://-.~_!$&'()*+,;=:%40:80%2f::::::@example.com", "http://1337.net", "http://a.b-c.de", "http://223.255.255.254",
      "http://[2001:0db8:0a0b:12f0:0000:0000:0000:0001]", "http://xn--80ahgue5b.xn--p-8sbkgc5ag7bhce.xn--ba-lmcq",
      "http://xn--fken-gra.no", "http://a.b--c.de/"
    ) ++ x("http", "ftp//abc.de", "//", "//a", "///", "///a", "foo.com", ":// should fail") ++
      x("rdar://1234", "ftps://foo.bar/", "h://test") ++
      n("http://", "http://.", "http://..", "http://../", "http://?", "http://??", "http://??/", "http://#", "http://##",
        "http://##/", "http://foo.bar?q=Spaces should be encoded", "http:///a", "http:// shouldfail.com",
        "http://foo.bar/foo(bar)baz quux", "http://-error-.invalid/", "http://-a.b.co", "http://a.b-.co", "http://.www.foo.bar/",
        "http://www.foo.bar./", "http://.www.foo.bar./", "http://2001:0db8:0a0b:12f0:0000:0000:0000:0001")),
    web("url", "url_validators_can_handle_character_sequences", x(new Chars("ftp//abc.de")) ++ v(new Chars("ftp://abc.de"))),
    web("urlHttp", "http_protocol_can_be_verified_explicitly", x("ftp://abc.de") ++ v("http://abc.de")),
    web("urlFile", "file_protocol_can_be_verified_explicitly", x("http://abc.de") ++ v("file://Users/foobar/tmp")),
    web("urlPort21", "port_can_be_verified_explicitly", x("ftp://abc.de", "ftp://abc.de:1001") ++ v("ftp://abc.de:21")),
    web("urlHost", "host_can_be_verified_explicitly", x("http://fubar.com/this/is/foobar.html") ++ v("http://foobar.com/this/is/foobar.html")),
    web("urlAll", "protocol_host_and_port_can_be_verified_explicitly",
      x("ftp://www.hibernate.org:80", "http://www.hibernate.com:80", "http://www.hibernate.org:81") ++ v("http://www.hibernate.org:80")),
    web("url", "the_empty_string_is_considered_a_valid_url", v("")),
    web("urlRegexp", "url_matching_can_be_refined_with_additional_regular_expression, explicit_regular_expression_..._programmatic",
      v("http://my.domain.com/index.html", "http://my.domain.com/index.htm") ++
        x("http://my.domain.com/index", "http://my.domain.com/index.asp", "http://my.domain.com/index.HTML")),
    web("urlRegexpCaseInsensitive", "optional_regular_expression_can_be_refined_with_flags, ..._using_programmatic_api",
      v("http://my.domain.com/index.html", "http://my.domain.com/index.htm") ++
        x("http://my.domain.com/index", "http://my.domain.com/index.asp") ++ v("http://my.domain.com/index.HTML")),
    web("url", "url_validator_using_regexp_only_can_be_configured_via_constraint_definition_contributor, ..._via_xml",
      n("http://hibernate.org")),
    web("url", "url_without_authority_component_is_invalid_and_does_not_throw (RegexpURLValidator)", n("http:host.com"))
  )

  // -------------------------------------------------------------------------------------------------------------------
  // -time: hv/time/DurationMinValidatorTest, DurationMaxValidatorTest; bv/time/TemporalValidationToleranceTest

  private def durations(property: String, test: String, inputs: Vector[(Any, String)]) =
    Case(Holder.Durations, property, HV + "hv/time/" + test, inputs)

  val durationCases: Vector[Case] = Vector(
    durations("min100ns", "DurationMinValidatorTest#testIsValid (inclusive)",
      v(null, Duration.ofNanos(1000L), Duration.ofNanos(100L), Duration.ofSeconds(100L)) ++ x(Duration.ofNanos(10L))),
    durations("min100nsExclusive", "DurationMinValidatorTest#testIsValid (exclusive)",
      v(null, Duration.ofNanos(1000L)) ++ x(Duration.ofNanos(100L)) ++ v(Duration.ofSeconds(100L)) ++ x(Duration.ofNanos(10L))),
    durations("min10s", "DurationMinValidatorTest#testWithValidator", v(null, Duration.ofSeconds(11)) ++ x(Duration.ofSeconds(9))),
    durations("minAllExclusive", "DurationMinValidatorTest#testProgrammaticConstraint", x(Duration.ofDays(1)) ++ v(Duration.ofDays(2))),
    durations("max100ns", "DurationMaxValidatorTest#testIsValid (inclusive)",
      v(null, Duration.ofNanos(10L), Duration.ofNanos(100L)) ++ x(Duration.ofNanos(101L), Duration.ofSeconds(100L))),
    durations("max100nsExclusive", "DurationMaxValidatorTest#testIsValid (exclusive)",
      v(null, Duration.ofNanos(10L)) ++ x(Duration.ofNanos(100L), Duration.ofNanos(101L), Duration.ofSeconds(100L))),
    durations("max10s", "DurationMaxValidatorTest#testWithValidator", v(null, Duration.ofSeconds(1)) ++ x(Duration.ofSeconds(11))),
    durations("maxAllExclusive", "DurationMaxValidatorTest#testProgrammaticConstraint", x(Duration.ofDays(2)) ++ v(Duration.ofDays(1)))
  )

  /** The messages of DurationMinValidatorTest#testMessage and DurationMaxValidatorTest#testMessage, in English: the
    * property of `Holder.Durations`, the value, and the message Hibernate's test expects.
    */
  val durationMessages: Vector[(String, Duration, String)] = Vector(
    ("msgMin", Duration.ofDays(2), "must be longer than or equal to 30 days 12 hours 50 minutes"),
    ("msgMinExclusive", Duration.ofDays(2), "must be longer than 30 days 12 hours 50 minutes"),
    ("msgMinZero", Duration.ofDays(-2), "must be longer than or equal to 0"),
    ("msgMinZeroExclusive", Duration.ofDays(-2), "must be longer than 0"),
    ("msgMax", Duration.ofDays(2), "must be shorter than or equal to 1 day 100 nanos"),
    ("msgMaxExclusive", Duration.ofDays(2), "must be shorter than 1 day 100 nanos"),
    ("msgMaxZero", Duration.ofDays(2), "must be shorter than or equal to 0"),
    ("msgMaxZeroExclusive", Duration.ofDays(2), "must be shorter than 0")
  )

  /** The clock of a temporal case: now is `reference`; `tolerance` is Hibernate's temporal validation tolerance. */
  final case class TimeConfig(name: String, reference: ZonedDateTime, tolerance: Duration)

  /** The zone of every reference: Hibernate's tests use the JVM's default zone, which differs between machines. */
  val Zone: ZoneId = ZoneId.of("Europe/Berlin")

  private def at(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int, nanos: Int = 0) = ZonedDateTime.of(y, mo, d, h, mi, s, nanos, Zone)

  val timeConfigs: Vector[TimeConfig] = Vector(
    TimeConfig("future", at(2017, 1, 1, 0, 0, 7), Duration.ZERO),
    TimeConfig("future10s", at(2017, 1, 1, 0, 0, 7), Duration.ofSeconds(10)),
    TimeConfig("futureOrPresent", at(2017, 1, 1, 0, 0, 7), Duration.ZERO),
    TimeConfig("futureOrPresent2y", at(2017, 1, 1, 0, 0, 7), Duration.ofDays(365 * 2)),
    TimeConfig("past", at(2017, 12, 31, 23, 59, 53), Duration.ZERO),
    TimeConfig("past10s", at(2017, 12, 31, 23, 59, 53), Duration.ofSeconds(10)),
    TimeConfig("pastOrPresent", at(2017, 1, 1, 0, 0, 7), Duration.ZERO),
    TimeConfig("pastOrPresent2y", at(2017, 1, 1, 0, 0, 7), Duration.ofDays(365 * 2)),
    TimeConfig("edge", at(2026, 12, 5, 10, 15, 30, 500_000_000), Duration.ZERO)
  )

  def timeConfig(name: String): TimeConfig = timeConfigs.find(_.name == name).get

  /** The fields of Hibernate's `*DummyEntity` built from `dateTime`, but `JapaneseDate`, which scala-java-time does not
    * have (V3Platform adds it on the JVM).
    */
  def entity(dateTime: ZonedDateTime): Vector[(String, Any)] = Vector(
    "hijrahDate"       -> HijrahDate.from(dateTime),
    "instant"          -> dateTime.toInstant,
    "localDate"        -> LocalDate.from(dateTime),
    "localDateTime"    -> dateTime.toLocalDateTime,
    "minguoDate"       -> MinguoDate.from(dateTime),
    "offsetDateTime"   -> dateTime.toOffsetDateTime,
    "thaiBuddhistDate" -> ThaiBuddhistDate.from(dateTime),
    "year"             -> Year.from(dateTime),
    "yearMonth"        -> YearMonth.from(dateTime),
    "zonedDateTime"    -> dateTime
  )

  /** TemporalValidationToleranceTest's four tests: per constraint, the configuration without and with tolerance, the
    * shift of the value from the reference, and the holder.
    */
  val toleranceTests: Vector[(Holder, String, String, ZonedDateTime => ZonedDateTime, String)] = Vector(
    (Holder.Future, "future", "future10s", _.minus(Duration.ofSeconds(5)), "testFutureTolerance"),
    (Holder.FutureOrPresent, "futureOrPresent", "futureOrPresent2y", _.minus(Duration.ofDays(600)), "testFutureOrPresentTolerance"),
    (Holder.Past, "past", "past10s", _.plus(Duration.ofSeconds(5)), "testPastTolerance"),
    (Holder.PastOrPresent, "pastOrPresent", "pastOrPresent2y", _.plus(Duration.ofDays(600)), "testPastOrPresentTolerance")
  )

  /** Each tolerance test as cases: every field of the entity invalid without tolerance and valid with it. */
  def toleranceCases(fields: ZonedDateTime => Vector[(String, Any)]): Vector[Case] =
    for
      (holder, without, withTolerance, shift, test) <- toleranceTests
      (config, verdict)                             <- Vector(without -> "invalid", withTolerance -> "valid")
      (property, value)                             <- fields(shift(timeConfig(config).reference))
    yield Case(holder, property, HV + "bv/time/TemporalValidationToleranceTest#" + test, Vector(value -> verdict), config)

  /** This project's edge cases: per type, now minus the smallest step of the type, now, and now plus it, at the
    * configuration `edge`. The verdicts follow from the constraint; Hibernate's are in the golden file.
    */
  def edgeValues(now: ZonedDateTime): Vector[(String, Vector[Any])] =
    def three[A](f: Long => A): Vector[Any] = Vector(f(-1), f(0), f(1))
    Vector(
      "hijrahDate"       -> three(d => HijrahDate.from(now).plus(d, ChronoUnit.DAYS)),
      "instant"          -> three(d => now.toInstant.plusNanos(d)),
      "localDate"        -> three(d => now.toLocalDate.plusDays(d)),
      "localDateTime"    -> three(d => now.toLocalDateTime.plusNanos(d)),
      "localTime"        -> three(d => now.toLocalTime.plusNanos(d)),
      "minguoDate"       -> three(d => MinguoDate.from(now).plus(d, ChronoUnit.DAYS)),
      "monthDay"         -> three(d => MonthDay.from(now.plusDays(d))),
      "offsetDateTime"   -> three(d => now.toOffsetDateTime.plusNanos(d)),
      "offsetTime"       -> three(d => now.toOffsetDateTime.toOffsetTime.plusNanos(d)),
      "thaiBuddhistDate" -> three(d => ThaiBuddhistDate.from(now).plus(d, ChronoUnit.DAYS)),
      "year"             -> three(d => Year.from(now).plusYears(d)),
      "yearMonth"        -> three(d => YearMonth.from(now).plusMonths(d)),
      "zonedDateTime"    -> three(d => now.plusNanos(d))
    )

  /** The verdicts of before, now and after under each temporal constraint. */
  val edgeVerdicts: Map[Holder, Vector[String]] = Map(
    Holder.Past            -> Vector("valid", "invalid", "invalid"),
    Holder.PastOrPresent   -> Vector("valid", "valid", "invalid"),
    Holder.Future          -> Vector("invalid", "invalid", "valid"),
    Holder.FutureOrPresent -> Vector("invalid", "valid", "valid")
  )

  def edgeCases(values: ZonedDateTime => Vector[(String, Vector[Any])]): Vector[Case] =
    for
      holder            <- Vector(Holder.Past, Holder.PastOrPresent, Holder.Future, Holder.FutureOrPresent)
      (property, three) <- values(timeConfig("edge").reference)
    yield Case(holder, property, "own: before, at and after now", three.zip(edgeVerdicts(holder)), "edge")

  lazy val timeCases: Vector[Case] = toleranceCases(entity) ++ edgeCases(edgeValues)

  /** Every input of `cases` with its identifier `<key> <n>`, where `n` counts the inputs of all cases with that key in
    * order (several of Hibernate's tests feed the same property). Tests' `V3` and the benchmark's `Golden` both use it.
    */
  def numbered(cases: Vector[Case]): Vector[(String, Case, Any, String)] =
    val next = scala.collection.mutable.Map.empty[String, Int]
    for
      c                 <- cases
      (input, expected) <- c.inputs
    yield
      val n = next.getOrElse(c.key, 0)
      next(c.key) = n + 1
      (s"${c.key} $n", c, input, expected)

  /** Every case of the shared sources; `V3Platform.cases` adds those of the JVM. */
  lazy val cases: Vector[Case] = extrasCases ++ mailCases ++ webCases ++ durationCases ++ timeCases
