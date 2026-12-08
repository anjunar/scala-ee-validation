package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.{Each, NotBlank, Size}
import com.anjunar.scalaee.validation.internal.validators.*
import com.anjunar.scalaee.validation.spi.TraversalPolicy

import scala.reflect.ClassTag

/** The conformance suite (ARCHITECTURE.md 17.2): one main program, run on the JVM, on Node.js and as a native image.
  * Its first part is AP0's suite (16.3), reviewed; `More` adds the built-ins, the API and the exceptions of phase V1,
  * and `Builtins` the verdicts of Hibernate Validator's golden file; `V3` the modules `-time` and `-extras`, `@Email`
  * and `@URL` of phase V3.
  *
  * Prints one line per check (`check ok <name>` or `check FAIL <name>: ...`), the X2 lines of the re-expressed anjunar
  * classes (`x2` with `CrossPropertyMode.Always`, `x2-skip` with the default), their German messages (`msg`), and a
  * summary. Every line after the first is platform-independent but the one `v3-platform` line, which counts the cases
  * Scala.js lacks (@Normalized, JapaneseDate), so the outputs of the three platforms must be equal apart from those two.
  */
object Conformance:

  private var passed = 0
  private var failed = Vector.empty[String]

  private def record(name: String, ok: Boolean, detail: => String): Unit =
    if ok then
      passed += 1
      println(s"check ok $name")
    else
      failed :+= name
      println(s"check FAIL $name: $detail")

  def check(name: String)(cond: => Boolean, detail: => String = ""): Unit =
    val (ok, why) =
      try (cond, "")
      catch case e: Throwable => (false, s"${e.getClass.getName}: ${e.getMessage}")
    record(name, ok, if why.nonEmpty then why else detail)

  private def lines(vs: Violations): Vector[String] = vs.all.map(v => s"${v.path.render} ${Data.key(v.messageTemplate)}")

  /** The violations as `<path> <message key>`, in any order. */
  def expect(name: String)(vs: => Violations, expected: String*): Unit =
    val exp = expected.toVector.sorted
    var got = Vector.empty[String]
    check(name)({ got = lines(vs).sorted; got == exp }, s"expected ${exp.mkString("[", " | ", "]")}, got ${got.mkString("[", " | ", "]")}")

  /** The violations as `<path> <message key>`, in this order (6.5). */
  def expectOrdered(name: String)(vs: => Violations, expected: String*): Unit =
    var got = Vector.empty[String]
    check(name)({ got = lines(vs); got == expected.toVector }, s"expected ${expected.mkString("[", " | ", "]")}, got ${got.mkString("[", " | ", "]")}")

  def throws[E <: Throwable](name: String, needle: String)(body: => Any)(using tag: ClassTag[E]): Unit =
    val outcome =
      try
        body
        Left("no exception")
      catch
        case e: Throwable =>
          if tag.runtimeClass.isInstance(e) && String.valueOf(e.getMessage).contains(needle) then Right(())
          else Left(s"${e.getClass.getName}: ${e.getMessage}")
    record(name, outcome.isRight, outcome.left.getOrElse(""))

  def platform: String =
    if System.getProperty("org.graalvm.nativeimage.imagecode") != null then "native"
    else if 1.0.toString == "1" then "js"
    else "jvm"

  def main(args: Array[String]): Unit =
    println(s"platform $platform")

    val std     = ValidatorFactory.builder.messages(AppMessages).build().validator
    val always  = ValidatorFactory.builder.messages(AppMessages).crossProperty(CrossPropertyMode.Always).build().validator
    val de      = std.withLocale(LocaleTag("de"))
    val stdMeta = ValidatorFactory.builder.messages(AppMessages).build()
    val b       = Booking.valid

    // -------------------------------------------------------------------------------------------------------------
    // Property constraints, containers, composition (4, 6.4)

    expect("booking-valid")(std.validate(b))

    val broken = b.copy(
      name = " ",
      login = "AB",
      email = "x@",
      addresses = List(Address("", "1")),
      tags = List("", "a" * 11),
      quotas = Map("DEU" -> -1),
      home = Some(Address("St", "1234"))
    )
    val brokenLines = Seq(
      "name @NotBlank",
      "login @Size",
      "login @Pattern",
      "email @Email",
      "tags[0] @NotBlank",
      "tags[1] @Size",
      "quotas<key>[DEU] @Size",
      "quotas[DEU] @Min",
      "addresses[0].street @NotBlank",
      "addresses[0].zip @Size",
      "home.zip @Size"
    )
    expect("booking-simple")(std.validate(broken), brokenLines*)
    expectOrdered("booking-order")(std.validate(broken), brokenLines*)

    expect("overrides-attribute")(std.validate(b.copy(login = "abcdefghij")), "login @Size")
    check("overrides-attribute-message")(
      std.validate(b.copy(login = "abcdefghij")).all.map(_.message) == Vector("size must be between 3 and 8")
    )

    expect("tagged-valid")(std.validate(Tagged(List(List("a")), Array("ab"), Array(1), None)))
    expect("tagged-nested")(
      std.validate(Tagged(List(List("a", ""), List(" ")), Array("abcd", "ok"), Array(), Some(0))),
      "grid[0][1] @NotBlank",
      "grid[1][0] @NotBlank",
      "codes[0] @Size",
      "numbers @Size",
      "maybe @Min"
    )

    val a = Node("a")
    val n = Node("", a)
    a.next = n
    expect("cycle-from-a")(std.validate(a), "next.label @NotBlank")
    expect("cycle-from-n")(std.validate(n), "label @NotBlank")

    expect("option-none")(std.validate(Profile(None, None, None)), "nick @NotNull")
    expect("option-some")(std.validate(Profile(Some("x"), Some("abcd"), Some(" "))), "code {max} chars, literally \\{max\\}", "bio @NotBlank")
    expect("option-null")(std.validate(Profile(null, null, null)), "nick @NotNull", "bio @NotBlank")

    // -------------------------------------------------------------------------------------------------------------
    // Cross-property constraints (5)

    expect("cross-greater")(std.validate(b.copy(end = 10)), "end @GreaterThan")
    check("cross-label-en")(std.validate(b.copy(end = 10)).all.map(_.message) == Vector("must be greater than start time"))
    check("cross-label-de")(de.validate(b.copy(end = 10)).all.map(_.message) == Vector("muss größer als Beginn sein"))

    val skipCase = b.copy(start = -1, end = -5)
    expect("cross-skip")(std.validate(skipCase), "start @Min")
    check("cross-skip-reported")(std.validate(skipCase).skipped.map(s => s"${s.path.render} @${s.constraint.name}") == Vector("end @GreaterThan"))
    expect("cross-always")(always.validate(skipCase), "start @Min", "end @GreaterThan")

    expect("rule")(std.validate(b.copy(end = 40)), "end {app.booking.end-in-season}")
    check("rule-message")(
      std.validate(b.copy(end = 40)).all.map(_.message) == Vector("must not end after the season, which ends at 30")
    )
    expect("rule-absent-dependency")(std.validate(b.copy(end = 40, season = null)))

    expect("required-when")(std.validate(TrackSource("url", null, null, null, null)), "url @RequiredWhen")
    check("required-when-message")(
      std.validate(TrackSource("url", null, null, null, null)).all.map(_.message) == Vector("is required when kind is url")
    )
    expect("cross-builtins")(
      std.validate(TrackSource("url", "http://x", "a.mp3", "1", null)),
      "url @Pattern",
      "file @NullWhen",
      "targetId @BothOrNeither"
    )
    expect("cross-absent-dependency")(std.validate(TrackSource(null, null, "a.mp3", null, "T")), "targetId @BothOrNeither")

    // -------------------------------------------------------------------------------------------------------------
    // Groups and sequences (4.5)

    expect("groups-default")(std.validate(b.copy(teaser = "")))
    expect("groups-inherit-default")(std.validate(b.copy(teaser = "", name = ""), classOf[Publication]), "name @NotBlank", "teaser @NotBlank")
    expect("sequence-stops")(std.validate(b.copy(slug = "Bad Slug!"), classOf[Complete]), "slug {app.Slug.message}")
    expect("sequence-next")(std.validate(b.copy(slug = "abcdefg"), classOf[Complete]), "slug @Size")
    expect("report-as-single")(std.validate(b.copy(slug = "abcdefghijklm"), classOf[Basic]), "slug {app.Slug.message}")
    throws[GroupDefinitionException]("v107-cyclic-sequence", "V107")(std.validate(b, classOf[CycleA]))

    // -------------------------------------------------------------------------------------------------------------
    // Messages (8)

    check("message-de")(de.validate(b.copy(login = "abcdefghij")).all.map(_.message) == Vector("Größe muss zwischen 3 und 8 sein"))
    check("message-chain-de-ch")(
      std.withLocale(LocaleTag("de-CH")).validate(b.copy(name = "", login = "abcdefghij")).all.map(_.message) ==
        Vector("darf nöd leer si", "Größe muss zwischen 3 und 8 sein")
    )
    check("message-default-locale")(std.withLocale(LocaleTag("fr")).validate(b.copy(name = "")).all.map(_.message) == Vector("must not be blank"))
    check("message-escape")(
      std.validate(Profile(Some("x"), Some("abcd"), None)).all.map(_.message) == Vector("3 chars, literally {max}")
    )
    val resolved =
      ValidatorFactory.builder.messages(AppMessages).localeResolver(() => Some(LocaleTag("de"))).build().validator
    check("message-resolver")(resolved.validate(b.copy(name = "")).all.map(_.message) == Vector("darf nicht leer sein"))
    check("message-render")(
      std.validate(b.copy(name = "")).render(LocaleTag("de"), AppMessages).all.map(_.message) == Vector("darf nicht leer sein")
    )

    // -------------------------------------------------------------------------------------------------------------
    // Entry points and fail-fast (5.9, 6.1, 12.1)

    check("failfast-first")(lines(std.withFailFast(FailFast.FirstViolation).validate(broken)) == Vector("name @NotBlank"))
    check("failfast-per-property") {
      val vs = std.withFailFast(FailFast.FirstPerProperty).validate(broken)
      vs.size == brokenLines.size - 1 && vs.all.count(_.path.render == "login") == 1
    }

    expect("validate-property")(std.validateProperty[Booking](b.copy(start = 5, end = 3), _.end), "end @GreaterThan")
    check("validate-property-silent-dependency") {
      val vs = std.validateProperty[Booking](skipCase, _.end)
      vs.isEmpty && vs.skipped.map(_.constraint.name) == Vector("GreaterThan")
    }
    expect("validate-property-by-name")(std.validateProperty(b.copy(login = "A"), "login"), "login @Size", "login @Pattern")
    expect("validate-value")(std.validateValue[Booking](_.login, "x"), "login @Size")
    check("validate-value-skips-cross") {
      val vs = std.validateValue[Booking]("end", 1)
      vs.isEmpty && vs.skipped.map(_.constraint.name) == Vector("GreaterThan", "Satisfies")
    }
    expect("validate-affected")(std.validateAffected(b.copy(start = 25), Set("start")), "end @GreaterThan")
    check("validate-affected-evaluated")(
      std.validateAffected(b.copy(start = 25), Set("start")).evaluated.map(e => s"${e.path.render} @${e.constraint.name}") ==
        Vector("start @Min", "end @GreaterThan")
    )
    expect("validate-changes-set")(std.validateChanges(b, Map("start" -> Change.Set(25)), ChangeScope.Affected), "end @GreaterThan")
    expect("validate-changes-merge")(
      std.validateChanges(b, Map("home" -> Change.Merge(Map("zip" -> Change.Set("1")))), ChangeScope.Affected),
      "home.zip @Size"
    )
    expect("validate-changes-new-object")(
      std.validateChanges(b, Map("addresses" -> Change.Set(List(Address("", "12345")))), ChangeScope.Affected),
      "addresses[0].street @NotBlank"
    )
    expect("validate-changes-all")(std.validateChanges(b, Map("start" -> Change.Set(-1)), ChangeScope.All), "start @Min")
    check("validated")(std.validated(b) == Right(b) && std.validated(b.copy(name = "")).isLeft)
    throws[IllegalArgumentException]("validate-null", "null")(std.validate(null))

    // -------------------------------------------------------------------------------------------------------------
    // SPIs and extensions (6.6, 6.7, 7.2, 4.2)

    val ext = ValidatorFactory.builder
      .messages(AppMessages)
      .extension(ReservedWords, Set("admin"))
      .validator[Even](EvenValidator)
      .build()
      .validator
    expect("extension")(ext.validate(Handle("admin", 2)), "value {app.NotReserved.message}")
    expect("registered-validator")(ext.validate(Handle("bob", 3)), "number {app.Even.message}")
    throws[ValidationException]("extension-missing", "no extension")(std.validate(Handle("bob", 2)))

    val named = ValidatorFactory.builder
      .names((_: ClassDescriptor[?], p: String) => if p == "start" then "beginsAt" else p)
      .build()
      .validator
    expect("property-names")(named.validate(b.copy(start = -1)), "beginsAt @Min")

    val unreachable = ValidatorFactory.builder
      .traversal(new TraversalPolicy:
        def isReachable(owner: AnyRef, property: String): Boolean  = property != "home"
        def isCascadable(owner: AnyRef, property: String): Boolean = true
      )
      .build()
      .validator
    expect("traversal")(unreachable.validate(b.copy(home = Some(Address("", "1")))))

    // -------------------------------------------------------------------------------------------------------------
    // Metadata (12.3) and declaration errors

    check("metadata-constraints")(stdMeta.constraintsOf[Booking].property("end").get.constraints.map(_.name) == Vector("GreaterThan", "Satisfies"))
    check("metadata-dependents")(stdMeta.constraintsOf[Booking].dependents("season").map((p, c) => s"$p @${c.name}") == Vector("end @Satisfies"))
    check("metadata-rule-dependencies")(
      stdMeta.constraintsOf[RequirementDraft].property("goal").get.constraints.filter(_.crossProperty).map(_.dependencies.size) == Vector(14)
    )

    throws[ConstraintDeclarationException]("v105-unknown-dependency", "V105")(std.validate(UnknownDependency(1)))
    throws[ConstraintDeclarationException]("v106-rule-owner", "V106")(std.validate(WrongOwner(1)))
    throws[ConstraintDeclarationException]("v109-size-bounds", "V109")(std.validate(BadSize("x")))
    throws[ConstraintDeclarationException]("v110-pattern", "V110")(std.validate(BadPattern("x")))
    throws[ConstraintDeclarationException]("v104-no-validator", "V104")(std.validate(SizeOnInt(1)))
    throws[ConstraintDefinitionException]("v101-no-message", "V101")(std.validate(UsesNoMessage("a")))
    std.validate(Late(1))
    throws[IllegalStateException]("rule-sealed", "sealed")(LateRule.declareLate())

    // -------------------------------------------------------------------------------------------------------------
    // The assumptions A-V1 to A-V5 (X3), directly

    check("a-v1-validator-array")(
      Reflection.registry.forClass(classOf[Size]).flatMap(_.annotation[Constraint]).exists { c =>
        val expected = Vector(SizeOfCharSequence, SizeOfIterable, SizeOfJavaCollection, SizeOfJavaMap, SizeOfArray)
        c.validatedBy.length == expected.size && c.validatedBy.toVector.zip(expected).forall(_ eq _)
      }
    )
    check("a-v2-case-class-order")(
      stdMeta.constraintsOf[Booking].properties.map(_.name) ==
        Vector("name", "login", "email", "start", "end", "addresses", "tags", "quotas", "teaser", "home", "slug")
    )
    check("a-v2-body-order")(
      Reflection.of[RequirementDraft].properties.map(_.name).take(6).toVector ==
        Vector("id", "title", "goal", "audience", "currentBehavior", "desiredBehavior")
    )
    val article = Reflection.of[Article].properties.map(_.name).toVector
    println(s"info a-v2 Article properties ${article.mkString(" ")}")
    expectOrdered("a-v2-inherited-order")(std.validate(new Article), article.filter(_ != "id").map(p => s"$p @NotBlank")*)
    check("a-v3-constructor-parameter-annotation")(
      Reflection.of[Username].primaryConstructor.exists(_.parameters.exists(p => p.name == "max" && p.annotation[OverridesAttribute].isDefined))
    )
    check("a-v4-nested-instances")(
      Reflection.of[Tagged].property("grid").flatMap(_.annotation[Each]).exists { outer =>
        outer.constraints.toVector match
          case Vector(inner: Each) => inner.constraints.toVector.map(_.getClass) == Vector(classOf[NotBlank])
          case _                   => false
      }
    )
    check("a-v5-rule-dependencies")(
      TextWithinLimit.dependencies.map(_.name) == Vector(
        "title", "audience", "currentBehavior", "desiredBehavior", "locale", "status", "classification",
        "scenarios", "acceptanceCriteria", "nonGoals", "dependencies", "assumptions", "openQuestions", "capabilityIds"
      ) && TextWithinLimit.isSealed && EndWithinSeason.dependencies.map(_.name) == Vector("season")
    )

    // -------------------------------------------------------------------------------------------------------------
    // X4: a change is rejected before it is written; a change re-runs exactly its dependents

    check("x4-changes-reject-without-write") {
      val event = Anjunar.event(Data.events.head)
      val later = event.endsAt.plusHours(1)
      val vs    = std.validateChanges(event, Map("startsAt" -> Change.Set(later)), ChangeScope.Affected)
      lines(vs) == Vector("endsAt {com.anjunar.stack.validation.event-time-order}") && event.startsAt != later
    }
    check("x4-affected-exactly-dependents")(
      std.validateAffected(Anjunar.draft(Data.drafts.head), Set("title")).evaluated.map(e => s"${e.path.render} @${e.constraint.name}").toSet ==
        Set("title @NotNull", "title @Size", "goal @Satisfies", "status @Satisfies")
    )

    // -------------------------------------------------------------------------------------------------------------
    // The anjunar classes (X2)

    val alwaysLines = Anjunar.lines(always)
    val skipLines   = Anjunar.lines(std)
    val validNames  = Set("se-valid", "se-same-time", "se-no-end", "gt-valid", "gt-no-minimum", "gt-minimum-equal", "gt-consent-https", "rd-valid", "rd-ready-ok")
    check("anjunar-valid-fixtures")(alwaysLines.forall(l => !validNames(l.takeWhile(_ != ' '))))
    check("anjunar-skip-subset")(skipLines.forall(alwaysLines.contains))
    alwaysLines.foreach(l => println(s"x2 $l"))
    skipLines.foreach(l => println(s"x2-skip $l"))
    Anjunar.messages(always.withLocale(LocaleTag("de"))).foreach(l => println(s"msg $l"))

    // -------------------------------------------------------------------------------------------------------------
    // Phase V1: the built-ins, the API of 12.1 to 12.4, the exceptions of 7.3, X2 against the golden file

    More.run()
    Builtins.run()
    FloatingPoint.run()
    check("x2-golden")(
      alwaysLines.map(l => s"x2 $l").sorted == X2Golden.lines.sorted,
      s"differs from Hibernate's ${X2Golden.lines.size} lines: missing ${X2Golden.lines.diff(alwaysLines.map(l => s"x2 $l")).mkString("[", " | ", "]")}, extra ${alwaysLines.map(l => s"x2 $l").diff(X2Golden.lines).mkString("[", " | ", "]")}"
    )

    // -------------------------------------------------------------------------------------------------------------
    // Phase V3: -time, -extras, @Email and @URL against Hibernate's test vectors and verdicts; the IDNA against the JDK

    V3.run()

    // -------------------------------------------------------------------------------------------------------------
    // 1.1: canonical paths (Q-V21)

    Paths.run()

    println(s"summary ${passed} passed, ${failed.size} failed${if failed.isEmpty then "" else failed.mkString(": ", ", ", "")}")
    if failed.nonEmpty then throw new AssertionError(s"${failed.size} checks failed")
