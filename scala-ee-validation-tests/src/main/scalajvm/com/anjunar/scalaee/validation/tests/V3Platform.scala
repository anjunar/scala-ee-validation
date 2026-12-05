package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.Validator
import com.anjunar.scalaee.validation.extras.Normalized
import com.anjunar.scalaee.validation.time.*
import V3Corpus.{Case, Holder}

import java.text.Normalizer
import java.time.ZonedDateTime
import java.time.chrono.JapaneseDate
import java.time.temporal.ChronoUnit

// Phase V3's cases of the JVM and the native image: @Normalized, which needs java.text.Normalizer, and JapaneseDate,
// which scala-java-time does not have (ARCHITECTURE.md 4.4, 10.3). Scala.js's V3Platform has none.

final case class JvmV3(
    @Normalized normalized: CharSequence,
    @Normalized(form = Normalizer.Form.NFC) normalizedNfc: CharSequence,
    @Normalized(form = Normalizer.Form.NFKC) normalizedNfkc: CharSequence,
    @Normalized(form = Normalizer.Form.NFD) normalizedNfd: CharSequence,
    @Normalized(form = Normalizer.Form.NFKD) normalizedNfkd: CharSequence,
    @Past pastJapaneseDate: JapaneseDate,
    @PastOrPresent pastOrPresentJapaneseDate: JapaneseDate,
    @Future futureJapaneseDate: JapaneseDate,
    @FutureOrPresent futureOrPresentJapaneseDate: JapaneseDate
)

object V3Platform:
  val name = "jvm"

  private val HV = "hibernate-validator 9.1.4.Final engine/src/test/java/org/hibernate/validator/test/internal/constraintvalidators/"

  private def normalized(property: String, test: String, inputs: (Any, String)*) =
    Case(Holder.Jvm, property, HV + "hv/NormalizedValidatorTest#" + test, inputs.toVector)

  private val Script = "﹤script﹥"

  private def prefix(holder: Holder): String = holder match
    case Holder.Past            => "past"
    case Holder.PastOrPresent   => "pastOrPresent"
    case Holder.Future          => "future"
    case Holder.FutureOrPresent => "futureOrPresent"
    case other                  => throw new IllegalArgumentException(other.toString)

  /** The JVM's cases: NormalizedValidatorTest, and JapaneseDate in the tolerance tests and the edge cases. */
  lazy val cases: Vector[Case] =
    Vector(
      normalized("normalized", "testIsValid", (null, "valid"), "" -> "valid", "foobar" -> "valid", Script -> "valid"),
      normalized("normalized", "testIsValidCharSequence", new Chars("foobar") -> "valid", new Chars(Script) -> "valid"),
      normalized("normalizedNfc", "testIsValidNormalizationStrategyIsNfc", "foobar" -> "valid", Script -> "valid"),
      normalized("normalizedNfkc", "testIsValidNormalizationStrategyIsNfkc", "foobar" -> "valid", Script -> "invalid"),
      normalized("normalizedNfd", "testIsValidNormalizationStrategyIsNfd", "foobar" -> "valid", Script -> "valid"),
      normalized("normalizedNfkd", "testIsValidNormalizationStrategyIsNfkd", "foobar" -> "valid", Script -> "invalid")
    ) ++
      V3Corpus.toleranceCases(dt => Vector("JapaneseDate" -> JapaneseDate.from(dt))).map(c =>
        c.copy(holder = Holder.Jvm, property = prefix(c.holder) + c.property)
      ) ++
      V3Corpus.edgeCases(now => Vector("JapaneseDate" -> Vector(-1L, 0L, 1L).map(d => JapaneseDate.from(now).plus(d, ChronoUnit.DAYS))))
        .map(c => c.copy(holder = Holder.Jvm, property = prefix(c.holder) + c.property))

  def verdict(v: Validator, c: Case, input: Any): Boolean = v.validateValue[JvmV3](c.property, input).isEmpty
