package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.constraints.*

// The holders of the corpus (Corpus.scala) with our constraints. The benchmark module's HolderS declares the same
// properties with Hibernate Validator's constraints and the same declared types; keep the two in step.

final case class Basics(
    @NotNull notNull: String,
    @Null isNull: String,
    @AssertTrue assertTrue: java.lang.Boolean,
    @AssertFalse assertFalse: java.lang.Boolean
)

final case class Numbers(
    @Min(10) min10: Number,
    @Max(10) max10: Number,
    @Min(-5) minNegative: Number,
    @Max(Long.MaxValue) maxLong: Number,
    @Min(Long.MinValue) minLong: Number,
    @Max(16777216L) maxLarge: Number,
    @DecimalMin("10.5") decimalMin: Number,
    @DecimalMin(value = "10.5", inclusive = false) decimalMinExclusive: Number,
    @DecimalMax("10.5") decimalMax: Number,
    @DecimalMax(value = "10.5", inclusive = false) decimalMaxExclusive: Number,
    @DecimalMin("0.1") decimalMinTenth: Number,
    @Positive positive: Number,
    @PositiveOrZero positiveOrZero: Number,
    @Negative negative: Number,
    @NegativeOrZero negativeOrZero: Number,
    @Digits(integer = 3, fraction = 2) digits: Number,
    @Digits(integer = 0, fraction = 0) digitsNone: Number,
    @Range(min = 1, max = 10) range: Number,
    @Min(10) minDouble: Double,
    @Max(10) maxDouble: Double,
    @Min(0) minZeroDouble: Double,
    @DecimalMin("10.5") decimalMinDouble: Double,
    @Positive positiveDouble: Double,
    @PositiveOrZero positiveOrZeroDouble: Double,
    @Negative negativeDouble: Double,
    @NegativeOrZero negativeOrZeroDouble: Double,
    @PositiveOrZero positiveOrZeroFloat: Float,
    @Digits(integer = 3, fraction = 2) digitsDouble: Double
)

final case class Texts(
    @DecimalMin("10.5") decimalMinText: String,
    @DecimalMax("10.5") decimalMaxText: String,
    @Digits(integer = 3, fraction = 2) digitsText: String,
    @Size(min = 2, max = 4) size: String,
    @NotEmpty notEmpty: String,
    @NotBlank notBlank: String,
    @Length(min = 2, max = 4) length: String,
    @CodePointLength(min = 2, max = 4) codePointLength: String,
    @Pattern("[a-z]+\\d?") pattern: String,
    @Pattern("[a-zä]+", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) patternCaseInsensitive: String,
    @Pattern("[äö]+", flags = Array(Pattern.Flag.CASE_INSENSITIVE, Pattern.Flag.UNICODE_CASE)) patternUnicodeCase: String,
    @Pattern("a.+b", flags = Array(Pattern.Flag.DOTALL)) patternDotAll: String,
    @Pattern("a.b") patternDot: String,
    @Pattern("a b # a comment", flags = Array(Pattern.Flag.COMMENTS)) patternComments: String,
    @Pattern("a.b", flags = Array(Pattern.Flag.UNIX_LINES)) patternUnixLines: String,
    @Email email: String,
    @Email(regexp = ".+@example\\.org") emailRegexp: String,
    @Email(regexp = ".+@example\\.org", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) emailRegexpCaseInsensitive: String,
    @URL url: String,
    @URL(protocol = "https") urlProtocol: String,
    @URL(host = "example.com") urlHost: String,
    @URL(port = 8080) urlPort: String,
    @URL(regexp = "https?://.*\\.org(/.*)?") urlRegexp: String,
    @UUID uuid: String,
    @UUID(allowEmpty = true, allowNil = false, letterCase = UUID.LetterCase.INSENSITIVE) uuidInsensitive: String,
    @UUID(letterCase = UUID.LetterCase.UPPER_CASE) uuidUpper: String,
    @UUID(version = Array(4), variant = Array(2)) uuidVersion4: String
)

/** The patterns that need ECMAScript 2018 on Scala.js (10.3). */
final case class Es2018Texts(@Pattern("(?s).*^ab$.*", flags = Array(Pattern.Flag.MULTILINE)) patternMultiline: String)

final case class Containers(
    @Size(min = 1, max = 2) sizeList: java.util.List[?],
    @Size(min = 1, max = 1) sizeMap: java.util.Map[?, ?],
    @Size(max = 1) sizeArray: Array[AnyRef],
    @NotEmpty notEmptyList: java.util.List[?],
    @NotEmpty notEmptyMap: java.util.Map[?, ?],
    @NotEmpty notEmptyArray: Array[AnyRef],
    @UniqueElements unique: java.util.List[?]
)
