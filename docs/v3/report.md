# Scala EE Validation — Phase V3: time and extras

| | |
|---|---|
| Status | The report of phase V3 (`docs/ARCHITECTURE.md`, 17.1): the modules `scala-ee-validation-time` and `scala-ee-validation-extras`, and `@Email` and `@URL` completed, each against Hibernate Validator's own test vectors (Q-V9). Draft 0.9 of the architecture document folds it in as E-V41 to E-V44, with one new question for the owner (Q-V20) and the proposals of §8. **Decided** on 2026-12-05: the owner accepted Q-V20 as recommended (draft 0.10, §7), and then the proposals of §8 |
| Date | 2026-12-05 |
| Code | `scala-ee-validation-time`, `scala-ee-validation-extras` (new); small changes to `scala-ee-validation` (§6); in `scala-ee-validation-tests` the cases, holders and checks of V3 and two new golden files; in `scala-ee-validation-bench` Hibernate's holders of V3 and the writer of the golden files; `build.sbt`. `spikes/time-tzdb/` is new; `ap0/` is unchanged |
| Evidence | `docs/v3/evidence/`: every output cited here, with the commands in its README |
| References | A bare section number, such as (4.4), is a section of `docs/ARCHITECTURE.md`; a section of this report is written §n; V1's and V2's reports are cited as "V1 §n" and "V2 §n" |
| Built on | Scala EE Reflection revision 13, `master` `0edbb13`, the same artifacts as V1 and V2, with the same checksums (`reflection-artifacts.txt`); Hibernate Validator 9.1.4.Final with Expressly 6.0.0 in the benchmark module only; scala-java-time 2.6.0 on Scala.js |
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load; Oracle GraalVM 25.3.4.1 (Java 25.0.4.1); sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0; Node.js 26.4.0 |

## 1. Result

V3 is built, and its acceptance criterion is met.

| Acceptance criterion (17.1) | Result | |
|---|---|---|
| The ported Hibernate test vectors pass on all three platforms (`@Normalized` on the JVM and native only) | The 903 inputs with the verdict of a Hibernate test pass on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image. On the JVM and native, so do 22 more, of `@Normalized` and `JapaneseDate`. Every verdict equals Hibernate Validator 9.1.4's own, recorded in a golden file: 1,116 inputs, no deviation. That includes the 23 inputs that a Hibernate test judges only for another validator, and the 168 edge cases of this project (§3) | **Met** |

| Content (17.1, 4.4) | Result |
|---|---|
| `-time` | Built: `@Past`, `@PastOrPresent`, `@Future`, `@FutureOrPresent` on every `java.time` type Hibernate accepts, `@DurationMin`, `@DurationMax`, the `ClockProvider` with Hibernate's temporal validation tolerance, an English and a German catalog (§2) |
| `-extras` | Built: `@LuhnCheck`, `@Mod10Check`, `@Mod11Check`, `@CreditCardNumber`, `@EAN`, `@ISBN`, and `@Normalized` on the JVM and native only, with an English and a German catalog (§2) |
| `@Email` completed: Hibernate's algorithm with its own IDNA, full IPv6 literals (4.4, Q-V9) | All 389 of Hibernate's e-mail vectors pass, IPv6 literals included. The IDNA now follows nameprep's prohibited characters and bidirectional rule. Eleven of 56 domains still convert differently from the JDK, because the rest of nameprep needs Unicode's tables. Two of the eleven fail in the JDK; the other nine convert in both, to different ASCII forms. Proposed to the owner as **Q-V20** (§7) and accepted |
| `@URL` with Hibernate's test vectors | All 102 pass. One showed an error of V1's port, fixed (§6) |
| Test vectors, algorithms and translations ported under Apache 2.0, with attribution, nothing linked (Q-V9) | `NOTICE.md` lists every part; nothing of Hibernate is a dependency of a published module (§2) |

The conformance suite grows from 147 to 175 checks and from 353 to 408 lines. Its output is identical on the JVM, on
Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image. Two lines differ, the platform line and one line
that counts the JVM's own cases, and neither is a check. V2's lines are unchanged but for the summary (§5). The core's
`fullLinkJS` growth rose by 708 B gzipped, to +98,597 B, through the IDNA and the two additions to the SPI (§6).

## 2. What V3 built

**Modules (11.1)**, in `build.sbt`, both `projectMatrix` rows for the JVM and Scala.js, in the `Annotated` scope, each
with its catalog generated from `src/main/messages` and the resource that names it to the build check (8.3):

* **`scala-ee-validation-time`**, on Scala.js with scala-java-time 2.6.0:
  * `@Past`, `@PastOrPresent`, `@Future` and `@FutureOrPresent` on `Instant`, `LocalDate`, `LocalDateTime`, `LocalTime`, `MonthDay`, `OffsetDateTime`, `OffsetTime`, `Year`, `YearMonth`, `ZonedDateTime` and every `ChronoLocalDate`. The last covers `HijrahDate`, `MinguoDate` and `ThaiBuddhistDate` everywhere, and `JapaneseDate` on the JVM and native, since scala-java-time lacks it (§5).
  * `@DurationMin` and `@DurationMax` (`days` to `nanos`, `inclusive`). A bound that overflows a `Duration` is V109, where Hibernate throws an `ArithmeticException` at its first use.
  * `ClockProvider`, an extension of the factory (6.6). `ClockProvider.Key` defaults to the system clock in the default zone. `ClockProvider.ToleranceKey` is Hibernate's temporal validation tolerance, zero by default: past constraints compare with now plus it, future ones with now minus it. Also `ClockProvider.of(clock)` and `ClockProvider.fixed(instant, zone)`.
  * The catalog `TimeMessages`. The English messages are Hibernate's. A duration's bound is the parameter `{duration}`, built from units the catalog translates (§4).
* **`scala-ee-validation-extras`**:
  * `@LuhnCheck`, `@Mod10Check` and `@Mod11Check`, with Hibernate's attributes and defaults. `startIndex`, `endIndex`, `checkDigitIndex`, `multiplier`, `weight` and `treatCheck10As` are checked when the metadata is built, V109 (Hibernate: `IllegalArgumentException` from `initialize`).
  * `@CreditCardNumber`, composed of `@LuhnCheck` with `@OverridesAttribute` for `ignoreNonDigitCharacters`, and `@EAN` (`EAN13`, `EAN8`), composed of `@Mod10Check`. Both carry `@ReportAsSingleViolation`, as Hibernate's do. Also `@ISBN` (`ISBN_10`, `ISBN_13`, `ANY`).
  * `@Normalized(form)` in `src/main/scalajvm`: on the JVM and in native images only. Scala.js has no `java.text.Normalizer`.
  * The catalog `ExtrasMessages`. The check-digit validators add `{validatedValue}` to their violation, which Hibernate's messages name with EL.
* Both catalogs are registered like an application's: `ValidatorFactory.builder.messages(TimeMessages, ExtrasMessages)`. The core knows neither module (9.1).

**The core** has four changes (§6):

* `ExtensionKey.withDefault`;
* `MessageFragment`;
* the IDNA's prohibited characters and bidirectional rule;
* the URL's port, read from the first colon.

**The suite (17.2)**:

* `V3Corpus` and the JVM's `V3Platform` hold the vectors of thirteen of Hibernate 9.1.4's test classes as data. `-extras` has Luhn, Mod 10, Mod 11, credit card, EAN-13, EAN-8, ISBN and `Normalized`. `-time` has `DurationMin`, `DurationMax` and the temporal validation tolerance. `@Email` and `@URL` have one class each. Each case names its test method. The file also holds this project's edge cases: per temporal type, now minus its smallest step, now, and now plus it, under each of the four constraints.
* `V3Holders` holds the properties; `V3Platform` holds the JVM's own cases (`@Normalized`, `JapaneseDate`) and none on Scala.js.
* `V3` holds the checks. `IdnaCorpus` holds 56 domains for the IDNA.
* The benchmark module's `HolderV3` declares the same properties with Hibernate's constraints. `Golden` writes `v3-hibernate.txt`, Hibernate's verdicts and messages, and `idna-jdk.txt`, `java.net.IDN.toASCII` over the domains. The suite's build turns both into code (17.2).

**A spike**, `spikes/time-tzdb/`: whether scala-java-time on Scala.js finds the default zone without its time-zone
database (§5).

## 3. The vectors against Hibernate

Each input is checked twice. Its verdict is compared with the one Hibernate's test expects (check `v3-hibernate-tests`)
and with the one Hibernate gives (`v3-hibernate-golden`). A third check, `v3-transcription`, compares the test's
expectation with Hibernate's verdict, so that an error in porting a test shows as a disagreement in the golden file
rather than passing silently.

| Holder | Inputs | Valid | Invalid | Sources |
|---|---|---|---|---|
| `-extras` | 325 | 270 | 55 | `LuhnCheckValidatorTest`, `Mod10CheckValidatorTest`, `Mod11CheckValidatorTest`, `CreditCardNumberValidatorTest`, `EAN13Test`, `EAN8Test`, `ISBNValidatorTest` (120 inputs for ISBN-10 and 124 for ISBN-13, from Hibernate's lists of check digits) |
| `@Email` | 389 | 356 | 33 | `bv/EmailValidatorTest`: its vectors, the generated lengths of local part, labels and domain included |
| `@URL` | 102 | 70 | 32 | `hv/URLValidatorTest`. 23 inputs are rejected only by the test's `RegexpURLValidator`, which is not ported (§8, item 4); for them only Hibernate's own verdict counts |
| `@DurationMin`, `@DurationMax` | 30 | 18 | 12 | `hv/time/DurationMinValidatorTest`, `DurationMaxValidatorTest` |
| The temporal constraints | 236 | 118 | 118 | `bv/time/TemporalValidationToleranceTest`: 80 inputs, each of its four tests with and without tolerance over its entity's ten fields. Also this project's 156 edge cases over 13 types |
| The JVM's own | 34 | 22 | 12 | `hv/NormalizedValidatorTest` (14 inputs). `JapaneseDate` in both of the above: 8 inputs from Hibernate's test and 12 edge cases |

Of the 1,116 inputs, 925 carry the verdict of a Hibernate test, 23 only Hibernate's own verdict, and 168 are this
project's edge cases, whose verdict follows from the constraint. All 1,116 verdicts equal Hibernate's. None of them is a deviation on purpose, unlike the 19 of V1's built-ins (4.4). The
clocks of the temporal cases are fixed, in `Europe/Berlin`, and set on both libraries alike: Hibernate's tests read the
JVM's default zone, which differs between machines.

**What the first runs found**:

* **Two cases of the corpus read the same property.** Several of Hibernate's tests feed one property, and the golden file's lines were keyed by case and index. Fixed by numbering the inputs per property across cases (`V3Corpus.numbered`), on both sides. Of the 38 apparent disagreements, one remained, the next item.
* **V1's URL port read the port from the last colon.** `http://2001:0db8:0a0b:12f0:0000:0000:0000:0001` passed. The JDK's `URLStreamHandler` reads the port from the first colon, fails on `0db8:…`, and Hibernate rejects the value. Fixed in the core (§6).
* **scala-java-time lacks `compareTo` on three chronologies.** The suite did not link on Scala.js: `ChronoLocalDate.compareTo` is missing from `HijrahDate`, `MinguoDate` and `ThaiBuddhistDate`. The comparison now reads the epoch day, which is what `compareTo` compares within one chronology (§5).

**Declarations (V109).** Sixteen bad declarations are rejected when their class's metadata is built:

* `@LuhnCheck`, `@Mod10Check` and `@Mod11Check` with a negative `startIndex` or `endIndex`, an `endIndex` before `startIndex`, or a `checkDigitIndex` inside the range;
* `@Mod10Check` with a negative `multiplier` or `weight`;
* `@Mod11Check` with a `treatCheck10As` that is neither letter nor digit;
* `@DurationMin(days = Long.MaxValue)`.

These are the cases Hibernate's tests `#testInvalidStartIndex`, `#testInvalidEndIndex`, `#testEndIndexLessThanStartIndex`
and `#testInvalidCheckDigitIndex` cover.

**The clock and the cross-property built-ins**:

* `v3-clock-default-system`: without a `ClockProvider`, the system clock applies.
* `v3-time-order-*`: `@GreaterThan` and `@LessThan` compare `LocalDate`, `LocalDateTime`, `Instant`, `ZonedDateTime` and `Duration` in both directions, on every platform. The other value appears in the message in ISO form (`after 2026-12-05T09:15:30Z`). This needs nothing from `-time`: the core compares two `Comparable` values of one class, and the default `ValueFormatter` writes a `java.time` value by its `toString` (§8, item 2).

## 4. Messages

* **English against Hibernate.** Hibernate's duration tests expect eight messages, such as "must be longer than or equal to 30 days 12 hours 50 minutes" and "must be shorter than 0". Hibernate gives the same eight through its EL interpolator, recorded in the golden file, and so does `-time` (check `v3-duration-messages`).
* **`-extras`'s messages.** Six samples (Luhn, Mod 10, Mod 11, credit card, EAN-8, ISBN-13) equal Hibernate's English messages, `{validatedValue}` and `{type}` included (`v3-extras-messages`).
* **German, reviewed.** `-extras` reads, for example, "die Prüfziffer von 79927398714 ist ungültig, die Luhn-Modulo-10-Prüfsumme stimmt nicht". `-time` reads "muss mindestens 30 Tage 12 Stunden 50 Minuten lang sein", "muss kürzer als 1 Tag 100 Nanosekunden sein" and "darf höchstens 0 lang sein". Hibernate's German says "muss größer sein als oder gleich" there, which does not fit a duration. The suite prints every German message (`v3msg de …`) for review; each file's header lists its changes.
* **How a duration becomes a parameter.** Hibernate writes the bound with EL, one conditional per unit, singular or plural. Without EL (8.1), the validator builds the parameter `{duration}` as a `MessageFragment`, a template such as `{days} {scalaee.validation.time.days} {hours} {scalaee.validation.time.hours}`, taking the singular key where a value is 1. The interpolator resolves it in the message's locale, so the units are translated with the message (§6). An exclusive bound with the default message takes the key `….exclusive.message`, as V1 does for the cross-property built-ins (8.1).

## 5. Platforms

* **The suite.** It runs on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image with `--exact-reachability-metadata` and no configuration file: 175 checks pass on each. The outputs are identical apart from the first line (`platform …`) and the line `v3-platform`. That line counts 34 inputs of `@Normalized` and `JapaneseDate` on the JVM and native, and reads "none of its own" on Scala.js. Without the V3 lines, the output equals V2's line for line.
* **`@Normalized`** links only where `java.text.Normalizer` exists: its source is in `src/main/scalajvm`, so `-extras` on Scala.js does not have it. This confirms the assumption of 4.4 **[V]**.
* **scala-java-time 2.6.0** provides `HijrahDate`, `MinguoDate` and `ThaiBuddhistDate` on Scala.js, but not `JapaneseDate`. It also lacks `compareTo(ChronoLocalDate)` on those three, a link error, which the epoch-day comparison avoids (§3).
* **The default zone without the time-zone database.** `-time` depends on scala-java-time, not on scala-java-time-tzdb, which costs a large part of the about 1 MB of 10.3. The spike shows, on Node.js with `TZ=Europe/Berlin`, that without tzdb `ZoneId.systemDefault()`, `Clock.systemDefaultZone()` and `LocalDate.now(Clock.systemDefaultZone())` throw `ZoneRulesException: Unknown time-zone ID: Europe/Berlin`. With tzdb, or with `TZ=UTC`, they work. A browser outside UTC would therefore fail every temporal constraint with the default clock.
* **The fallback.** On Scala.js, `-time`'s default clock now catches that exception once, then takes the zone's current offset from `js.Date`. That gives the same date and time now. The spike compiles `-time`'s own Scala.js source of the clock without tzdb, and it gives `SystemClock[+01:00]` and today's date under `Europe/Berlin`, and `SystemClock[UTC]` under UTC. A fixed offset does not follow a later change of daylight saving time; it is read again at every evaluation. An application that adds tzdb gets the named zone (§8, item 3).

## 6. The core

V3 changes the core in four places, each needed by the modules or found by their vectors:

* **`ExtensionKey.withDefault(name)(default)`**: a key whose value the factory supplies when none is registered. `-time`'s `ClockProvider.Key` defaults to the system clock and `ToleranceKey` to zero, so a factory without them validates dates, as Hibernate does. Before, an unregistered key threw `ValidationException` (6.6), which `ExtensionKey(name)` still does.
* **`MessageFragment(template)`** in the SPI: a message parameter that is itself a template. The interpolator resolves its catalog keys in the message's locale and substitutes its parameters. A fragment is never expanded inside itself, and the expansion is 10 deep at most (8.2). `-time` builds `{duration}` with it (§4). A fragment is built by a validator, never from a validated value, so a value cannot inject keys.
* **The IDNA** of `@Email` follows more of nameprep: the prohibited characters, the bidirectional rule, and the JDK's empty labels and trailing separator (§7).
* **The URL's port** is read from the first colon of `host:port`, as the JDK's `URLStreamHandler` reads it (§3).

**Size.** The program of V1 and V2 (10.3), after `fullLinkJS`:

* The program with validation is 1,936,845 B, 275,255 B gzipped; the one with only Reflection is 176,658 B gzipped. Validation grows it by +98,597 B gzipped, 708 B more than V2, and 15,371 B over the budget of Q-V15 (`size.txt`).
* In `fastLinkJS`, the core's own code grew by 6,510 B over V1, the four changes together, and its generated metadata by 531 B. Everything else is as in V1 (`size-breakdown.txt`, by `ap0/tools/js-breakdown.py`).
* Two first versions were larger and were rewritten:
  * Interpolation removed the fragment from its parameters with `parameters - name`, which linked the immutable maps' removal: +14 KB of `scala.collection`.
  * The IDNA used collection operations on `Array[Int]`.

  Both now use a list and loops; `scala.collection` is back at V1's size.
* `-time` and `-extras` are not linked into that program: an application that does not depend on them does not pay for them.

**The scan.** `forbiddenApiScan` finds nothing in the core's 21 sources and 356 class files. The core still has no
`java.time` and no `java.text`.

## 7. The IDNA and Q-V20

`@Email` converts an internationalised domain to ASCII before it checks its length, as Hibernate does with
`java.net.IDN.toASCII`. Scala.js has no `java.net.IDN`, so the core carries its own IDNA ToASCII on every platform, so
that they agree (4.4) **[D]**. V1's version lower-cased and removed nameprep's table B.1, nothing more.

**What V3 added.** The suite compares the core's ToASCII with the JDK's on 56 domains (`IdnaCorpus`, `idna-jdk.txt`):
Hibernate's IDN vectors, separators, lengths, and nameprep's mapping, normalisation, prohibited characters,
unassigned code points and bidirectional text. Of the 20 differences V1's version showed, V3 removed nine:

* **The prohibited characters** of RFC 3454 tables C.1.2 to C.9 that remain after normalisation: controls, private use, non-characters, surrogates, the line and paragraph separators, the bidirectional controls and others. The characters NFKC maps to others, such as the no-break space (to a space) or `U+0340` (to `U+0300`), are left out. The JDK normalises them before it checks, and accepts them.
* **The bidirectional rule** of section 6. A label with a right-to-left character (table D.1, 34 ranges) has no left-to-right one and begins and ends with a right-to-left one. `aא`, `א1` and `1אב` fail as in the JDK; `אב` converts to `xn--4dbc`.
* **Empty labels** (`a..b`) fail, and a trailing separator stays as a dot (`a.b.`), as in the JDK.

**What remains: eleven documented differences** (`V3.IdnaDeviations`, check `idna-deviations-used`, each with its reason):

* **Table B.2's case folding beyond `Character.toLowerCase`**: `ß` to `ss`, `ς` to `σ`, `İ` to `i` with a dot, `ǅ` to `dž`. Four domains.
* **NFKC**: the ligatures `ﬀ` and `ﬁ`, full-width letters, the Roman numeral `Ⅻ`, and a decomposed `é`. Five domains.
* **Unassigned code points in Unicode 3.2** (table A.1): `U+0378` and `U+1F600`. The JDK fails, and the core converts. Two domains.

In nine of the eleven both convert, to different ASCII forms, and `@Email`'s verdict differs only if the length crosses
255. In the other two the JDK fails. So `user@a͸b.com` is valid here and invalid in Hibernate. `U+1F600` fails
`@Email`'s domain pattern in both. Labels that mix right-to-left text with a left-to-right script other than Latin differ too, since only
the Latin letters stand for table D.2.

**What full agreement would cost.** The JDK carries nameprep in `sun/net/idn/uidna.spp`, 20,730 B (tables A.1, B.1,
B.2, C and D), and normalises with `nfkc.nrm`, 56,032 B (`jdk-idna-data.txt`). The core would need the same data in
its bundle, on every platform, to agree with Hibernate on every domain. That is a multiple of the whole remaining
budget of Q-V15, which V1 already exceeds. The question for the owner:

> **Q-V20.** The core's IDNA (4.4) leaves out what needs Unicode's tables: B.2's case folding, NFKC, Unicode 3.2's unassigned code points, and D.2 beyond the Latin letters. It agrees with the JDK on 45 of 56 domains; of the eleven others, two are accepted here and rejected by Hibernate, and nine convert to another ASCII form. Accept these deviations as documented, carry the tables (tens of KB on every platform), or use `java.net.IDN` on the JVM and in native images and the partial version on Scala.js only?
>
> **Recommendation, accepted by the owner on 2026-12-05** (*"Q-V20 annehmen"*): accept them as documented. The platforms then agree, the size stays, and Hibernate decides otherwise only for domains with unassigned code points or mixed scripts. Using `java.net.IDN` on the JVM would make the JVM and the browser disagree, against 4.4's [D].

## 8. Deviations from the plan

1. **The core changed.** 17.1 plans V3 as two modules. Each of the four changes of §6 is small and general, and each is a proposal **[D]** in draft 0.9. Two came from the modules' needs: a default for an extension, and a parameter that is a template. Two came from the vectors: the IDNA and the URL's port.
2. **No `ValueFormatter` and no `java.time` code for `@GreaterThan` and `@LessThan` in `-time`.** 11.1 and 12.4 list both for `-time`. Neither is needed: the core compares `Comparable` values of one class, and the default formatter writes ISO-8601 by `toString`, on every platform (§3). 11.1 and 12.4 are corrected **[D]**.
3. **`-time`'s default clock falls back to the zone's offset on Scala.js** without tzdb (§5). This is not in the plan; it keeps `-time` usable in a browser without the database **[D]**.
4. **`RegexpURLValidator` is not ported.** Hibernate has two validators for `@URL`: the default, which reads the value with `java.net.URL`, and one by a regular expression that must be configured. V1 ported the default (4.4). Hibernate's URL test runs its vectors through both; the 23 inputs only the second rejects count only against Hibernate's default verdict, which they meet.
5. **`java.util.Date` and `java.util.Calendar`** are not accepted by the temporal constraints. 4.4 names `java.time` types only; Hibernate accepts both.

## 9. Limits

* **The edge cases at now** are this project's own: Hibernate's tests do not probe now minus and plus one step. Hibernate gives the same verdicts on them.
* **The size of `-time` and `-extras`** in a bundle was not measured. `-time` on Scala.js brings scala-java-time, whose cost 10.3 cites. Neither module is in the size program.
* **The fallback clock** was run in the spike and on Node.js only, not in a browser. Its code is `-time`'s own source, compiled as is.
* **The IDNA's corpus** is 56 domains, chosen to probe each part of nameprep. It does not cover every code point.
* **Speed** was not measured: V3's constraints are single-value checks like V1's built-ins, and 17.1 asks for no figure.

## 10. For the owner

* **Q-V20 is decided** (§7): the owner accepted the IDNA's eleven documented differences from the JDK on 2026-12-05, as recommended.
* **The [D]s of draft 0.9 are accepted** (§8), by the owner on 2026-12-05 (*"Alle annehmen"*): the four changes to the core, `-time` without a formatter, the fallback clock on Scala.js, `RegexpURLValidator` not ported, and the temporal constraints without `java.util.Date` and `Calendar`.
* **Next.** Phase V4 (`-property` and the forms of `scalajs-ui`) waits for the Property Framework's resolution engine (17.1). Phase V5 waits for CDI's phase C2. RR-V1, RR-V7 and RR-V8 are still with Reflection.

Nothing is committed: every file of V3 is in the working tree.
