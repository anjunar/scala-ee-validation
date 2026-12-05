package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.constraints.{Email, Pattern, URL}
import com.anjunar.scalaee.validation.extras.*
import com.anjunar.scalaee.validation.time.*

import java.time.*
import java.time.chrono.{HijrahDate, MinguoDate, ThaiBuddhistDate}

// The holders of phase V3's cases (V3Corpus.scala) with this project's constraints. The benchmark module's HolderV3
// declares the same properties with Hibernate Validator's constraints, the same attribute values and declared types;
// keep the two in step. Each attribute list is the one of the Hibernate test that V3Corpus names for the property.

final case class ExtrasV3(
    @LuhnCheck(ignoreNonDigitCharacters = false) luhn: CharSequence,
    @LuhnCheck luhnIgnore: CharSequence,
    @LuhnCheck(startIndex = 3, endIndex = 15) luhnRange: CharSequence,
    @LuhnCheck(startIndex = 3, endIndex = 13, checkDigitIndex = 15) luhnRangeCheckDigit: CharSequence,
    @Mod10Check(ignoreNonDigitCharacters = false) mod10: CharSequence,
    @Mod10Check mod10Ignore: CharSequence,
    @Mod10Check(startIndex = 3, endIndex = 13) mod10Range: CharSequence,
    @Mod10Check(startIndex = 3, endIndex = 13, checkDigitIndex = 15) mod10RangeExplicit: CharSequence,
    @Mod10Check(startIndex = 3, endIndex = 12, checkDigitIndex = 13) mod10RangeCheckDigit: CharSequence,
    @Mod10Check(startIndex = 5, endIndex = 22) mod10Ean128: CharSequence,
    @Mod10Check(multiplier = 4, weight = 9) mod10Identcode: CharSequence,
    @Mod10Check(startIndex = 0, endIndex = 12) mod10Programmatic: CharSequence,
    @Mod11Check(treatCheck10As = '0', treatCheck11As = '0') mod11: CharSequence,
    @Mod11Check(ignoreNonDigitCharacters = true, treatCheck10As = '0', treatCheck11As = '0') mod11Ignore: CharSequence,
    @Mod11Check(endIndex = 12, ignoreNonDigitCharacters = true, treatCheck10As = '0', treatCheck11As = 'X',
      processingDirection = Mod11Check.ProcessingDirection.LEFT_TO_RIGHT) mod11IgnoreCharCheckDigit: CharSequence,
    @Mod11Check(treatCheck10As = 'X', treatCheck11As = 'Z') mod11Chars: CharSequence,
    @Mod11Check(treatCheck10As = 'X', treatCheck11As = 'Z', processingDirection = Mod11Check.ProcessingDirection.LEFT_TO_RIGHT)
    mod11CharsReverse: CharSequence,
    @Mod11Check(threshold = Int.MaxValue, startIndex = 0, endIndex = 12, ignoreNonDigitCharacters = true, treatCheck10As = 'X',
      treatCheck11As = 'P', processingDirection = Mod11Check.ProcessingDirection.LEFT_TO_RIGHT) mod11Programmatic: CharSequence,
    @CreditCardNumber creditCard: CharSequence,
    @CreditCardNumber(ignoreNonDigitCharacters = true) creditCardNonDigits: CharSequence,
    @EAN ean13: CharSequence,
    @EAN(`type` = EAN.Type.EAN8) ean8: CharSequence,
    @ISBN(`type` = ISBN.Type.ISBN_10) isbn10: CharSequence,
    @ISBN(`type` = ISBN.Type.ISBN_13) isbn13: CharSequence,
    @ISBN(`type` = ISBN.Type.ANY) isbnAny: CharSequence
)

final case class MailV3(
    @Email email: CharSequence,
    @Email(regexp = "^((?!\\.org).)*$") emailNoOrg: CharSequence
)

final case class WebV3(
    @URL url: CharSequence,
    @URL(protocol = "http") urlHttp: CharSequence,
    @URL(protocol = "file") urlFile: CharSequence,
    @URL(port = 21) urlPort21: CharSequence,
    @URL(host = "foobar.com") urlHost: CharSequence,
    @URL(protocol = "http", host = "www.hibernate.org", port = 80) urlAll: CharSequence,
    @URL(regexp = "^http://\\S+[\\.htm|\\.html]{1}$") urlRegexp: CharSequence,
    @URL(regexp = "^http://\\S+[\\.htm|\\.html]{1}$", flags = Array(Pattern.Flag.CASE_INSENSITIVE)) urlRegexpCaseInsensitive: CharSequence
)

final case class DurationsV3(
    @DurationMin(nanos = 100) min100ns: Duration,
    @DurationMin(nanos = 100, inclusive = false) min100nsExclusive: Duration,
    @DurationMin(seconds = 10) min10s: Duration,
    @DurationMin(days = 1, hours = 1, minutes = 1, seconds = 1, millis = 1, nanos = 1, inclusive = false) minAllExclusive: Duration,
    @DurationMax(nanos = 100) max100ns: Duration,
    @DurationMax(nanos = 100, inclusive = false) max100nsExclusive: Duration,
    @DurationMax(seconds = 10) max10s: Duration,
    @DurationMax(days = 1, hours = 1, minutes = 1, seconds = 1, millis = 1, nanos = 1, inclusive = false) maxAllExclusive: Duration,
    @DurationMin(days = 30, hours = 12, minutes = 50) msgMin: Duration,
    @DurationMin(days = 30, hours = 12, minutes = 50, inclusive = false) msgMinExclusive: Duration,
    @DurationMin msgMinZero: Duration,
    @DurationMin(inclusive = false) msgMinZeroExclusive: Duration,
    @DurationMax(days = 1, nanos = 100) msgMax: Duration,
    @DurationMax(days = 1, nanos = 100, inclusive = false) msgMaxExclusive: Duration,
    @DurationMax msgMaxZero: Duration,
    @DurationMax(inclusive = false) msgMaxZeroExclusive: Duration
)

final case class PastV3(
    @Past hijrahDate: HijrahDate, @Past instant: Instant, @Past localDate: LocalDate, @Past localDateTime: LocalDateTime,
    @Past localTime: LocalTime, @Past minguoDate: MinguoDate, @Past monthDay: MonthDay, @Past offsetDateTime: OffsetDateTime,
    @Past offsetTime: OffsetTime, @Past thaiBuddhistDate: ThaiBuddhistDate, @Past year: Year, @Past yearMonth: YearMonth,
    @Past zonedDateTime: ZonedDateTime
)

final case class PastOrPresentV3(
    @PastOrPresent hijrahDate: HijrahDate, @PastOrPresent instant: Instant, @PastOrPresent localDate: LocalDate,
    @PastOrPresent localDateTime: LocalDateTime, @PastOrPresent localTime: LocalTime, @PastOrPresent minguoDate: MinguoDate,
    @PastOrPresent monthDay: MonthDay, @PastOrPresent offsetDateTime: OffsetDateTime, @PastOrPresent offsetTime: OffsetTime,
    @PastOrPresent thaiBuddhistDate: ThaiBuddhistDate, @PastOrPresent year: Year, @PastOrPresent yearMonth: YearMonth,
    @PastOrPresent zonedDateTime: ZonedDateTime
)

final case class FutureV3(
    @Future hijrahDate: HijrahDate, @Future instant: Instant, @Future localDate: LocalDate, @Future localDateTime: LocalDateTime,
    @Future localTime: LocalTime, @Future minguoDate: MinguoDate, @Future monthDay: MonthDay,
    @Future offsetDateTime: OffsetDateTime, @Future offsetTime: OffsetTime, @Future thaiBuddhistDate: ThaiBuddhistDate,
    @Future year: Year, @Future yearMonth: YearMonth, @Future zonedDateTime: ZonedDateTime
)

final case class FutureOrPresentV3(
    @FutureOrPresent hijrahDate: HijrahDate, @FutureOrPresent instant: Instant, @FutureOrPresent localDate: LocalDate,
    @FutureOrPresent localDateTime: LocalDateTime, @FutureOrPresent localTime: LocalTime,
    @FutureOrPresent minguoDate: MinguoDate, @FutureOrPresent monthDay: MonthDay,
    @FutureOrPresent offsetDateTime: OffsetDateTime, @FutureOrPresent offsetTime: OffsetTime,
    @FutureOrPresent thaiBuddhistDate: ThaiBuddhistDate, @FutureOrPresent year: Year, @FutureOrPresent yearMonth: YearMonth,
    @FutureOrPresent zonedDateTime: ZonedDateTime
)

// Attribute values that cannot be right: each is V109 when the metadata of its class is built (Hibernate throws an
// IllegalArgumentException from `initialize`: LuhnCheckValidatorTest, Mod10CheckValidatorTest, Mod11CheckValidatorTest
// #testInvalidStartIndex, #testInvalidEndIndex, #testEndIndexLessThanStartIndex, #testInvalidCheckDigitIndex). One
// class each, since one bad declaration stops its class's metadata.

final case class BadLuhnStart(@LuhnCheck(startIndex = -1) value: String)
final case class BadLuhnEnd(@LuhnCheck(endIndex = -1) value: String)
final case class BadLuhnRange(@LuhnCheck(startIndex = 5, endIndex = 0) value: String)
final case class BadLuhnCheckDigit(@LuhnCheck(startIndex = 0, endIndex = 10, checkDigitIndex = 5) value: String)
final case class BadMod10Start(@Mod10Check(startIndex = -1) value: String)
final case class BadMod10End(@Mod10Check(endIndex = -1) value: String)
final case class BadMod10Range(@Mod10Check(startIndex = 5, endIndex = 0) value: String)
final case class BadMod10CheckDigit(@Mod10Check(startIndex = 0, endIndex = 10, checkDigitIndex = 5) value: String)
final case class BadMod10Multiplier(@Mod10Check(multiplier = -1) value: String)
final case class BadMod10Weight(@Mod10Check(weight = -1) value: String)
final case class BadMod11Start(@Mod11Check(startIndex = -1) value: String)
final case class BadMod11End(@Mod11Check(endIndex = -1) value: String)
final case class BadMod11Range(@Mod11Check(startIndex = 5, endIndex = 0) value: String)
final case class BadMod11CheckDigit(@Mod11Check(startIndex = 0, endIndex = 10, checkDigitIndex = 5) value: String)
final case class BadMod11Treat10(@Mod11Check(treatCheck10As = '-') value: String)
final case class BadDurationMin(@DurationMin(days = Long.MaxValue) value: Duration)

/** `@GreaterThan` and `@LessThan` between java.time values (5.2, with `-time` on Scala.js): the other value in the message. */
final case class TimeOrder(
    startDate: LocalDate,
    @com.anjunar.scalaee.validation.constraints.GreaterThan("startDate", message = "after {propertyValue}") endDate: LocalDate,
    startDateTime: LocalDateTime,
    @com.anjunar.scalaee.validation.constraints.GreaterThan("startDateTime", orEqual = true, message = "from {propertyValue}")
    endDateTime: LocalDateTime,
    startInstant: Instant,
    @com.anjunar.scalaee.validation.constraints.GreaterThan("startInstant", message = "after {propertyValue}") endInstant: Instant,
    startZoned: ZonedDateTime,
    @com.anjunar.scalaee.validation.constraints.GreaterThan("startZoned", message = "after {propertyValue}") endZoned: ZonedDateTime,
    limit: Duration,
    @com.anjunar.scalaee.validation.constraints.LessThan("limit", message = "below {propertyValue}") spent: Duration,
    @Past birthday: LocalDate
)
