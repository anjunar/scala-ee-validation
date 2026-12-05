package com.anjunar.scalaee.validation.bench

import jakarta.validation.constraints.{Email, Future, FutureOrPresent, Past, PastOrPresent, Pattern}
import org.hibernate.validator.constraints.{CreditCardNumber, EAN, ISBN, LuhnCheck, Mod10Check, Mod11Check, Normalized, URL}
import org.hibernate.validator.constraints.time.{DurationMax, DurationMin}

import java.text.Normalizer
import java.time.*
import java.time.chrono.{HijrahDate, JapaneseDate, MinguoDate, ThaiBuddhistDate}
import scala.compiletime.uninitialized

// The holders of phase V3's cases (tests' V3Corpus.scala and the JVM's V3Platform.scala) with Hibernate Validator's
// constraints: the same properties, declared types and attribute values as tests' V3Holders.scala and JvmV3. Keep the
// two in step.

class HExtrasV3:
  @LuhnCheck(ignoreNonDigitCharacters = false) var luhn: CharSequence                                    = uninitialized
  @LuhnCheck var luhnIgnore: CharSequence                                                                = uninitialized
  @LuhnCheck(startIndex = 3, endIndex = 15) var luhnRange: CharSequence                                  = uninitialized
  @LuhnCheck(startIndex = 3, endIndex = 13, checkDigitIndex = 15) var luhnRangeCheckDigit: CharSequence = uninitialized
  @Mod10Check(ignoreNonDigitCharacters = false) var mod10: CharSequence                                  = uninitialized
  @Mod10Check var mod10Ignore: CharSequence                                                              = uninitialized
  @Mod10Check(startIndex = 3, endIndex = 13) var mod10Range: CharSequence                                = uninitialized
  @Mod10Check(startIndex = 3, endIndex = 13, checkDigitIndex = 15) var mod10RangeExplicit: CharSequence  = uninitialized
  @Mod10Check(startIndex = 3, endIndex = 12, checkDigitIndex = 13) var mod10RangeCheckDigit: CharSequence = uninitialized
  @Mod10Check(startIndex = 5, endIndex = 22) var mod10Ean128: CharSequence                               = uninitialized
  @Mod10Check(multiplier = 4, weight = 9) var mod10Identcode: CharSequence                               = uninitialized
  @Mod10Check(startIndex = 0, endIndex = 12) var mod10Programmatic: CharSequence                         = uninitialized
  @Mod11Check(treatCheck10As = '0', treatCheck11As = '0') var mod11: CharSequence                        = uninitialized
  @Mod11Check(ignoreNonDigitCharacters = true, treatCheck10As = '0', treatCheck11As = '0') var mod11Ignore: CharSequence =
    uninitialized
  @Mod11Check(endIndex = 12, ignoreNonDigitCharacters = true, treatCheck10As = '0', treatCheck11As = 'X',
    processingDirection = Mod11Check.ProcessingDirection.LEFT_TO_RIGHT) var mod11IgnoreCharCheckDigit: CharSequence = uninitialized
  @Mod11Check(treatCheck10As = 'X', treatCheck11As = 'Z') var mod11Chars: CharSequence = uninitialized
  @Mod11Check(treatCheck10As = 'X', treatCheck11As = 'Z', processingDirection = Mod11Check.ProcessingDirection.LEFT_TO_RIGHT)
  var mod11CharsReverse: CharSequence = uninitialized
  @Mod11Check(threshold = Integer.MAX_VALUE, startIndex = 0, endIndex = 12, ignoreNonDigitCharacters = true, treatCheck10As = 'X',
    treatCheck11As = 'P', processingDirection = Mod11Check.ProcessingDirection.LEFT_TO_RIGHT) var mod11Programmatic: CharSequence =
    uninitialized
  @CreditCardNumber var creditCard: CharSequence                                     = uninitialized
  @CreditCardNumber(ignoreNonDigitCharacters = true) var creditCardNonDigits: CharSequence = uninitialized
  @EAN var ean13: CharSequence                                                       = uninitialized
  @EAN(`type` = EAN.Type.EAN8) var ean8: CharSequence                                = uninitialized
  @ISBN(`type` = ISBN.Type.ISBN_10) var isbn10: CharSequence                         = uninitialized
  @ISBN(`type` = ISBN.Type.ISBN_13) var isbn13: CharSequence                         = uninitialized
  @ISBN(`type` = ISBN.Type.ANY) var isbnAny: CharSequence                            = uninitialized

class HMailV3:
  @Email var email: CharSequence                                   = uninitialized
  @Email(regexp = "^((?!\\.org).)*$") var emailNoOrg: CharSequence = uninitialized

class HWebV3:
  @URL var url: CharSequence                                                         = uninitialized
  @URL(protocol = "http") var urlHttp: CharSequence                                  = uninitialized
  @URL(protocol = "file") var urlFile: CharSequence                                  = uninitialized
  @URL(port = 21) var urlPort21: CharSequence                                        = uninitialized
  @URL(host = "foobar.com") var urlHost: CharSequence                                = uninitialized
  @URL(protocol = "http", host = "www.hibernate.org", port = 80) var urlAll: CharSequence = uninitialized
  @URL(regexp = "^http://\\S+[\\.htm|\\.html]{1}$") var urlRegexp: CharSequence      = uninitialized
  @URL(regexp = "^http://\\S+[\\.htm|\\.html]{1}$", flags = Array(Pattern.Flag.CASE_INSENSITIVE))
  var urlRegexpCaseInsensitive: CharSequence = uninitialized

class HDurationsV3:
  @DurationMin(nanos = 100L) var min100ns: Duration                                       = uninitialized
  @DurationMin(nanos = 100L, inclusive = false) var min100nsExclusive: Duration           = uninitialized
  @DurationMin(seconds = 10L) var min10s: Duration                                        = uninitialized
  @DurationMin(days = 1L, hours = 1L, minutes = 1L, seconds = 1L, millis = 1L, nanos = 1L, inclusive = false)
  var minAllExclusive: Duration = uninitialized
  @DurationMax(nanos = 100L) var max100ns: Duration                                       = uninitialized
  @DurationMax(nanos = 100L, inclusive = false) var max100nsExclusive: Duration           = uninitialized
  @DurationMax(seconds = 10L) var max10s: Duration                                        = uninitialized
  @DurationMax(days = 1L, hours = 1L, minutes = 1L, seconds = 1L, millis = 1L, nanos = 1L, inclusive = false)
  var maxAllExclusive: Duration = uninitialized
  @DurationMin(days = 30L, hours = 12L, minutes = 50L) var msgMin: Duration                     = uninitialized
  @DurationMin(days = 30L, hours = 12L, minutes = 50L, inclusive = false) var msgMinExclusive: Duration = uninitialized
  @DurationMin var msgMinZero: Duration                                                         = uninitialized
  @DurationMin(inclusive = false) var msgMinZeroExclusive: Duration                             = uninitialized
  @DurationMax(days = 1L, nanos = 100L) var msgMax: Duration                                    = uninitialized
  @DurationMax(days = 1L, nanos = 100L, inclusive = false) var msgMaxExclusive: Duration        = uninitialized
  @DurationMax var msgMaxZero: Duration                                                         = uninitialized
  @DurationMax(inclusive = false) var msgMaxZeroExclusive: Duration                             = uninitialized

class HPastV3:
  @Past var hijrahDate: HijrahDate             = uninitialized
  @Past var instant: Instant                   = uninitialized
  @Past var localDate: LocalDate               = uninitialized
  @Past var localDateTime: LocalDateTime       = uninitialized
  @Past var localTime: LocalTime               = uninitialized
  @Past var minguoDate: MinguoDate             = uninitialized
  @Past var monthDay: MonthDay                 = uninitialized
  @Past var offsetDateTime: OffsetDateTime     = uninitialized
  @Past var offsetTime: OffsetTime             = uninitialized
  @Past var thaiBuddhistDate: ThaiBuddhistDate = uninitialized
  @Past var year: Year                         = uninitialized
  @Past var yearMonth: YearMonth               = uninitialized
  @Past var zonedDateTime: ZonedDateTime       = uninitialized

class HPastOrPresentV3:
  @PastOrPresent var hijrahDate: HijrahDate             = uninitialized
  @PastOrPresent var instant: Instant                   = uninitialized
  @PastOrPresent var localDate: LocalDate               = uninitialized
  @PastOrPresent var localDateTime: LocalDateTime       = uninitialized
  @PastOrPresent var localTime: LocalTime               = uninitialized
  @PastOrPresent var minguoDate: MinguoDate             = uninitialized
  @PastOrPresent var monthDay: MonthDay                 = uninitialized
  @PastOrPresent var offsetDateTime: OffsetDateTime     = uninitialized
  @PastOrPresent var offsetTime: OffsetTime             = uninitialized
  @PastOrPresent var thaiBuddhistDate: ThaiBuddhistDate = uninitialized
  @PastOrPresent var year: Year                         = uninitialized
  @PastOrPresent var yearMonth: YearMonth               = uninitialized
  @PastOrPresent var zonedDateTime: ZonedDateTime       = uninitialized

class HFutureV3:
  @Future var hijrahDate: HijrahDate             = uninitialized
  @Future var instant: Instant                   = uninitialized
  @Future var localDate: LocalDate               = uninitialized
  @Future var localDateTime: LocalDateTime       = uninitialized
  @Future var localTime: LocalTime               = uninitialized
  @Future var minguoDate: MinguoDate             = uninitialized
  @Future var monthDay: MonthDay                 = uninitialized
  @Future var offsetDateTime: OffsetDateTime     = uninitialized
  @Future var offsetTime: OffsetTime             = uninitialized
  @Future var thaiBuddhistDate: ThaiBuddhistDate = uninitialized
  @Future var year: Year                         = uninitialized
  @Future var yearMonth: YearMonth               = uninitialized
  @Future var zonedDateTime: ZonedDateTime       = uninitialized

class HFutureOrPresentV3:
  @FutureOrPresent var hijrahDate: HijrahDate             = uninitialized
  @FutureOrPresent var instant: Instant                   = uninitialized
  @FutureOrPresent var localDate: LocalDate               = uninitialized
  @FutureOrPresent var localDateTime: LocalDateTime       = uninitialized
  @FutureOrPresent var localTime: LocalTime               = uninitialized
  @FutureOrPresent var minguoDate: MinguoDate             = uninitialized
  @FutureOrPresent var monthDay: MonthDay                 = uninitialized
  @FutureOrPresent var offsetDateTime: OffsetDateTime     = uninitialized
  @FutureOrPresent var offsetTime: OffsetTime             = uninitialized
  @FutureOrPresent var thaiBuddhistDate: ThaiBuddhistDate = uninitialized
  @FutureOrPresent var year: Year                         = uninitialized
  @FutureOrPresent var yearMonth: YearMonth               = uninitialized
  @FutureOrPresent var zonedDateTime: ZonedDateTime       = uninitialized

class HJvmV3:
  @Normalized var normalized: CharSequence                                 = uninitialized
  @Normalized(form = Normalizer.Form.NFC) var normalizedNfc: CharSequence   = uninitialized
  @Normalized(form = Normalizer.Form.NFKC) var normalizedNfkc: CharSequence = uninitialized
  @Normalized(form = Normalizer.Form.NFD) var normalizedNfd: CharSequence   = uninitialized
  @Normalized(form = Normalizer.Form.NFKD) var normalizedNfkd: CharSequence = uninitialized
  @Past var pastJapaneseDate: JapaneseDate                                  = uninitialized
  @PastOrPresent var pastOrPresentJapaneseDate: JapaneseDate                = uninitialized
  @Future var futureJapaneseDate: JapaneseDate                              = uninitialized
  @FutureOrPresent var futureOrPresentJapaneseDate: JapaneseDate            = uninitialized
