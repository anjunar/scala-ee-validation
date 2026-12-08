# Scala EE Validation

Constraint validation for the Scala EE family. It brings Jakarta Validation's model (constraints, composition, groups, cascading, paths and messages) to Scala 3, with three twists:

* **Property constraints only.** There is no method validation and no class-level validation.
* **Cross-property constraints.** A constraint on a property may read other properties of the same object, and reports on that property's path.
* **One validation on every platform.** The same constraints and messages run on the JVM, in a native image and in the browser through Scala.js. Metadata comes from [Scala EE Reflection](../scala-ee-reflection) at build time; there is no run-time reflection.

```scala
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*

object EndWithinSeason extends PropertyRule[Booking, LocalDate]:
  private val season = dependency(_.season)            // checked by the compiler: name and type
  def isValid(end: LocalDate, in: Snapshot[Booking], context: ConstraintContext) =
    in(season) == null || !end.isAfter(in(season).end)

final case class Booking(
    @NotBlank @Size(max = 80) name: String,
    @NotNull start: LocalDate,
    @NotNull @GreaterThan("start") @Satisfies(EndWithinSeason) end: LocalDate,
    season: Season,
    @Valid addresses: List[Address],
    @Each(Array(new NotBlank(), new Size(max = 30))) tags: List[String]
)

ValidatorFactory.default.validator.validate(booking).all.map(v => v.path.render -> v.message)
```

## Status

**1.0.0 is released** (2026-12-08) and on Maven Central, with the rest of the Scala EE family's first wave: the core, `-time`, `-extras`, `-property`, `-cdi`, the build check and the sbt plugin ([`CHANGELOG.md`](CHANGELOG.md)). From 1.0.0 on the API is checked against the release ([`docs/compatibility.md`](docs/compatibility.md)). `master` is 1.1.0-SNAPSHOT, at **architecture draft 0.21**; it adds to 1.0 without a break.

**Canonical paths** (1.1, Q-V21): every violation carries Scala EE Property's `PropertyPath` beside its `Path`, the key the ORM and a policy use for the same property, and `violations.at(PropertyPath[Order](_.lines.each.quantity))` finds it at every index. A rule may name its dependency by a path, `dependency(PropertyPath[Booking](_.start))`. The core depends on `scala-ee-property-path` for it, which needs Reflection's api only; the forms bundle grows by 2 KB gzipped (architecture 7.2, E-V51).

**The CDI module** (phase V5):

* **`scala-ee-validation-cdi`**, for the JVM and Scala.js, on Scala EE CDI 1.0.0. `ValidationExtension` adds `Validator` and `ValidatorFactory` as `@ApplicationScoped` beans, unless the application produces its own. Validator classes named in `validatedByClass` are injected and destroyed with the factory. A `LocaleResolver`, `MessageCatalog` and the other SPIs are taken from beans, since 1.1 a `ValueAccess` too, and a `ValidatorFactoryCustomizer` bean can set the rest.
* **Tested** in CDI's test kit: 24 checks pass on the JVM and on Node.js.

**Live validation for the Property Framework** (phase V4):

* **`scala-ee-validation-property`**, for the JVM and Scala.js, on Scala EE Property 1.0.0. `PropertyValueAccess` reads properties through Property's logical model, so that `@NotBlank` on `val title: Property[String]` sees the `String`, and `@Size` and `@Each` on a `ListProperty` see its elements.
* **`LiveValidation(form, validator)`** observes a form's holders and those of the objects `@Valid` reaches, and gives `violations(_.field)`, `messages(_.field)` and `isValid` as properties. A change re-runs the changed property's constraints and the cross-property constraints that depend on it, nothing else. `unobserved` lists plain `var`s and unstable holders; `revalidate()` covers them. Since 1.1 it takes an injected `Validator` (9.4).
* **A-V7 holds.** The suite `scala-ee-validation-property-tests` passes 82 checks on the JVM and on Node.js (74 in 1.0). After each of 400 random changes, single and batched, the live violations equal one `validate` call.

```scala
val factory = ValidatorFactory.builder.valueAccess(PropertyValueAccess.default).build()
val live    = LiveValidation(form, factory.validator)   // FailFast.FirstPerProperty by default
live.messages(_.title)                                    // ReadOnlyListProperty[String]
```

**Phase V3, time and extras** (2026-12-05), was built on architecture draft 0.12 ([`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)). V3's report is [`docs/v3/report.md`](docs/v3/report.md):

* **`scala-ee-validation-time`**: `@Past`, `@PastOrPresent`, `@Future` and `@FutureOrPresent` on the `java.time` types, `@DurationMin` and `@DurationMax`, and a `ClockProvider` with Hibernate's temporal validation tolerance. On Scala.js it uses scala-java-time.
* **`scala-ee-validation-extras`**: `@LuhnCheck`, `@Mod10Check`, `@Mod11Check`, `@CreditCardNumber`, `@EAN`, `@ISBN`, and `@Normalized` on the JVM and in native images.
* **Against Hibernate Validator.** The test vectors of thirteen of Hibernate's test classes pass on the JVM, on Node.js and as a native image. All 1,116 verdicts, this project's edge cases included, equal Hibernate Validator 9.1.4's. `@Email` and `@URL` are complete. The messages equal Hibernate's in English, and the German ones are reviewed.
* **The e-mail check's IDNA** differs from the JDK on 11 of 56 domains, where full agreement would need Unicode's tables in every bundle; the owner accepted that as documented (Q-V20).
* **Decided.** The owner accepted the decisions V3 proposes (report §8); nothing of V3 is open.
* **On Scala EE Reflection 1.0.** Validation builds on Reflection 1.0.0-SNAPSHOT, with its code unchanged and the suite's output identical to V3's on every platform ([`docs/reflection-1.0/report.md`](docs/reflection-1.0/report.md)).
* **Next.** The siblings' answers are in [`docs/siblings/2026-12-05.md`](docs/siblings/2026-12-05.md).

The two modules are optional, and each brings its catalog, which a factory registers like an application's:

```scala
import com.anjunar.scalaee.validation.time.{ClockProvider, TimeMessages}
import com.anjunar.scalaee.validation.extras.ExtrasMessages

val factory = ValidatorFactory.builder
  .messages(TimeMessages, ExtrasMessages)
  .extension(ClockProvider.Key, ClockProvider.fixed(instant, zone))   // optional: the system clock by default
  .build()
```

**Phase V2, the build** ([`docs/v2/report.md`](docs/v2/report.md)), built the sbt plugin `sbt-scala-ee-validation`, the generated catalogs and the build check `validationCheck`. The check reports V101 to V301 with source positions, each in a scripted test; it takes about half a second for 101 classes. A cross-built module passes V111 with ES2018 and fails below it, as Node.js does. The include list planned for Reflection's `Annotated` scope cannot work; the check reports those classes as errors instead, which the owner accepted (Q-V19). RR-V1 is requested from Scala EE Reflection ([`docs/v2/rr-v1.md`](docs/v2/rr-v1.md)).

**Phase V1, the core** ([`docs/v1/report.md`](docs/v1/report.md)), implements sections 4 to 8 on the JVM, as a native image and on Scala.js, with an English and a German catalog. Its suite of 147 checks gives identical output on all three platforms; X2 gives Hibernate's 68 lines; the built-ins agree with Hibernate Validator 9.1.4 on 668 inputs but for nineteen deliberate deviations; steady state is 0.65 to 1.20× Hibernate. The owner accepted it with two values as measured, both of which depend on Reflection: the bundle size (97.7 KB gzipped, 14.5 KB over the budget, RR-V7) and `Booking`'s cold metadata (8.7 to 11.0 ms against 5 ms, RR-V8).

The proof of concept AP0 (section 16) came before V1. Its report is [`docs/ap0/report.md`](docs/ap0/report.md), and its re-run against Reflection revision 13 is [`docs/ap0/rerun.md`](docs/ap0/rerun.md).

## Building

The build consumes Scala EE Reflection 1.0.1, Property 1.0.0 and CDI 1.0.0 from Maven Central ([`docs/release.md`](docs/release.md) section 3) (`ap0/` and `spikes/` keep 0.1.0-SNAPSHOT, revision 13, which their evidence records). With sbt 2.1:

* `sbt scalaEeValidationTests/run` and `sbt scalaEeValidationTestsJS/run`: the conformance suite on the JVM and on Node.js;
* `sbt scalaEeValidationPropertyTests/run` and `sbt scalaEeValidationPropertyTestsJS/run`: V4's suite of live validation on the JVM and on Node.js;
* `sbt scalaEeValidationCdiTests/run` and `sbt scalaEeValidationCdiTestsJS/run`: V5's suite in CDI's test kit on the JVM and on Node.js;
* `sbt "bench/runMain com.anjunar.scalaee.validation.bench.Golden"`: the suite's golden files, written again from Hibernate Validator and the JDK;
* `sbt forbiddenApiScan`: the scan of the core;
* `sbt bench/run`: the benchmark against Hibernate Validator;
* `sbt plugin/scripted`: the scripted tests of the sbt plugin (phase V2). They publish the core (JVM and Scala.js), the check and the plugin to the local Ivy repository first, and need Node.js for the cross-built test;
* `sbt regexGate/run` and `sbt regexOracleJS/run`: the oracle of V111, the check's verdicts on its patterns against Scala.js's own (`docs/v2/tools/regex-oracle.py`).
* `scripts/verify-compatibility.sh` (Git Bash): MiMa and TASTy-MiMa of the libraries and the plugin against the baselines of `project/compatibility-baselines.txt` ([`docs/compatibility.md`](docs/compatibility.md)); CI (`.github/workflows/ci.yml`) runs it and the checks above.

The native image and the size measurements are described in [`docs/v1/evidence/README.md`](docs/v1/evidence/README.md), and V3's runs in [`docs/v3/evidence/README.md`](docs/v3/evidence/README.md).

## Repository layout

| Path | What it is |
|---|---|
| `scala-ee-validation/` | The core (phase V1): annotations, the built-in constraints and their validators, the engine, metadata, results, messages and the SPIs; JVM and Scala.js |
| `scala-ee-validation-time/` | The temporal constraints and `@DurationMin`, `@DurationMax` (phase V3); JVM and Scala.js |
| `scala-ee-validation-extras/` | The check-digit constraints and `@Normalized`, which is in the JVM's sources only (phase V3) |
| `scala-ee-validation-property/` | The Property Framework's logical values and live validation (phase V4): `PropertyValueAccess`, `LiveValidation`; JVM and Scala.js |
| `scala-ee-validation-property-tests/` | Not published: V4's suite, one program for the JVM and Node.js |
| `scala-ee-validation-cdi/` | Bean Validation's CDI integration with Scala EE CDI (phase V5): `ValidationExtension`, managed validators; JVM and Scala.js |
| `scala-ee-validation-cdi-tests/` | Not published: V5's suite in CDI's test kit, one program for the JVM and Node.js |
| `scala-ee-validation-tests/` | The conformance suite, one program for the JVM, Node.js and native images, with its golden files and message catalogs |
| `scala-ee-validation-check/` | The build check's program (phase V2): run by the plugin in a forked JVM over a module's class path |
| `sbt-scala-ee-validation/` | The sbt plugin (phase V2): catalogs, `validationCheck`; its catalog generator in `src/main/generator`, which this build's metabuild compiles too; its scripted tests in `src/sbt-test` |
| `scala-ee-validation-bench/` | Not published: the benchmark against Hibernate Validator, the writer of the golden files with Hibernate's holders of V1 and V3, the size programs (`size/`) and the oracle of V111 (`regex/`) |
| `project/` | The suite's generators (the catalogs through the plugin's generator) and the forbidden-API scan |
| `NOTICE.md` | What is derived from Hibernate Validator (Apache 2.0) |
| `docs/ARCHITECTURE.md` | The architecture and specification |
| `docs/v1/report.md` | The report of phase V1; its evidence (E-V32 to E-V35) in `docs/v1/evidence/`, its scripts in `docs/v1/tools/` |
| `docs/v2/report.md` | The report of phase V2; its evidence in `docs/v2/evidence/`, its script in `docs/v2/tools/`, the request RR-V1 to Scala EE Reflection in `docs/v2/rr-v1.md` |
| `docs/v3/report.md` | The report of phase V3; its evidence (E-V41 to E-V44) in `docs/v3/evidence/` |
| `docs/reflection-1.0/report.md` | The move to Scala EE Reflection 1.0.0-SNAPSHOT; its evidence (E-V45 to E-V47) in `docs/reflection-1.0/evidence/`, its scripts in `docs/reflection-1.0/tools/` |
| `docs/siblings/2026-12-05.md` | What Validation asked of Scala EE Reflection, Property and CDI after V3, and their answers |
| `docs/evidence/` | Output of the experiments behind the document (E-V1 to E-V16), with commands and versions |
| `docs/ap0/report.md` | The report of the proof of concept AP0: results, deviations from the draft, proposals |
| `docs/ap0/rerun.md` | AP0's re-run against Reflection revision 13 |
| `docs/ap0/evidence/` | Output of AP0's runs (E-V17 to E-V26) and, in `rerun/`, of its re-run (E-V27 to E-V31), with commands and versions |
| `ap0/` | sbt build of AP0, a prototype: the engine (`core`), the conformance suite (`suite`), the Hibernate oracle (`oracle`), the benchmark (`bench`) and the size programs (`size`); JVM, Scala.js and native image |
| `spikes/annotated-include/` | sbt build: whether `reflectionInclude` makes Reflection describe a class in the `Annotated` scope (it does not; 13.3) |
| `spikes/time-tzdb/` | sbt build: whether scala-java-time on Scala.js finds the default zone without its time-zone database (it does not), and `-time`'s fallback (10.3) |
| `spikes/constraint-probe/` | sbt build: what a validator sees through Reflection's API, with a tiny validation walk, on the JVM, Node.js and as a native image |
| `spikes/platform-js/` | scala-cli probes: which Java APIs a validator may use on Scala.js |
| `spikes/typed-dependencies/` | scala-cli spike: compile-time checked dependencies of cross-property rules |
| `spikes/usage-count/` | Counts how anjunar uses Jakarta Validation today (read only) |

The spikes are experiments, and AP0 is a prototype: neither is the product, and nothing in them is reused without review.

## Licence

MIT ([LICENSE](LICENSE)), as every member of the Scala EE family. What is derived from Hibernate Validator stays under the Apache License 2.0 ([LICENSE-APACHE-2.0](LICENSE-APACHE-2.0)); [NOTICE.md](NOTICE.md) lists it. Releasing: [docs/release.md](docs/release.md).
