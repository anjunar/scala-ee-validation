package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.{Validator, ValidatorFactory}
import Conformance.check

/** The built-ins against Hibernate Validator's verdicts (ARCHITECTURE.md 17.2, Q-V9): every input of `Corpus` is
  * validated against its property, and the verdict compared with the line `BuiltinsGolden` has for it, which the
  * benchmark module wrote from Hibernate Validator 9.1.4. Where this library decides otherwise on purpose, `Deviations`
  * says so and why; every other difference fails.
  */
object Builtins:

  /** Our verdicts where they differ from Hibernate's on purpose, by `property index`, with the reason (ARCHITECTURE.md
    * 4.4 states each).
    */
  val Deviations: Map[String, (String, String)] =
    val exact     = "4.4: @Min and @Max compare floating point exactly; Hibernate converts the bound to a double"
    val nan       = "4.4: NaN has no sign; Hibernate's validator for Number orders it above zero (Double.compare), its validator for Double does not"
    val wide      = "4.4: a BigDecimal is read exactly; Hibernate's validator for Number reads it as a double, so 1E-400 is zero"
    val zero      = "4.4: -0.0 is zero, as @DecimalMin reads it in both libraries; Hibernate's @Min and sign validators order it below zero (Double.compare)"
    val noDigits  = "4.4: NaN and the infinities have no digits and are invalid; Hibernate throws a ValidationException"
    val equality  = "4.4: @UniqueElements compares with Scala's ==, which equates 1 and 1L and 0.0 and -0.0"
    Map(
      "maxLong 2"              -> ("invalid", exact),
      "positive 12"            -> ("invalid", nan),
      "positiveOrZero 12"      -> ("invalid", nan),
      "positive 22"            -> ("valid", wide),
      "negativeOrZero 22"      -> ("invalid", wide),
      "positiveOrZero 6"       -> ("valid", zero),
      "positiveOrZero 8"       -> ("valid", zero),
      "negative 6"             -> ("invalid", zero),
      "negative 8"             -> ("invalid", zero),
      "minZeroDouble 1"        -> ("valid", zero),
      "positiveOrZeroDouble 2" -> ("valid", zero),
      "negativeDouble 2"       -> ("invalid", zero),
      "positiveOrZeroFloat 2"  -> ("valid", zero),
      "digits 18"              -> ("invalid", noDigits),
      "digits 19"              -> ("invalid", noDigits),
      "digitsDouble 3"         -> ("invalid", noDigits),
      "digitsDouble 4"         -> ("invalid", noDigits),
      "unique 6"               -> ("invalid", equality),
      "unique 8"               -> ("invalid", equality)
    )

  def verdict(v: Validator, c: Corpus.Case, input: Any): String =
    try
      val vs = c.holder match
        case Corpus.Holder.Basics     => v.validateValue[Basics](c.property, input)
        case Corpus.Holder.Numbers    => v.validateValue[Numbers](c.property, input)
        case Corpus.Holder.Texts      => v.validateValue[Texts](c.property, input)
        case Corpus.Holder.Containers => v.validateValue[Containers](c.property, input)
        case Corpus.Holder.Es2018     => v.validateValue[Es2018Texts](c.property, input)
      if vs.isEmpty then "valid" else "invalid"
    catch
      case e: Exception =>
        errors += s"${c.property}: ${e.getClass.getSimpleName}: ${e.getMessage}"
        s"error ${e.getClass.getSimpleName}"

  /** The messages of the exceptions `verdict` turned into `error` lines, for the report of a failed comparison. */
  private val errors = scala.collection.mutable.LinkedHashSet.empty[String]

  /** Our lines in the golden file's form, without its comments. */
  def lines(v: Validator): Vector[String] =
    for
      c          <- Corpus.cases
      (input, i) <- c.inputs.zipWithIndex
    yield s"builtin ${c.property} $i ${verdict(v, c, input)}"

  def run(): Unit =
    val v      = ValidatorFactory.builder.build().validator
    val golden = BuiltinsGolden.lines
    val ours   = lines(v)
    val hv     = golden.map(_.takeWhile(_ != '#').trim)
    val label  = golden.map(l => l.takeWhile(_ != '#').trim.split(' ').take(3).mkString(" ") -> l.dropWhile(_ != '#').drop(2)).toMap
    def key(l: String) = l.split(' ').slice(1, 3).mkString(" ")
    val byKey  = hv.map(l => key(l) -> l.split(' ').drop(3).mkString(" ")).toMap
    // Below ECMAScript 2018, Scala.js cannot compile these patterns: each input fails with V110 (10.3).
    val es2018 = Corpus.cases.filter(_.holder == Corpus.Holder.Es2018).map(_.property).toSet
    val diffs = ours.flatMap { l =>
      val k = key(l)
      val o = l.split(' ').drop(3).mkString(" ")
      if Conformance.platform == "js" && es2018(k.takeWhile(_ != ' ')) then
        Option.when(o != "error ConstraintDeclarationException")(s"$k: expected V110 below ES2018, got $o")
      else byKey.get(k) match
        case None                    => Some(s"$k: not in the golden file")
        case Some(h) if h == o       => None
        case Some(h)                 =>
          Deviations.get(k) match
            case Some((expected, _)) if expected == o => None
            case _                                    => Some(s"$k ${label.getOrElse(s"builtin $k", "")}: hibernate $h, ours $o")
    }
    val unused = Deviations.keySet.filterNot(k => byKey.get(k).exists(h => ours.exists(l => key(l) == k && !l.endsWith(" " + h))))
    check("builtins-golden-complete")(golden.size == ours.size && golden.nonEmpty, s"golden ${golden.size} lines, ours ${ours.size}")
    check("builtins-hibernate")(
      diffs.isEmpty,
      s"${diffs.size} of ${ours.size} differ:\n    " + diffs.mkString("\n    ") +
        errors.take(5).mkString("\n  exceptions:\n    ", "\n    ", "")
    )
    check("builtins-deviations-used")(unused.isEmpty, s"deviations that do not deviate: ${unused.mkString(", ")}")
    println(s"builtins ${ours.size} inputs, ${Deviations.size} deviations from Hibernate on purpose")
