package com.anjunar.scalaee.validation.bench

import com.anjunar.scalaee.validation.tests.{Corpus, FloatingPoint, IdnaCorpus, V3Corpus, V3Platform}
import jakarta.validation.{Validation, Validator}
import org.hibernate.validator.HibernateValidator
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import java.time.Clock
import java.util.Locale

/** Writes the conformance suite's golden files from Hibernate Validator 9.1.4 (ARCHITECTURE.md 17.2):
  *
  *   - `builtins-hibernate.txt`: Hibernate's verdict for every input of the corpus, one line each, as
  *     `builtin <property> <index> valid|invalid|error # <the input>`;
  *   - `x2-lines-hibernate.txt`: Hibernate's 68 lines over the X2 fixtures (E-V19), the same as AP0's;
  *   - `shortest-jdk.txt`: the JDK's shortest decimals of `FloatingPoint`'s values, which Hibernate reads;
  *   - `v3-hibernate.txt`: phase V3's verdicts over the cases of `V3Corpus` and the JVM's `V3Platform`, as
  *     `v3 <case key> <n> valid|invalid|error # <the input>` (`V3Corpus.numbered`), then Hibernate's English
  *     messages of the samples that tests' `V3` compares, as `v3msg <name> <message>`;
  *   - `idna-jdk.txt`: `java.net.IDN.toASCII` over `IdnaCorpus`'s domains, as `idna <index> <result>|error`.
  *
  * The argument is the directory to write to, `scala-ee-validation-tests/src/main/golden`.
  */
object Golden:

  def builtinLines(): Vector[String] =
    val v = Oracle.validator()
    for
      c          <- Corpus.cases
      (input, i) <- c.inputs.zipWithIndex
    yield
      val holder: Class[?] = c.holder match
        case Corpus.Holder.Basics     => classOf[HBasics]
        case Corpus.Holder.Numbers    => classOf[HNumbers]
        case Corpus.Holder.Texts      => classOf[HTexts]
        case Corpus.Holder.Containers => classOf[HContainers]
        case Corpus.Holder.Es2018     => classOf[HEs2018Texts]
      val verdict =
        try if v.validateValue(holder.asInstanceOf[Class[Any]], c.property, input).isEmpty then "valid" else "invalid"
        catch case e: Exception => s"error ${e.getClass.getSimpleName}"
      s"builtin ${c.property} $i $verdict # ${Corpus.render(input)}"

  /** Hibernate Validator with the clock and the tolerance of the V3 configuration `config` (none when empty), and with
    * the expression language's message interpolator in English, or without expressions.
    */
  private def v3Validator(config: String, interpolated: Boolean): Validator =
    val c = Validation.byProvider(classOf[HibernateValidator]).configure()
    if interpolated then c.defaultLocale(Locale.ENGLISH) else c.messageInterpolator(new ParameterMessageInterpolator())
    if config.nonEmpty then
      val t     = V3Corpus.timeConfig(config)
      val clock = Clock.fixed(t.reference.toInstant, t.reference.getZone)
      c.clockProvider(() => clock)
      c.temporalValidationTolerance(t.tolerance)
    c.buildValidatorFactory().getValidator

  private def v3Holder(holder: V3Corpus.Holder): Class[Any] =
    val h: Class[?] = holder match
      case V3Corpus.Holder.Extras          => classOf[HExtrasV3]
      case V3Corpus.Holder.Mail            => classOf[HMailV3]
      case V3Corpus.Holder.Web             => classOf[HWebV3]
      case V3Corpus.Holder.Durations       => classOf[HDurationsV3]
      case V3Corpus.Holder.Past            => classOf[HPastV3]
      case V3Corpus.Holder.PastOrPresent   => classOf[HPastOrPresentV3]
      case V3Corpus.Holder.Future          => classOf[HFutureV3]
      case V3Corpus.Holder.FutureOrPresent => classOf[HFutureOrPresentV3]
      case V3Corpus.Holder.Jvm             => classOf[HJvmV3]
    h.asInstanceOf[Class[Any]]

  def v3Lines(): Vector[String] =
    val validators = scala.collection.mutable.Map.empty[String, Validator]
    V3Corpus.numbered(V3Corpus.cases ++ V3Platform.cases).map { (id, c, input, _) =>
      val v = validators.getOrElseUpdate(c.config, v3Validator(c.config, interpolated = false))
      val verdict =
        try if v.validateValue(v3Holder(c.holder), c.property, input).isEmpty then "valid" else "invalid"
        catch case e: Exception => s"error ${e.getClass.getSimpleName}"
      s"v3 $id $verdict # ${Corpus.render(input)}"
    }

  /** The English messages that tests' `V3.messages` compares: the duration messages of Hibernate's tests, and one
    * violation of each check-digit constraint.
    */
  def v3MessageLines(): Vector[String] =
    val v = v3Validator("", interpolated = true)
    def msg(holder: V3Corpus.Holder, property: String, value: Any): String =
      import scala.jdk.CollectionConverters.*
      v.validateValue(v3Holder(holder), property, value).asScala.toVector.map(_.getMessage).sorted.mkString(" | ")
    val durations = V3Corpus.durationMessages.map((property, value, _) => s"v3msg $property ${msg(V3Corpus.Holder.Durations, property, value)}")
    val extras = Vector(
      "luhn"       -> ("luhn", "79927398714"),
      "mod10"      -> ("mod10", "79927398713"),
      "mod11Chars" -> ("mod11Chars", "123458Z"),
      "creditCard" -> ("creditCard", "1234567890123456"),
      "ean8"       -> ("ean8", "12345678"),
      "isbn13"     -> ("isbn13", "978-0-54560-495-7")
    ).map { case (name, (property, value)) => s"v3msg $name ${msg(V3Corpus.Holder.Extras, property, value)}" }
    durations ++ extras

  def idnaLines(): Vector[String] =
    IdnaCorpus.domains.zipWithIndex.map { (d, i) =>
      val ascii =
        try Corpus.render(java.net.IDN.toASCII(d))
        catch case _: IllegalArgumentException => "error"
      s"idna $i $ascii"
    }

  def main(args: Array[String]): Unit =
    val dir = Path.of(args.headOption.getOrElse("scala-ee-validation-tests/src/main/golden"))
    def write(name: String, header: String, lines: Vector[String]): Unit =
      Files.writeString(dir.resolve(name), (Option(header).filter(_.nonEmpty) ++: lines).mkString("", "\n", "\n"), StandardCharsets.UTF_8)
      println(s"golden $name ${lines.size} lines")
    write(
      "builtins-hibernate.txt",
      "# Hibernate Validator 9.1.4.Final's verdicts over the corpus of Corpus.scala; written by the benchmark module's Golden. Do not edit.",
      builtinLines()
    )
    write("x2-lines-hibernate.txt", "", Oracle.lines(Oracle.validator()).map(l => s"x2 $l"))
    write(
      "shortest-jdk.txt",
      s"# The JDK's Double.toString and Float.toString (Java ${System.getProperty("java.version")}) over FloatingPoint's values; written by Golden. Do not edit.",
      FloatingPoint.lines(d => java.math.BigDecimal.valueOf(d), f => new java.math.BigDecimal(java.lang.Float.toString(f)))
    )
    write(
      "v3-hibernate.txt",
      "# Hibernate Validator 9.1.4.Final's verdicts over phase V3's cases (V3Corpus.scala, V3Platform.scala on the JVM) and its " +
        "English messages of tests' V3 samples; written by the benchmark module's Golden. Do not edit.",
      v3Lines() ++ v3MessageLines()
    )
    write(
      "idna-jdk.txt",
      s"# java.net.IDN.toASCII (Java ${System.getProperty("java.version")}) over IdnaCorpus's domains; written by Golden. Do not edit.",
      idnaLines()
    )
