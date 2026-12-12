package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.reflection.Reflection
import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.internal.BuiltInMessages
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator, ConstraintValidatorFactory}

import java.util.concurrent.atomic.AtomicInteger
import scala.annotation.StaticAnnotation

// The checks phase V1 adds to AP0's suite (ARCHITECTURE.md 17.2): the built-ins of 4.4 and 5.2 that AP0 lacked, the
// API of 12.1 to 12.4, the catalog, and a negative test for every exception of 7.3.

// ---------------------------------------------------------------------------------------------------------------------
// Fixtures

/** Every built-in on a property of type `Any`: `validateValue` then checks any candidate against it. */
final case class AllBuiltIns(
    @DecimalMin("1.5") decMin: Any = null,
    @DecimalMin(value = "1.5", inclusive = false) decMinEx: Any = null,
    @DecimalMax("1.5") decMax: Any = null,
    @DecimalMax(value = "1.5", inclusive = false) decMaxEx: Any = null,
    @Positive pos: Any = null,
    @PositiveOrZero posZero: Any = null,
    @Negative neg: Any = null,
    @NegativeOrZero negZero: Any = null,
    @Digits(integer = 3, fraction = 2) digits: Any = null,
    @Min(5) min: Any = null,
    @Max(5) max: Any = null,
    @Range(min = 1, max = 10) range: Any = null,
    @Length(min = 2, max = 4) length: Any = null,
    @CodePointLength(min = 2, max = 3) codePoints: Any = null,
    @Size(min = 1, max = 2) size: Any = null,
    @NotEmpty notEmpty: Any = null,
    @NotBlank notBlank: Any = null,
    @Null mustBeNull: Any = null,
    @AssertTrue yes: Any = null,
    @AssertFalse no: Any = null,
    @Pattern(regexp = "[a-z]+", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) letters: Any = null,
    @Pattern(regexp = "a.b", flags = Array(Pattern.Flag.DOTALL)) dotAll: Any = null,
    @Email email: Any = null,
    @Email(regexp = ".*@example\\.org") orgMail: Any = null,
    @URL url: Any = null,
    @URL(protocol = "https", host = "example.org", port = 443) strictUrl: Any = null,
    @URL(regexp = "https:.*") httpsUrl: Any = null,
    @UUID uuid: Any = null,
    @UUID(allowNil = false, letterCase = UUID.LetterCase.INSENSITIVE, version = Array(4)) uuid4: Any = null,
    @UniqueElements unique: Any = null,
    @UniqueElements(message = "{duplicates} twice") uniqueListed: Any = null,
    @Positive maybe: Option[Int] = None,
    @Each(Array(new Min(0))) scores: Map[String, Int] = Map.empty
)

final case class Password(pw: String, @EqualTo("pw") confirm: String, @NotEqualTo("pw") hint: String)

final case class Window(
    from: Int,
    @GreaterThan("from", orEqual = true) until: Int,
    @LessThan("from") before: Int
)

/** A validator class, instantiated per factory through `validatedByClass` (4.2). */
@reflect @Constraint(validatedByClass = Array(classOf[MultipleOfValidator]))
final class MultipleOf(val n: Int, val message: String = "{app.MultipleOf.message}", val groups: Array[Class[?]] = Array())
    extends StaticAnnotation

final class MultipleOfValidator extends ConstraintValidator[MultipleOf, Int]:
  MultipleOfValidator.made.incrementAndGet()
  def isValid(value: Int, c: MultipleOf, context: ConstraintContext): Boolean = value % c.n == 0

object MultipleOfValidator:
  val made = new AtomicInteger()

final case class Packs(@MultipleOf(6) eggs: Int)

/** Composition cycles (V108). */
@reflect @Constraint() @ComposedB final class ComposedA(val message: String = "a", val groups: Array[Class[?]] = Array())
    extends StaticAnnotation
@reflect @Constraint() @ComposedA final class ComposedB(val message: String = "b", val groups: Array[Class[?]] = Array())
    extends StaticAnnotation
final case class UsesCycle(@ComposedA a: String)

/** `@OverridesAttribute` naming an attribute the composing constraint does not have (V113). */
@reflect @Constraint() @Size(max = 3)
final class BadOverride(
    @OverridesAttribute(classOf[Size], "maximum") val max: Int = 3,
    val message: String = "bad",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation
final case class UsesBadOverride(@BadOverride s: String)

final case class BadLength(@Length(min = 3, max = 1) s: String)        // V109
final case class BadDigits(@Digits(integer = -1, fraction = 0) n: Int) // V109
final case class BadDecimal(@DecimalMin("1,5") n: Int)                 // V109
final case class BadRange(@Range(min = 5, max = 1) n: Int)             // V109
final case class BadUuid(@UUID(version = Array(16)) s: String)          // V109
final case class BadFlags(@Pattern(regexp = "(", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) s: String) // V110

/** Not described: cascading into it is a ValidationException (6.3, 7.3). */
@unreflected final case class Hidden(@NotBlank s: String)

/** V102: a constraint on a class (3.2). */
@NotBlank final case class ClassLevel(s: String)

/** V114: a constraint on a property Reflection describes but cannot read, a context function (Refl. 7.3). */
final class NotReadable:
  @NotBlank def scaled: String ?=> String = summon[String]
final case class Holder(@Valid hidden: Hidden)

final case class Leaf(@NotBlank v: String)
final case class Tree(@Valid leaf: Option[Leaf], @Valid other: Leaf)

// ---------------------------------------------------------------------------------------------------------------------

object More:
  import Conformance.{check, expect, throws}

  private val v  = ValidatorFactory.builder.messages(AppMessages).build().validator
  private val de = v.withLocale(LocaleTag("de"))

  private def ok(property: String, candidates: Any*): Boolean =
    candidates.forall(c => v.validateValue[AllBuiltIns](property, c).isEmpty)
  private def bad(property: String, candidates: Any*): Boolean =
    candidates.forall(c => v.validateValue[AllBuiltIns](property, c).nonEmpty)
  private def messages(vs: Violations): Vector[String] = vs.all.map(_.message)
  private def jmap(entries: (Any, Any)*): java.util.Map[Any, Any] =
    val m = new java.util.HashMap[Any, Any]()
    entries.foreach((k, x) => m.put(k, x))
    m

  def run(): Unit =
    // -----------------------------------------------------------------------------------------------------------------
    // The built-ins AP0 lacked (4.4): semantics on every value class they accept

    check("decimal-min")(
      ok("decMin", 1.5, 2, 2L, BigDecimal("1.50"), new java.math.BigDecimal("1.5"), BigInt(2), "1.5", "2e3", Double.PositiveInfinity, 1.6f) &&
        bad("decMin", 1.4, 1, "1.49", "abc", Double.NegativeInfinity, Double.NaN)
    )
    check("decimal-min-exclusive")(ok("decMinEx", 1.51, "1.6") && bad("decMinEx", 1.5, "1.50", 1))
    check("decimal-max")(ok("decMax", 1.5, 1, -1L, "1.50") && bad("decMax", 1.51, 2, "x", Double.PositiveInfinity))
    check("decimal-max-exclusive")(ok("decMaxEx", 1.49, 1) && bad("decMaxEx", 1.5, "1.5"))
    check("decimal-shortest-form")(ok("decMin", 1.5) && ok("decMax", 1.5)) // 1.5 is exact; 0.1 against "0.1" below
    check("sign")(
      ok("pos", 1, 0.001, BigInt(1), Double.PositiveInfinity) && bad("pos", 0, -1, -0.0, Double.NaN) &&
        ok("posZero", 0, 0.0, 1L) && bad("posZero", -1, -0.5) &&
        ok("neg", -1, -0.001) && bad("neg", 0, 1) &&
        ok("negZero", 0, -3) && bad("negZero", 1, 0.1)
    )
    check("digits")(
      ok("digits", 123, 123.45, "999.99", BigDecimal("1.20"), 0.1, -12.5, 1e2) &&
        bad("digits", 1234, 1.234, "1.234", "abc", new java.math.BigDecimal("1.200"), Double.NaN)
    )
    check("min-max-exact")(ok("min", 5, 5L, 5.0, BigInt(6)) && bad("min", 4, 4.999, Double.NaN) && ok("max", 5, 4.5) && bad("max", 5.000001, 6))
    check("range")(ok("range", 1, 10, 5L) && bad("range", 0, 11))
    check("range-single-violation")(v.validateValue[AllBuiltIns]("range", 0).all.map(_.constraint.name) == Vector("Range"))
    check("length")(ok("length", "ab", "abcd", "😀") && bad("length", "a", "abcde", "😀😀😀"))
    check("code-point-length")(ok("codePoints", "ab", "😀😀") && bad("codePoints", "a", "😀", "abcd"))
    check("size-containers")(
      ok("size", "a", List(1), Set(1, 2), Map(1 -> 2), Array(1), Array("a", "b"), java.util.Arrays.asList(1), jmap(1 -> 2)) &&
        bad("size", "", List(), Array.empty[Int], "abc", Vector(1, 2, 3))
    )
    check("not-empty")(ok("notEmpty", "a", List(0), Array(1)) && bad("notEmpty", "", List(), Array.empty[String], null))
    check("not-blank")(ok("notBlank", "a", " a ", "\u0000", " ") && bad("notBlank", "", " ", "\t\n", " ", "　", " ", null))
    check("null-assert")(ok("mustBeNull", null, None) && bad("mustBeNull", "x") && ok("yes", true) && bad("yes", false) && ok("no", false) && bad("no", true))
    check("pattern-flags")(ok("letters", "abc", "ABC", "aBc") && bad("letters", "ab1", "") && ok("dotAll", "a\nb") && bad("dotAll", "ab"))
    check("email")(
      ok("email", "a@b.c", "a.b+c@example.org", "\"a b\"@example.org", "a@[127.0.0.1]", "a@[IPv6:2001:db8::1]", "anna@bücher.de", "") &&
        bad("email", "a", "a@", "@b.c", "a@b.", "a..b@c.d", "a@b c.d", ("a" * 65) + "@b.c", "a@" + ("b" * 64) + ".de")
    )
    check("email-regexp")(ok("orgMail", "a@example.org") && bad("orgMail", "a@example.com"))
    check("url")(
      ok("url", "http://example.org", "https://example.org:8443/a?b=c#d", "ftp://x", "file:///tmp/a", "mailto:a@b.c", "http://[::1]/", "") &&
        bad("url", "example.org", "http://exa mple.org", "gopher://x", "http://x:port/", "http://x/%zz", "jar:file:/a.jar", "http://x/#a#b")
    )
    check("url-parts")(
      ok("strictUrl", "https://example.org:443/x") && bad("strictUrl", "https://example.org/x", "http://example.org:443/", "https://example.com:443/")
    )
    check("url-regexp")(ok("httpsUrl", "https://x") && bad("httpsUrl", "http://x"))
    check("uuid")(
      ok("uuid", "123e4567-e89b-12d3-a456-426614174000", "00000000-0000-0000-0000-000000000000") &&
        bad("uuid", "123E4567-E89B-12D3-A456-426614174000", "123e4567e89b12d3a456426614174000", "", "123e4567-e89b-62d3-a456-426614174000",
          "123e4567-e89b-12d3-e456-426614174000", "123e4567-e89b-12d3-a456-42661417400g")
    )
    check("uuid-options")(
      ok("uuid4", "123E4567-E89B-42D3-A456-426614174000") && bad("uuid4", "00000000-0000-0000-0000-000000000000", "123e4567-e89b-12d3-a456-426614174000")
    )
    check("unique-elements")(
      ok("unique", List(1, 2), Array("a", "b"), java.util.Arrays.asList(1, 2), Set(1)) && bad("unique", List(1, 1), Array("a", "a"), java.util.Arrays.asList("x", "x"))
    )
    check("unique-elements-duplicates")(messages(v.validateValue[AllBuiltIns]("uniqueListed", List(1, 2, 1, 2))) == Vector("1, 2 twice"))
    check("option-and-new-built-ins")(ok("maybe", None, Some(1)) && bad("maybe", Some(-1)))
    expect("each-on-map-values")(v.validateProperty(AllBuiltIns(scores = Map("a" -> 1, "b" -> -1)), "scores"), "scores[b] @Min")

    // -----------------------------------------------------------------------------------------------------------------
    // What a value may cost (4.4; the security review of 2026-12-12, VA-1 and VA-2): the bounds are far above what the
    // checks take, some milliseconds, and far below what they took when they cost the square of the value's length

    def within(seconds: Int)(body: => Boolean): Boolean =
      val start = System.nanoTime()
      body && (System.nanoTime() - start) / 1000000000L < seconds

    /** `n` characters beyond ASCII, all different, the dearest label for Punycode. */
    def wide(n: Int): String =
      val b = new java.lang.StringBuilder
      (0 until n).foreach(i => b.appendCodePoint(0x20000 + i))
      b.toString
    check("cost-email")(within(2)(bad("email", "a@" + wide(60000), "a@" + wide(60000) + ".de", "a@" + ("ü" * 100000))))
    check("cost-email-labels")( // a label is still refused by the length of its result: 63 characters with "xn--"
      ok("email", "a@" + "ü" * 20 + ".de") && bad("email", "a@" + "ü" * 63 + ".de", "a@" + "a" * 64 + ".de") && ok("email", "a@" + "a" * 63 + ".de")
    )
    check("cost-digits")(within(2)(bad("digits", "9" * 1000000)))
    val words = (0 until 65536).map(i => (0 until 16).map(b => if ((i >> b) & 1) == 0 then "Aa" else "BB").mkString).toVector // one hash code
    check("cost-unique-elements")(
      within(5)(
        ok("unique", words, (0 until 65536).map(i => (i.toLong << 32) | i.toLong).toVector) && bad("unique", words :+ words.head)
      ) && messages(v.validateValue[AllBuiltIns]("uniqueListed", words.take(100) ++ Vector(words(7), words(3), words(7)))) == Vector(s"${words(7)}, ${words(3)}, ${words(7)} twice")
    )
    check("cost-locales")(within(5) {
      val blank = (0 until 2000).map(i => messages(v.withLocale(LocaleTag(s"de-x$i")).validateValue[AllBuiltIns]("notBlank", "")))
      blank.forall(_ == Vector("darf nicht leer sein")) &&
        messages(v.withLocale(LocaleTag("a-" * 500000)).validateValue[AllBuiltIns]("notBlank", "")) == Vector("must not be blank")
    })

    // -----------------------------------------------------------------------------------------------------------------
    // Messages of the new built-ins, English and German (8.1: the variants EL used to choose)

    check("message-decimal-inclusive")(messages(v.validateValue[AllBuiltIns]("decMin", 1)) == Vector("must be greater than or equal to 1.5"))
    check("message-decimal-exclusive")(
      messages(v.validateValue[AllBuiltIns]("decMinEx", 1)) == Vector("must be greater than 1.5") &&
        messages(de.validateValue[AllBuiltIns]("decMaxEx", 2)) == Vector("muss kleiner als 1.5 sein")
    )
    check("message-range")(
      messages(v.validateValue[AllBuiltIns]("range", 11)) == Vector("must be between 1 and 10") &&
        messages(de.validateValue[AllBuiltIns]("range", 11)) == Vector("muss zwischen 1 und 10 sein")
    )
    check("message-digits")(
      messages(de.validateValue[AllBuiltIns]("digits", 1234)) == Vector("numerischer Wert außerhalb des gültigen Bereichs (<3 Ziffern>.<2 Ziffern> erwartet)")
    )
    check("message-or-equal")(
      messages(v.validate(Window(5, 4, 1))) == Vector("must be greater than or equal to from") &&
        messages(de.validate(Window(5, 5, 9))) == Vector("muss kleiner als from sein")
    )
    check("message-number-format")( // the same on the JVM and on Scala.js, whose Double.toString differ (8.5)
      messages(v.validateValue[AllBuiltIns]("uniqueListed", List(1e-7, 1e-7, 2.5, 2.5, 1e21, 1e21))) == Vector("0.0000001, 2.5, 1000000000000000000000 twice")
    )
    check("catalog-complete")(BuiltInKeys.forall(k => BuiltInMessages.message(k, LocaleTag.Root).isDefined && BuiltInMessages.message(k, LocaleTag("de")) != BuiltInMessages.message(k, LocaleTag.Root)))
    check("catalog-english-not-default")( // a German default locale does not leak into an English call (8.4)
      messages(ValidatorFactory.builder.defaultLocale(LocaleTag("de")).build().validator.withLocale(LocaleTag("en")).validateValue[AllBuiltIns]("notBlank", ""))
        == Vector("must not be blank")
    )
    check("catalog-default-locale")(
      messages(ValidatorFactory.builder.defaultLocale(LocaleTag("de")).build().validator.withLocale(LocaleTag("fr")).validateValue[AllBuiltIns]("notBlank", ""))
        == Vector("darf nicht leer sein")
    )

    // -----------------------------------------------------------------------------------------------------------------
    // Cross-property built-ins AP0 lacked (5.2)

    expect("equal-to")(v.validate(Password("a", "b", "c")), "confirm @EqualTo")
    expect("not-equal-to")(v.validate(Password("a", "a", "a")), "hint @NotEqualTo")
    expect("equal-to-absent")(v.validate(Password(null, "b", "c")))
    check("equal-to-label")(messages(v.validate(Password("a", "b", "c"))) == Vector("must be equal to pw"))

    // -----------------------------------------------------------------------------------------------------------------
    // The API of 12.1 to 12.4

    MultipleOfValidator.made.set(0)
    val f1 = ValidatorFactory.builder.messages(AppMessages).build()
    expect("validated-by-class")(f1.validator.validate(Packs(7)), "eggs {app.MultipleOf.message}")
    f1.validator.validate(Packs(12))
    check("validated-by-class-once-per-factory")(MultipleOfValidator.made.get == 1)
    ValidatorFactory.builder.build().validator.validate(Packs(6))
    check("validated-by-class-per-factory")(MultipleOfValidator.made.get == 2)

    var released = 0
    val counting = new ConstraintValidatorFactory:
      def instance[V <: ConstraintValidator[?, ?]](c: Class[V]): V = ConstraintValidatorFactory.Default.instance(c)
      override def release(instance: ConstraintValidator[?, ?]): Unit = released += 1
    val f2 = ValidatorFactory.builder.validatorFactory(counting).build()
    f2.validator.validate(Packs(5))
    f2.close()
    check("validator-factory-release")(released == 1)
    throws[ValidationException]("closed-factory", "closed")(f2.validator)
    throws[ValidationException]("closed-factory-metadata", "closed")(f2.constraintsOf[Packs])

    val f3 = ValidatorFactory.builder.build()
    f3.preload(Reflection.of[Booking], Reflection.of[Packs])
    check("preload-and-annotation-type")(
      f3.constraintsOf[Packs].property("eggs").exists(_.constraints.map(_.annotationType.value) ==
        Vector("com/anjunar/scalaee/validation/tests/MultipleOf#"))
    )
    check("metadata-containers")(
      f3.constraintsOf[AllBuiltIns].property("scores").exists(p => p.elements.map(_.name) == Vector("Min") && p.constraints.isEmpty) &&
        f3.constraintsOf[Booking].property("quotas").exists(p => p.keys.map(_.name) == Vector("Size") && p.values.map(_.name) == Vector("Min")) &&
        f3.constraintsOf[Booking].property("addresses").exists(_.cascades)
    )
    check("metadata-composition")(
      f3.constraintsOf[AllBuiltIns].property("range").exists { p =>
        val r = p.constraints.head
        r.reportAsSingleViolation && r.composing.map(c => c.name -> c.attributes("value")) == Vector("Min" -> 1L, "Max" -> 10L)
      }
    )

    // -----------------------------------------------------------------------------------------------------------------
    // The exceptions of 7.3, each from its cause

    throws[ConstraintViolationException]("e-violation-or-throw", "must not be blank")(v.validate(Leaf(" ")).orThrow())
    throws[ConstraintDefinitionException]("e-definition-v108-cycle", "V108")(v.validate(UsesCycle("x")))
    throws[ConstraintDefinitionException]("e-definition-v113-override", "V113")(v.validate(UsesBadOverride("x")))
    throws[ConstraintDeclarationException]("e-declaration-v109-length", "V109")(v.validate(BadLength("x")))
    throws[ConstraintDeclarationException]("e-declaration-v109-digits", "V109")(v.validate(BadDigits(1)))
    throws[ConstraintDeclarationException]("e-declaration-v109-decimal", "V109")(v.validate(BadDecimal(1)))
    throws[ConstraintDeclarationException]("e-declaration-v109-range", "V109")(v.validate(BadRange(1)))
    throws[ConstraintDeclarationException]("e-declaration-v109-uuid", "V109")(v.validate(BadUuid("x")))
    throws[ConstraintDeclarationException]("e-declaration-v110-flags", "V110")(v.validate(BadFlags("x")))
    throws[ValidationException]("e-validation-v201-undescribed", "V201")(v.validate(Holder(Hidden("x"))))
    throws[ConstraintDeclarationException]("e-declaration-v102-class-level", "V102")(v.validate(ClassLevel("x")))
    throws[ConstraintDeclarationException]("e-declaration-v114-not-readable", "V114")(v.validate(new NotReadable))
    throws[IllegalArgumentException]("e-merge-into-absent", "cannot merge")(
      v.validateChanges(Tree(None, Leaf("a")), Map("leaf" -> Change.Merge(Map("v" -> Change.Set("")))), ChangeScope.Affected)
    )
    expect("merge-into-option")(
      v.validateChanges(Tree(Some(Leaf("a")), Leaf("a")), Map("leaf" -> Change.Merge(Map("v" -> Change.Set("")))), ChangeScope.Affected),
      "leaf.v @NotBlank"
    )

  /** The default message keys of every built-in constraint (4.4, 5.2) and their variants. */
  val BuiltInKeys: Vector[String] =
    Vector(
      "AssertFalse", "AssertTrue", "CodePointLength", "DecimalMax", "DecimalMin", "Digits", "Email", "Length", "Max", "Min",
      "Negative", "NegativeOrZero", "NotBlank", "NotEmpty", "NotNull", "Null", "Pattern", "Positive", "PositiveOrZero",
      "Range", "Size", "URL", "UUID", "UniqueElements", "BothOrNeither", "EqualTo", "GreaterThan", "LessThan",
      "NotEqualTo", "NullWhen", "RequiredWhen", "Satisfies"
    ).map(n => s"scalaee.validation.$n.message") ++ Vector(
      "DecimalMax.exclusive", "DecimalMin.exclusive", "GreaterThan.orEqual", "LessThan.orEqual"
    ).map(n => s"scalaee.validation.$n.message")
