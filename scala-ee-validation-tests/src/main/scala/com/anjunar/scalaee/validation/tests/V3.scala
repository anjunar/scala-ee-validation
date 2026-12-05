package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.extras.ExtrasMessages
import com.anjunar.scalaee.validation.internal.validators.Idna
import com.anjunar.scalaee.validation.time.{ClockProvider, TimeMessages}
import Conformance.{check, throws}
import V3Corpus.{Case, Holder}

import java.time.*

/** Phase V3 (ARCHITECTURE.md 17.1): Hibernate Validator's test vectors of `-extras`, `-time`, `@Email` and `@URL` on
  * every platform, against the verdicts its tests expect and against Hibernate's own verdicts in `v3-hibernate.txt`;
  * their messages; the declarations they reject; and the core's IDNA against the JDK's in `idna-jdk.txt`.
  */
object V3:

  /** Our verdicts where they differ from Hibernate's on purpose, by `key index`, with the reason. */
  val Deviations: Map[String, (String, String)] = Map.empty

  /** The core's IDNA where it differs from `java.net.IDN.toASCII`, by index into `IdnaCorpus.domains`, with the reason:
    * the parts of nameprep that need Unicode's tables, which the core leaves out (Idna.scala, ARCHITECTURE.md 4.4).
    * All but the last two convert on both sides, to different ASCII forms; `@Email` reads only success and length.
    */
  val IdnaDeviations: Map[Int, String] = Map(
    34 -> "B.2 folds ß to ss; Character.toLowerCase keeps ß",
    37 -> "B.2 folds the final sigma ς to σ; Character.toLowerCase keeps ς",
    38 -> "NFKC decomposes the ligature ﬀ to ff",
    39 -> "NFKC decomposes the ligature ﬁ to fi",
    40 -> "NFKC maps the full-width letters to ASCII",
    41 -> "B.2 folds Ⅻ to ⅻ, NFKC maps it to xii; the core stops at ⅻ",
    42 -> "B.2 and NFKC map ǅ to d and ž; Character.toLowerCase gives ǆ",
    43 -> "B.2 folds İ to i and U+0307; Character.toLowerCase gives i",
    44 -> "NFKC composes e and U+0301 to é",
    50 -> "U+0378 is unassigned (table A.1): the JDK fails, the core converts it, so @Email accepts the domain",
    51 -> "U+1F600 is unassigned in Unicode 3.2 (table A.1): the JDK fails, the core converts it; @Email's domain pattern rejects it on both"
  )

  private def factory(config: String): ValidatorFactory =
    val b = ValidatorFactory.builder.messages(TimeMessages, ExtrasMessages)
    if config.nonEmpty then
      val c = V3Corpus.timeConfig(config)
      b.extension(ClockProvider.Key, ClockProvider.fixed(c.reference.toInstant, c.reference.getZone))
      b.extension(ClockProvider.ToleranceKey, c.tolerance)
    b.build()

  private val validators = scala.collection.mutable.Map.empty[String, Validator]
  private def validator(config: String): Validator = validators.getOrElseUpdate(config, factory(config).validator)

  private val errors = scala.collection.mutable.LinkedHashSet.empty[String]

  def verdict(c: Case, input: Any): String =
    val v = validator(c.config)
    try
      val valid = c.holder match
        case Holder.Extras          => v.validateValue[ExtrasV3](c.property, input).isEmpty
        case Holder.Mail            => v.validateValue[MailV3](c.property, input).isEmpty
        case Holder.Web             => v.validateValue[WebV3](c.property, input).isEmpty
        case Holder.Durations       => v.validateValue[DurationsV3](c.property, input).isEmpty
        case Holder.Past            => v.validateValue[PastV3](c.property, input).isEmpty
        case Holder.PastOrPresent   => v.validateValue[PastOrPresentV3](c.property, input).isEmpty
        case Holder.Future          => v.validateValue[FutureV3](c.property, input).isEmpty
        case Holder.FutureOrPresent => v.validateValue[FutureOrPresentV3](c.property, input).isEmpty
        case Holder.Jvm             => V3Platform.verdict(v, c, input)
      if valid then "valid" else "invalid"
    catch
      case e: Exception =>
        errors += s"${c.key}: ${e.getClass.getSimpleName}: ${e.getMessage}"
        s"error ${e.getClass.getSimpleName}"

  lazy val cases: Vector[Case] = V3Corpus.cases ++ V3Platform.cases

  /** `(key index, expected by Hibernate's test, ours)` for every input. */
  def results(): Vector[(String, String, String)] =
    V3Corpus.numbered(cases).map((id, c, input, expected) => (id, expected, verdict(c, input)))

  /** The core's IDNA in the golden file's form: `idna <index> <ASCII form>`, or `error` where it fails. */
  def idnaLines(toAscii: String => Option[String]): Vector[String] =
    IdnaCorpus.domains.zipWithIndex.map((d, i) => s"idna $i ${toAscii(d).map(Corpus.render).getOrElse("error")}")

  def run(): Unit =
    val results = this.results()
    val isPlatform = (k: String) => k.startsWith("jvm.")
    // 1. Hibernate's tests
    val testDiffs = results.collect { case (k, e, o) if e != "-" && e != o && !Deviations.get(k).exists(_._1 == o) => s"$k: test $e, ours $o" }
    // 2. Hibernate's verdicts
    val golden = V3Golden.lines.map(_.takeWhile(_ != '#').trim).filter(_.startsWith("v3 ")).map { l =>
      val parts = l.split(' ')
      s"${parts(1)} ${parts(2)}" -> parts.drop(3).mkString(" ")
    }
    val relevant = golden.filter((k, _) => V3Platform.name == "jvm" || !isPlatform(k))
    val byKey    = relevant.toMap
    val goldenDiffs = results.flatMap { (k, _, o) =>
      byKey.get(k) match
        case None                 => Some(s"$k: not in the golden file")
        case Some(h) if h == o    => None
        case Some(h) =>
          Deviations.get(k) match
            case Some((expected, _)) if expected == o => None
            case _                                    => Some(s"$k: hibernate $h, ours $o")
    }
    // 3. the transcription: what Hibernate's tests expect is what Hibernate does
    val transcription = results.collect { case (k, e, _) if e != "-" && byKey.get(k).exists(_ != e) => s"$k: test $e, hibernate ${byKey(k)}" }
    check("v3-golden-complete")(
      relevant.size == results.size && byKey.size == relevant.size && results.nonEmpty,
      s"golden ${relevant.size} lines with ${byKey.size} identifiers, ours ${results.size}"
    )
    check("v3-hibernate-tests")(testDiffs.isEmpty, s"${testDiffs.size} differ:\n    " + testDiffs.mkString("\n    ") + errors.take(8).mkString("\n  exceptions:\n    ", "\n    ", ""))
    check("v3-hibernate-golden")(goldenDiffs.isEmpty, s"${goldenDiffs.size} differ:\n    " + goldenDiffs.mkString("\n    "))
    check("v3-transcription")(transcription.isEmpty, s"${transcription.size} differ:\n    " + transcription.mkString("\n    "))
    // Per input: from a Hibernate test with its verdict, from a Hibernate test that judges only another validator ("-"),
    // or one of this project's edge cases ("own: …"), whose verdict follows from the constraint.
    def counts(cs: Vector[Case]): (Int, Int, Int) =
      val inputs = V3Corpus.numbered(cs)
      val own    = inputs.count(_._2.source.startsWith("own"))
      val none   = inputs.count(_._4 == "-")
      (inputs.size - own - none, none, own)
    val (tests, unjudged, edges) = counts(V3Corpus.cases)
    println(
      s"v3 ${tests + unjudged + edges} inputs in ${V3Corpus.cases.size} cases: $tests with the verdict of a Hibernate test, " +
        s"$unjudged that only Hibernate's own verdict judges, $edges edge cases of this project; " +
        s"${Deviations.size} deviations from Hibernate on purpose"
    )
    val (platformTests, _, platformEdges) = counts(V3Platform.cases)
    println(
      if V3Platform.cases.isEmpty then s"v3-platform ${V3Platform.name}: none of its own (java.text.Normalizer and JapaneseDate are not on Scala.js)"
      else
        s"v3-platform ${V3Platform.name}: ${platformTests + platformEdges} inputs of @Normalized and JapaneseDate, " +
          s"$platformTests with the verdict of a Hibernate test, $platformEdges edge cases"
    )

    messages()
    declarations()
    clockAndOrder()
    idna()

  /** The messages: Hibernate's tests' English duration messages, which its golden lines confirm; then the German
    * catalog's, for review.
    */
  private def messages(): Unit =
    val en = validator("").withLocale(LocaleTag("en"))
    val de = validator("").withLocale(LocaleTag("de"))
    def msg(v: Validator, property: String, value: Any): String =
      v.validateValue[DurationsV3](property, value).all.map(_.message).mkString(" | ")
    val goldenMessages = V3Golden.lines.filter(_.startsWith("v3msg ")).map { l =>
      val rest = l.stripPrefix("v3msg ")
      rest.takeWhile(_ != ' ') -> rest.dropWhile(_ != ' ').drop(1)
    }.toMap
    val diffs = V3Corpus.durationMessages.flatMap { (property, value, expected) =>
      val ours = msg(en, property, value)
      val hv   = goldenMessages.getOrElse(property, "<missing>")
      Option.when(ours != expected || hv != expected)(s"$property: test \"$expected\", hibernate \"$hv\", ours \"$ours\"")
    }
    check("v3-duration-messages")(diffs.isEmpty, diffs.mkString("\n    ", "\n    ", ""))
    for (property, value, _) <- V3Corpus.durationMessages do println(s"v3msg de $property: ${msg(de, property, value)}")
    def other[T](v: Validator, property: String, value: Any)(using com.anjunar.scalaee.reflection.TypeToken[T]): String =
      v.validateValue[T](property, value).all.map(_.message).mkString(" | ")
    val samples: Vector[(String, Validator => String)] = Vector(
      "luhn"       -> (v => other[ExtrasV3](v, "luhn", "79927398714")),
      "mod10"      -> (v => other[ExtrasV3](v, "mod10", "79927398713")),
      "mod11Chars" -> (v => other[ExtrasV3](v, "mod11Chars", "123458Z")),
      "creditCard" -> (v => other[ExtrasV3](v, "creditCard", "1234567890123456")),
      "ean8"       -> (v => other[ExtrasV3](v, "ean8", "12345678")),
      "isbn13"     -> (v => other[ExtrasV3](v, "isbn13", "978-0-54560-495-7"))
    )
    val englishDiffs = samples.flatMap { (name, f) =>
      val ours = f(en)
      val hv   = goldenMessages.getOrElse(name, "<missing>")
      Option.when(ours != hv)(s"$name: hibernate \"$hv\", ours \"$ours\"")
    }
    check("v3-extras-messages")(englishDiffs.isEmpty, englishDiffs.mkString("\n    ", "\n    ", ""))
    for (name, f) <- samples do println(s"v3msg de $name: ${f(de)}")
    val past = validator("edge")
    for (holder, property) <- Vector("past" -> "localDate", "pastOrPresent" -> "localDate", "future" -> "localDate", "futureOrPresent" -> "localDate") do
      val value = if holder.startsWith("past") then LocalDate.of(2027, 1, 1) else LocalDate.of(2026, 1, 1)
      def m(v: Validator) = holder match
        case "past"          => other[PastV3](v, property, value)
        case "pastOrPresent" => other[PastOrPresentV3](v, property, value)
        case "future"        => other[FutureV3](v, property, value)
        case _               => other[FutureOrPresentV3](v, property, value)
      println(s"v3msg $holder: ${m(past.withLocale(LocaleTag("en")))} / ${m(past.withLocale(LocaleTag("de")))}")

  /** Declarations that cannot be right: V109 when their class's metadata is built. */
  private def declarations(): Unit =
    val v = validator("")
    throws[ConstraintDeclarationException]("v3-v109-luhn-start", "V109")(v.validate(BadLuhnStart("1")))
    throws[ConstraintDeclarationException]("v3-v109-luhn-end", "V109")(v.validate(BadLuhnEnd("1")))
    throws[ConstraintDeclarationException]("v3-v109-luhn-range", "V109")(v.validate(BadLuhnRange("1")))
    throws[ConstraintDeclarationException]("v3-v109-luhn-check-digit", "V109")(v.validate(BadLuhnCheckDigit("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod10-start", "V109")(v.validate(BadMod10Start("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod10-end", "V109")(v.validate(BadMod10End("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod10-range", "V109")(v.validate(BadMod10Range("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod10-check-digit", "V109")(v.validate(BadMod10CheckDigit("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod10-multiplier", "V109")(v.validate(BadMod10Multiplier("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod10-weight", "V109")(v.validate(BadMod10Weight("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod11-start", "V109")(v.validate(BadMod11Start("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod11-end", "V109")(v.validate(BadMod11End("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod11-range", "V109")(v.validate(BadMod11Range("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod11-check-digit", "V109")(v.validate(BadMod11CheckDigit("1")))
    throws[ConstraintDeclarationException]("v3-v109-mod11-treat-check", "V109")(v.validate(BadMod11Treat10("1")))
    throws[ConstraintDeclarationException]("v3-v109-duration-overflow", "V109")(v.validate(BadDurationMin(Duration.ZERO)))

  /** The default clock, and `@GreaterThan` and `@LessThan` between java.time values with the other value in the message. */
  private def clockAndOrder(): Unit =
    val system = ValidatorFactory.builder.messages(TimeMessages).build().validator
    check("v3-clock-default-system")(
      system.validateValue[PastV3]("localDate", LocalDate.of(2000, 1, 1)).isEmpty &&
        system.validateValue[PastV3]("localDate", LocalDate.of(3000, 1, 1)).size == 1 &&
        system.validateValue[FutureV3]("instant", Instant.now().plusSeconds(3600)).isEmpty
    )
    val v = validator("edge")
    val d = LocalDate.of(2026, 12, 5)
    val t = LocalDateTime.of(2026, 12, 5, 10, 15)
    val i = Instant.parse("2026-12-05T09:15:30Z")
    val z = ZonedDateTime.of(t, V3Corpus.Zone)
    val ordered = TimeOrder(d, d.plusDays(1), t, t, i, i.plusNanos(1), z, z.plusHours(1), Duration.ofHours(8), Duration.ofHours(7), d.minusYears(30))
    val broken  = TimeOrder(d, d, t, t.minusSeconds(1), i, i, z, z.withZoneSameInstant(ZoneOffset.UTC), Duration.ofHours(8), Duration.ofHours(8), d.plusDays(1))
    check("v3-time-order-valid")(v.validate(ordered).isEmpty, v.validate(ordered).all.map(x => s"${x.path.render}: ${x.message}").mkString("; "))
    val lines = v.validate(broken).all.map(x => s"${x.path.render}: ${x.message}").sorted
    lines.foreach(l => println(s"v3 time-order $l"))
    check("v3-time-order-broken")(
      lines == Vector(
        "birthday: must be a past date",
        "endDate: after 2026-12-05",
        "endDateTime: from 2026-12-05T10:15",
        "endInstant: after 2026-12-05T09:15:30Z",
        "endZoned: after 2026-12-05T10:15+01:00[Europe/Berlin]",
        "spent: below PT8H"
      ),
      lines.mkString("; ")
    )

  /** The core's IDNA against `java.net.IDN.toASCII`. */
  private def idna(): Unit =
    val ours   = idnaLines(Idna.toAscii)
    val golden = IdnaGolden.lines
    val diffs = ours.zip(golden).zipWithIndex.collect {
      case ((o, g), i) if o != g && !IdnaDeviations.contains(i) => s"${Corpus.render(IdnaCorpus.domains(i))}: jdk ${g.split(' ').drop(2).mkString(" ")}, ours ${o.split(' ').drop(2).mkString(" ")}"
    }
    val unused = IdnaDeviations.keySet.filter(i => i < ours.size && i < golden.size && ours(i) == golden(i))
    check("idna-golden-complete")(golden.size == ours.size && golden.nonEmpty, s"golden ${golden.size} lines, ours ${ours.size}")
    check("idna-jdk")(diffs.isEmpty, s"${diffs.size} of ${ours.size} differ:\n    " + diffs.mkString("\n    "))
    check("idna-deviations-used")(unused.isEmpty, s"deviations that do not deviate: ${unused.mkString(", ")}")
    println(s"idna ${ours.size} domains, ${IdnaDeviations.size} deviations from the JDK, documented")
