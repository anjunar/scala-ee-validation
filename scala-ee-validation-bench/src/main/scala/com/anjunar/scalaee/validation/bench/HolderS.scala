package com.anjunar.scalaee.validation.bench

import jakarta.validation.constraints.*
import org.hibernate.validator.constraints.{CodePointLength, Length, Range, URL, UUID, UniqueElements}

import scala.compiletime.uninitialized

// The holders of the corpus (tests' Corpus.scala) with Hibernate Validator's constraints: the same properties, declared
// types and attribute values as tests' BuiltinHolders.scala. Keep the two in step.

class HBasics:
  @NotNull var notNull: String                  = uninitialized
  @Null var isNull: String                      = uninitialized
  @AssertTrue var assertTrue: java.lang.Boolean = uninitialized
  @AssertFalse var assertFalse: java.lang.Boolean = uninitialized

class HNumbers:
  @Min(10) var min10: Number                                              = uninitialized
  @Max(10) var max10: Number                                              = uninitialized
  @Min(-5) var minNegative: Number                                        = uninitialized
  @Max(9223372036854775807L) var maxLong: Number                          = uninitialized
  @Min(-9223372036854775808L) var minLong: Number                         = uninitialized
  @Max(16777216L) var maxLarge: Number                                    = uninitialized
  @DecimalMin("10.5") var decimalMin: Number                              = uninitialized
  @DecimalMin(value = "10.5", inclusive = false) var decimalMinExclusive: Number = uninitialized
  @DecimalMax("10.5") var decimalMax: Number                              = uninitialized
  @DecimalMax(value = "10.5", inclusive = false) var decimalMaxExclusive: Number = uninitialized
  @DecimalMin("0.1") var decimalMinTenth: Number                          = uninitialized
  @Positive var positive: Number                                          = uninitialized
  @PositiveOrZero var positiveOrZero: Number                              = uninitialized
  @Negative var negative: Number                                          = uninitialized
  @NegativeOrZero var negativeOrZero: Number                              = uninitialized
  @Digits(integer = 3, fraction = 2) var digits: Number                   = uninitialized
  @Digits(integer = 0, fraction = 0) var digitsNone: Number               = uninitialized
  @Range(min = 1, max = 10) var range: Number                             = uninitialized
  @Min(10) var minDouble: Double                                          = 0
  @Max(10) var maxDouble: Double                                          = 0
  @Min(0) var minZeroDouble: Double                                       = 0
  @DecimalMin("10.5") var decimalMinDouble: Double                        = 0
  @Positive var positiveDouble: Double                                    = 0
  @PositiveOrZero var positiveOrZeroDouble: Double                        = 0
  @Negative var negativeDouble: Double                                    = 0
  @NegativeOrZero var negativeOrZeroDouble: Double                        = 0
  @PositiveOrZero var positiveOrZeroFloat: Float                          = 0
  @Digits(integer = 3, fraction = 2) var digitsDouble: Double             = 0

class HTexts:
  @DecimalMin("10.5") var decimalMinText: String                  = uninitialized
  @DecimalMax("10.5") var decimalMaxText: String                  = uninitialized
  @Digits(integer = 3, fraction = 2) var digitsText: String       = uninitialized
  @Size(min = 2, max = 4) var size: String                        = uninitialized
  @NotEmpty var notEmpty: String                                  = uninitialized
  @NotBlank var notBlank: String                                  = uninitialized
  @Length(min = 2, max = 4) var length: String                    = uninitialized
  @CodePointLength(min = 2, max = 4) var codePointLength: String  = uninitialized
  @Pattern(regexp = "[a-z]+\\d?") var pattern: String             = uninitialized
  @Pattern(regexp = "[a-zä]+", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) var patternCaseInsensitive: String = uninitialized
  @Pattern(regexp = "[äö]+", flags = Array(Pattern.Flag.CASE_INSENSITIVE, Pattern.Flag.UNICODE_CASE)) var patternUnicodeCase: String =
    uninitialized
  @Pattern(regexp = "a.+b", flags = Array(Pattern.Flag.DOTALL)) var patternDotAll: String                  = uninitialized
  @Pattern(regexp = "a.b") var patternDot: String                                                         = uninitialized
  @Pattern(regexp = "a b # a comment", flags = Array(Pattern.Flag.COMMENTS)) var patternComments: String   = uninitialized
  @Pattern(regexp = "a.b", flags = Array(Pattern.Flag.UNIX_LINES)) var patternUnixLines: String            = uninitialized
  @Email var email: String                                                                                = uninitialized
  @Email(regexp = ".+@example\\.org") var emailRegexp: String                                             = uninitialized
  @Email(regexp = ".+@example\\.org", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) var emailRegexpCaseInsensitive: String =
    uninitialized
  @URL var url: String                                       = uninitialized
  @URL(protocol = "https") var urlProtocol: String           = uninitialized
  @URL(host = "example.com") var urlHost: String             = uninitialized
  @URL(port = 8080) var urlPort: String                      = uninitialized
  @URL(regexp = "https?://.*\\.org(/.*)?") var urlRegexp: String = uninitialized
  @UUID var uuid: String                                     = uninitialized
  @UUID(allowEmpty = true, allowNil = false, letterCase = UUID.LetterCase.INSENSITIVE) var uuidInsensitive: String = uninitialized
  @UUID(letterCase = UUID.LetterCase.UPPER_CASE) var uuidUpper: String = uninitialized
  @UUID(version = Array(4), variant = Array(2)) var uuidVersion4: String = uninitialized

class HEs2018Texts:
  @Pattern(regexp = "(?s).*^ab$.*", flags = Array(Pattern.Flag.MULTILINE)) var patternMultiline: String = uninitialized

class HContainers:
  @Size(min = 1, max = 2) var sizeList: java.util.List[?]  = uninitialized
  @Size(min = 1, max = 1) var sizeMap: java.util.Map[?, ?] = uninitialized
  @Size(max = 1) var sizeArray: Array[AnyRef]              = uninitialized
  @NotEmpty var notEmptyList: java.util.List[?]            = uninitialized
  @NotEmpty var notEmptyMap: java.util.Map[?, ?]           = uninitialized
  @NotEmpty var notEmptyArray: Array[AnyRef]               = uninitialized
  @UniqueElements var unique: java.util.List[?]            = uninitialized
