# Scala EE Validation — Phase V1: the core

| | |
|---|---|
| Status | The report of phase V1 (`docs/ARCHITECTURE.md`, 17.1): sections 4 to 8 in the core module `scala-ee-validation`, on the JVM, as a native image and on Scala.js, with the built-in catalog. Draft 0.5 of the architecture document folds it in as E-V32 to E-V35, with three new questions for the owner (Q-V16 to Q-V18) and two requirements on Reflection (RR-V7, RR-V8). **Decided** on 2026-12-04: the owner accepted Q-V16 to Q-V18 as recommended (draft 0.6, §7) |
| Date | 2026-12-04 |
| Code | `scala-ee-validation` (the core), `scala-ee-validation-tests` (the conformance suite), `scala-ee-validation-bench` (the benchmark, the golden files and the size programs), `project/` (the catalog generator and the forbidden-API scan), `build.sbt`. `ap0/` and `spikes/` are unchanged |
| Evidence | `docs/v1/evidence/`: every output cited here, with the commands and versions in its README. Scripts in `docs/v1/tools/` |
| References | A bare section number, such as (9.2), is a section of `docs/ARCHITECTURE.md`; a section of this report is written §n; AP0's reports are cited as "report §n" and "rerun §n" |
| Built on | Scala EE Reflection revision 13, `master` `0edbb13`, as AP0's re-run published it to the local Ivy repository, with the same checksums (`reflection-artifacts.txt`); Hibernate Validator 9.1.4.Final in the benchmark module only |
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load; Oracle GraalVM 25.3.4.1 (Java 25.0.4.1); sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0; Node.js 26.4.0 |

---

## 1. Result

**V1 built the core, and it gives the same results on every platform.** The conformance suite has 147 checks and gives 353 identical lines on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`, and in a native image without configuration. X2's 68 lines are Hibernate's, and validation runs at 0.65 to 1.20× Hibernate's time. Seven of the nine acceptance criteria are met. Two are not, and in each the remaining distance lies in Reflection:

* **Size.** `fullLinkJS` grows by +97,721 B gzipped, 14,495 B over the budget. A per-class reach in Reflection would bring it to +71,874 B (RR-V7, Q-V16).
* **`Booking`.** Its cold metadata takes 8.7 to 11.0 ms (medians), against a budget of 5 ms. Most of its execution samples are in Reflection's first decode of the classes it reads (RR-V8, Q-V18).

| Acceptance criterion (17.1) | Result | |
|---|---|---|
| The conformance suite green on all three platforms | 147 checks, 0 failed; 353 lines, identical on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image, but for the platform line (§3) | **Met** |
| The AP0 fixtures pass, X2's against Hibernate's golden lines | AP0's checks are part of the suite. X2: 61 fixtures, Hibernate's 68 lines identical in `CrossPropertyMode.Always`, two skipped by default as designed. The golden files, written again, are byte-identical (§3) | **Met** |
| A-V8: steady state within 2× Hibernate | 0.65 to 1.20× in two runs (§5.1) | **Met** |
| A-V8: start no slower than Hibernate's factory and first class | 113 to 146 ms against Hibernate's 129 to 179 ms, faster in each of six fresh JVMs (§5.2) | **Met** |
| A-V8: ≤ 5 ms for each further class, cold, median of three fresh JVMs | `ScheduleEvent` 2.6 and 3.6 ms; `GroupTerms` 3.4 and 4.1 ms; `RequirementDraft` 3.4 ms, and 5.7 ms in the run under load; **`Booking` 8.7 and 11.0 ms** (§5.2) | **Not met** for `Booking` (Q-V18) |
| The start and `Booking`'s composition path profiled | JFR over 40 fresh JVMs each. V1 rebuilt its own cold path from the result: start −13 %, `Booking` −23 % in paired runs. What remains is Reflection's first decode (§5.3) | **Met** |
| `fullLinkJS` growth within Q-V15 (≤ +83,226 B gzipped); V1 reduces the built-ins' reach first and reports the new value | **+97,721 B**, over by 14,495 B. V1 removed 13,078 B within the accepted decisions. The built-ins' reach cannot be reduced without Reflection; measured, it would give +71,874 B (§6) | **Not met** (Q-V16, RR-V7) |
| No `java.lang.reflect` in the sources (scan) | `forbiddenApiScan`: 20 sources and 352 class files, the generated metadata included, 0 hits (§3) | **Met** |
| The built-in catalog, German and English reviewed | Root (English) and German ported from Hibernate 9.1.4 and reviewed; an empty English bundle, as in Hibernate (§2) | **Met** |

**For the draft.** Draft 0.5 records these results (17.1) and adds two requirements on Reflection:

* **RR-V7:** per-class reach on Scala.js;
* **RR-V8:** a cheaper first decode of a class on the JVM.

Draft 0.5 also asks the owner three questions:

* **Q-V16:** how V1's acceptance treats the size until RR-V7;
* **Q-V17:** whether to accept the nineteen deliberate deviations from Hibernate (4.4);
* **Q-V18:** how V1's acceptance treats `Booking` until RR-V8.

The recommendation for Q-V16 and Q-V18 is the same: accept V1 with the measured values, ask Reflection, and keep the budgets as they are, so they are measured again once Reflection delivers. **The owner accepted all three as recommended on 2026-12-04** (§7).

## 2. What V1 built

**Modules (11.1)** are set out in `build.sbt`:

* **`scala-ee-validation`**, the core: one `projectMatrix` with a JVM row and a Scala.js row; native images use the JVM row. It depends only on Reflection's API and runtime. Its 20 source files hold 3,080 lines; two of them are platform-specific, the shortest decimal on the JVM and on Scala.js (4.4).
* **`scala-ee-validation-tests`**, the conformance suite: one main program on all three platforms. It is not published.
* **`scala-ee-validation-bench`**: the benchmark against Hibernate Validator, the writer of the golden files, and the two size programs. It runs on the JVM only and is not published. Hibernate is a dependency of this module alone, the exception to ADR-V01 that 16.5 extends to V1.
* **`project/`**:
  * the catalog generator, which turns `ValidationMessages*.properties` into sorted arrays in Scala (8.3);
  * the forbidden-API scan (17.2);
  * `writeClasspath`, for native builds and profiling.

**Sections 4 to 8.**

* **Constraint model (4).**
  * The meta-annotations are `@Constraint`, `@Valid`, `@ReportAsSingleViolation`, `@OverridesAttribute` and `@GroupSequence`.
  * There are 24 simple built-ins: `@NotNull`, `@Null`, `@AssertTrue`, `@AssertFalse`, `@Min`, `@Max`, `@DecimalMin`, `@DecimalMax`, the four sign constraints, `@Digits`, `@Size`, `@NotEmpty`, `@NotBlank`, `@Pattern`, `@Email`, `@Length`, `@CodePointLength`, `@Range`, `@URL`, `@UUID` and `@UniqueElements`.
  * Validators are named by `validatedBy`, as objects or classes, or registered through the factory.
  * Composition works with overrides and `@ReportAsSingleViolation`.
  * Groups extend `Default`, and group sequences are supported.
* **Cross-property validation (5).**
  * Seven built-ins: `@GreaterThan`, `@LessThan`, `@EqualTo`, `@NotEqualTo`, `@RequiredWhen`, `@NullWhen` and `@BothOrNeither`.
  * Rule objects through `@Satisfies`, with typed dependencies and sealing.
  * The skipping rule, with `CrossPropertyMode.Always` as the alternative.
  * The index of dependents.
* **The routine (6).**
  * Entry points: `validate`, `validateProperty` (by name and by selector), `validateValue`, `validateChanges`, `validateAffected` and `validated`.
  * Cascading through `@Valid`, with cycles and `Option`.
  * Container element constraints through `@Each`, `@EachKey` and `@EachValue`.
  * Fail-fast and the constraint context.
  * Metadata is built once per class and factory, and can be preloaded.
  * The SPIs: `ConstraintValidatorFactory`, `MessageCatalog`, `LocaleResolver`, `ValueFormatter`, `ValueAccess`, `TraversalPolicy`, `Unwrapper` and `PropertyNameProvider`.
* **Results (7).**
  * `Violations` with `skipped` and `evaluated`.
  * Paths, with JSON names through the name provider.
  * The exceptions of 7.3, each message starting with its diagnostic code.
* **Messages (8).**
  * Templates without EL, with nested keys, escapes and the locale chain.
  * The generated catalogs.

**Diagnostics (13.6).** The core raises the codes it can see at run time (13.6, E-V32):

* when it builds a class's metadata: V101, V102, V105, V106, V108 to V110, V113, V114 and V201;
* when a group sequence is first used: V107;
* when a value reaches a constraint none of whose validators accepts it: V104.

The suite triggers each of these. The others need the build check of phase V2.

**The catalog.** The root (English) and German messages are ported from Hibernate Validator 9.1.4 (Apache 2.0, `NOTICE.md`) and were reviewed in V1:

* Hibernate's EL conditions became separate keys, which the validators choose (8.1).
* The German messages use "kleiner oder gleich" and "größer oder gleich" throughout, where Hibernate mixes in "kleiner-gleich". They use "als" for the exclusive bounds, and "Ziffern" instead of "digits".
* The English bundle is empty, as in Hibernate, so that an English call gets the root and does not fall back to the factory's default locale first (8.4).
* The cross-property messages are this project's own.

The suite checks that every built-in has a message in both catalogs (`catalog-complete`). It also checks the English call (`catalog-english-not-default`).

**Not in V1**, as planned:

* `-time` and `-extras` (V3);
* the sbt plugin and the build check (V2);
* `-property` (V4) and `-cdi` (V5).

## 3. The conformance suite

**What it contains.** 147 checks (AP0 had 78), with the result lines they print:

* **AP0's suite, carried over:**
  * composition and containers;
  * cycles and `Option`;
  * cross-property built-ins and rules;
  * groups and sequences;
  * messages and fail-fast;
  * the partial calls and the SPIs;
  * the checks of A-V1 to A-V5;
  * X4.
* **AP0's X2 fixtures:**
  * anjunar's `ScheduleEvent`, `GroupTerms` and `RequirementDraft`, re-expressed;
  * their 61 fixtures against Hibernate's 68 lines, as a golden file (E-V19).
* **The built-ins** with their edge cases:
  * 668 inputs against Hibernate's verdicts, as a golden file (§4);
  * the shortest decimal against the JDK on 1,538 values;
  * the messages of each built-in in English and German.
* **What V1 added:**
  * `@EqualTo` and `@NotEqualTo`;
  * classes as validators, once per factory;
  * the factory's release and closing;
  * preloading;
  * the metadata of containers and composition;
  * merging into `Option`;
  * an exception check for each run-time diagnostic.

**Identical on every platform [V]** (E-V32). The four outputs have 353 lines each and are identical but for their first line, `platform jvm|js|native`. The outputs are:

* the JVM (`suite-jvm.txt`);
* Node.js after `fastLinkJS` (`suite-node-fastlinkjs.txt`);
* Node.js after `fullLinkJS` (`suite-node-fulllinkjs.txt`);
* the native image (`suite-native.txt`).

Each ends with `summary 147 passed, 0 failed`.

**Native image.** The suite builds with `--exact-reachability-metadata` and no configuration file:

* 18.71 MiB, of which 9.42 MiB is code and 8.81 MiB image heap;
* 60 s, 44.5 s of it the builder's start under load;
* GraalVM reports two warnings without printing them, as in AP0's re-run (`native-suite-build.txt`).

**X2 [V]** (E-V32). `bench.X2` compares the core's lines over the 61 fixtures with Hibernate Validator running anjunar's validators:

* In `CrossPropertyMode.Always`: 68 against 68, identical.
* In the default mode: 66, because two follow-up violations are skipped by design (`x2-run.txt`).

The suite checks the same against the golden file on every platform (`x2-golden`).

**The golden files are reproducible.** `bench.Golden` wrote the three files again from Hibernate 9.1.4 and the JDK into a scratch directory, and each was byte-identical to the file the suite is built from (`sbt-golden.txt`). The files are:

* `builtins-hibernate.txt`, 668 lines;
* `x2-lines-hibernate.txt`, 68 lines;
* `shortest-jdk.txt`, 1,538 lines.

They contain Hibernate's verdicts, not its code (`NOTICE.md`).

**The forbidden-API scan (17.2)** reads the core's sources, and its class files including the metadata Reflection generated for it. It rejects:

* `java.lang.reflect`, `java.util.ResourceBundle`, `java.util.Locale`, `java.text` and `java.time`;
* the packages of the Property Framework and of CDI.

It looks at code, not at comments and string constants. Result: 20 sources, 352 class files, 0 hits (`sbt-final.txt`).

## 4. The built-ins against Hibernate Validator

**668 inputs, 19 deviations on purpose [V]** (E-V33). The inputs are:

* numbers of every type at and around their bounds;
* NaN, the infinities and -0.0;
* `BigDecimal` beyond a double's range;
* strings for the text built-ins;
* containers.

Each verdict is compared with Hibernate 9.1.4's. All agree but nineteen, and the suite fails if a deviation that is not listed appears, or if a listed one no longer occurs (`builtins-hibernate`, `builtins-deviations-used`). The nineteen, set out in 4.4:

| Deviation | Inputs | This library | Hibernate 9.1.4 |
|---|---|---|---|
| Exact bounds | 1 | `@Max(Long.MaxValue)` rejects the double 2⁶³ | Converts the bound to a double and accepts it |
| NaN has no sign | 2 | NaN fails every sign constraint | Its validator for `Number` orders NaN above zero |
| `BigDecimal` read exactly | 2 | `1E-400` is positive | Its validator for `Number` reads it as the double 0 |
| -0.0 is zero | 8 | For `@Min`, `@Max` and the sign constraints, as `@DecimalMin` reads it in both | Orders it below zero (`Double.compare`) |
| No digits for NaN and the infinities | 4 | `@Digits` fails | Throws a `ValidationException` |
| `@UniqueElements` by `==` | 2 | `1` and `1L`, `0.0` and `-0.0` are duplicates | `equals` keeps them apart |

Each deviation reads the value exactly as Scala sees it. Whether the owner accepts them is Q-V17.

**The shortest decimal.** Against a decimal bound, floating point is read by its shortest decimal, as Hibernate reads it (`BigDecimal.valueOf`, `Float.toString`). Scala.js prints numbers as JavaScript does (`5e-324`, and a `Float` as the double it is), so the core computes the JDK's shortest decimal itself there. The suite compares it with the JDK's on 1,538 values, on every platform (`shortest-decimal`).

## 5. Speed (A-V8)

As in AP0: a plain harness on a desktop machine with other load, not JMH (report §6). Steady state alternates ours and Hibernate's in 20 rounds of 500 ms after 3 s of warm-up each. Cold metadata is measured in fresh JVMs forked by the benchmark.

### 5.1 Steady state

| Case | Run 1 | Run 2 |
|---|---|---|
| `booking-valid` | 0.66× (633 / 934 ns) | 0.65× (549 / 827 ns) |
| `booking-invalid` | 1.11× | 1.02× |
| `draft-valid` | 1.07× | 0.99× |
| `terms-invalid` | 1.10× | 1.20× |
| `event-invalid` | 0.77× | 0.77× |

**Within 2× in every case [V]** (E-V35; `x5-all.txt`), as in AP0 (0.72 to 1.08×) and its re-run (0.73 to 1.24×). V1's engine does more than AP0's, but V1 did not change the steady path's design.

### 5.2 Metadata, cold

Two runs of the benchmark's cold part, each with three fresh JVMs:

* **Run 1** is part of the full benchmark (`x5-all.txt`).
* **Run 2** is the cold part again, with nothing else running (`x5-cold-2.txt`).

Each JVM starts Reflection's registry, then the factory, then builds the first class (`BBooking`) and then the further classes. Hibernate's JVM does the same with its factory.

| | Run 1 | Run 2 | Hibernate, run 1 / run 2 |
|---|---|---|---|
| Start: registry + factory + first class | 125.1, 132.5, 146.4 ms | 113.3, 113.8, 112.6 ms | 177.2, 139.3, 179.4 / 134.0, 145.0, 129.5 ms |
| `ScheduleEvent`, median | 3.64 ms | 2.62 ms | 5.0 to 9.0 / 4.7 to 6.9 ms |
| `GroupTerms`, median | 4.06 ms | 3.41 ms | 6.5 to 8.5 / 5.5 to 7.2 ms |
| `RequirementDraft`, median | 5.72 ms (5.72, 3.58, 5.94) | 3.38 ms | 9.0 to 11.0 / 7.7 to 11.4 ms |
| `Booking`, median | **11.04 ms** (11.04, 9.97, 13.19) | **8.66 ms** (8.72, 7.38, 8.66) | — |

* **The start is met.** Every JVM is faster than Hibernate's, in both runs. AP0 took about 140 to 150 ms against Hibernate's 150 to 170 ms.
* **The further classes are met but for `Booking`.**
  * `ScheduleEvent` and `GroupTerms` stay below 5 ms in every JVM.
  * `RequirementDraft` stays below in run 2 and in the paired series of §5.3 (4.12 ms). In run 1, part of the full benchmark, two of its three JVMs were over. AP0 saw the same (5.26 ms, E-V23).
  * `Booking` is about 9 to 11 ms (AP0: 11 to 14 ms), with composition, groups, containers and a rule.
  * Hibernate takes 4.7 to 11.4 ms for each further class.
* **Warm**, with a new factory per build, a class takes 0.02 to 0.04 ms; Hibernate's takes 0.45 to 1.16 ms.

### 5.3 Profiles of the start and of `Booking`

**Method.** `bench.Profile cold` builds `BBooking`, pauses 300 ms, then builds `Booking`. JFR sampled execution every 1 ms, in 40 fresh JVMs per measurement. `cold-profile.py` separates the two builds at the pause. It attributes each sample to Reflection or to validation, by whichever framework frame is nearest the leaf. It marks the samples taken while the JVM links a call site, that is, spins the hidden class of a lambda or a by-name argument reached for the first time.

**Before V1's work on the cold path [V]** (E-V35; `x5-cold-profile.txt`):

| | Reflection running | Reflection linking | Validation running | Validation linking |
|---|---|---|---|---|
| First build (752 samples) | 33.0 % | 19.8 % | 27.5 % | 19.7 % |
| `Booking` (112 samples) | 48.2 % | 17.0 % | 16.1 % | 18.8 % |

**About a fifth of the samples, in both builds, were linking in the core's own code.** These are call sites of `map`, `foreach`, `exists`, `Option.when` and `Option.getOrElse(throw …)` reached for the first time.

* **A first round** computed each constraint class's reading once and cached the test for constraint classes. It changed nothing measurable: `Booking` went from 13.50 to 13.66 ms, as medians of 7 paired JVMs (`x5-cold-paired-1-summary.txt`).
* **The second round** rebuilt the cold path without closures, with loops and matches:
  * the metadata builder;
  * the declarations' checks;
  * the derived sets of the metadata;
  * the engine's plan.

**After [V]** (E-V35):

| | Reflection running | Reflection linking | Validation running | Validation linking |
|---|---|---|---|---|
| First build (564 samples) | 39.0 % | 25.0 % | 28.7 % | 7.3 % |
| `Booking` (128 samples) | 68.0 % | 23.4 % | 8.6 % | 0 % |

The samples taken while linking in the first build fell from 297 to 182.

**Paired, before against after [V]** (E-V35; `x5-cold-paired-2-summary.txt`). Nine pairs of fresh JVMs, alternating, with the same class path but for the core's jar:

| Median of 9 | Before | After |
|---|---|---|
| Registry (Reflection) | 57.40 ms | 57.14 ms |
| Factory | 6.67 ms | 6.25 ms |
| First class, `BBooking` | 71.98 ms | **54.58 ms** (−24 %) |
| Start to first class | 135.33 ms | **118.20 ms** (−13 %) |
| `Booking` | 11.37 ms | **8.81 ms** (−23 %) |
| `RequirementDraft` | 5.64 ms | 4.12 ms |
| `GroupTerms` | 4.76 ms | 3.90 ms |
| `ScheduleEvent` | 3.22 ms | 3.01 ms |

**What remains is Reflection's.** After the round, 91.4 % of `Booking`'s samples fall in Reflection, counted inclusively:

* the first load of a class descriptor's state: 45 %;
* `SpecCodec.decodeClass`: 30 %;
* the assembly of inherited members: 29 %;
* the effective annotations: 20 %;
* a quarter of all samples is Reflection linking its own call sites.

`Booking` reads several classes for the first time: itself, its nested and cascaded classes, and the suite's composed constraint classes. Each is decoded on first use. The core cannot avoid reading them. So `Booking` meets 5 ms only if Reflection's first decode costs less. That is RR-V8, and Q-V18 asks what V1's acceptance does until then. V1's own round suggests the size of the gain: building without closures took about a quarter off `Booking`'s cold build and off the first class's.

## 6. Size (A-V6, Q-V15)

The same two programs as AP0 (16.2): a small form with `@NotBlank` and `@Min`, described by Reflection (`size/base`), and described and validated (`size/core`).

| | Reflection only | Reflection and validation | Growth |
|---|---|---|---|
| `fullLinkJS` | 1,181,999 B | 1,932,528 B | +750,529 B (+63 %) |
| The same, `gzip -9` | 176,658 B | 274,379 B | **+97,721 B (+55 %)** |
| Native image | 15,532,032 B | 16,654,336 B | +1,122,304 B (+7.2 %): code +0.86 MiB, heap +0.18 MiB |

**Over the budget by 14,495 B [V]** (E-V34; `size.txt`). AP0's core grew the bundle by 83,173 B. V1's core does all of sections 4 to 8, among them:

* `@URL`;
* `@Email` with its own IDNA;
* the exact readings of 4.4;
* the shortest decimal on Scala.js;
* a German catalog besides the English one.

**What V1 took out.** Before any reduction the growth was +110,799 B. V1 took out 13,078 B without changing a decision:

* the catalogs as sorted arrays, not maps;
* the core's internal case classes as plain classes;
* a number's reading as a plain class, not an `Either`;
* its own iterators over containers;
* the shortest decimal on Scala.js without `BigDecimal`'s rounding and division;
* the dependents index as an immutable map;
* the declarations' attributes as a small ordered map, not a `ListMap`;
* the cold path without closures (§5.3), which also took 2,380 B off the bundle.

**Where the growth is** (`size-breakdown.txt`, `fastLinkJS`, +1,270,805 B):

| Origin | Share |
|---|---|
| The core's own code | 52.5 % |
| The generated metadata of the built-in constraint classes | 14.4 % |
| More of `scala.collection` | 8.4 % |
| `java.math` | 7.1 % |
| `java.util.regex` | 6.8 % |
| More of Reflection's runtime | 6.4 % |

Every built-in validator is linked, with what it uses, whether the form uses it or not.

**Reach, measured [V]** (E-V34; `reach-experiments.txt`). Two variants of the built-ins' declarations were made for the measurement and reverted afterwards. The checksum of the original was checked after the revert, and the bundle rebuilt to its size above.

| Variant | Growth, `gzip -9` |
|---|---|
| Every built-in linked, as decided | +97,721 B |
| A: only `@NotBlank`'s and `@Min`'s validators named in `validatedBy` | +81,764 B |
| A and B: only `@NotBlank` and `@Min` described at all | **+71,874 B** |

**Why V1 could not reduce the reach.** Reflection's generated module index constructs the metadata of every described class of a module by number, so every built-in constraint class is linked. Each class's `@Constraint` instance then links the validators it names. Variant A and B is what per-class reach in Reflection would give, with no change to ADR-V04: a class's metadata, and its validators with it, linked only where the program reaches the class. That is RR-V7.

Variant A alone is not available to the core either. A built-in must name its validators somewhere the metadata reaches, and every built-in's metadata is linked.

Q-V16 asked how V1's acceptance treats the excess until RR-V7; the owner accepted V1 with it, and the budget stays (§7). With RR-V7, the budget could be tightened, as Q-V15 intended.

## 7. Proposals

**Decided.** On 2026-12-04 the owner accepted Q-V16 to Q-V18 as recommended (*"Alle annehmen"*). Draft 0.6 of the architecture document records the decisions in 15.3. V1 is accepted with its measured size and `Booking`'s cold time. RR-V7 and RR-V8 go to Reflection. The budgets stay.

**Q-V16, size.**

* **Recommendation:**
  * accept V1 with the measured growth (+97,721 B);
  * ask Reflection for RR-V7, with which the measured form grows by +71,874 B;
  * keep Q-V15's budget, and measure it again in the phase in which RR-V7 lands.
* **Alternatives:**
  * raise the budget to the measured value;
  * reach a smaller core by leaving parts of sections 4 to 8 out of the Scala.js row;
  * change ADR-V04 so that validators are registered rather than named. This is not recommended: it moves work to every application.

**Q-V17, the nineteen deviations.**

* **Recommendation:** accept them as 4.4 lists them **[D]**. Each reads the value exactly as Scala sees it. Each is a line of a golden file, so any change shows.
* **Alternative:** follow Hibernate in each, so that a migration from Hibernate changes no verdict.

**Q-V18, `Booking`.**

* **Recommendation:**
  * accept V1 with `Booking`'s measured cold time (medians 8.7 to 11.0 ms);
  * ask Reflection for RR-V8;
  * keep A-V8's 5 ms per class, and measure it again when RR-V8 lands.
* **Alternatives:**
  * a larger budget for classes that read many classes for the first time;
  * validation metadata built at build time. That would change 10.2's decision to build it at run time.

**RR-V7, per-class reach on Scala.js.** A described class's metadata is linked only where the program reaches the class, not through a module index that reaches every described class (9.2).

**RR-V8, a cheaper first decode.** A class's first `runtimeClass`, `properties` and effective `annotations`, cold on the JVM, costs a small part of A-V8's 5 ms per class. Today it is 91 % of the samples of `Booking`'s cold build, a quarter of them linking call sites (§5.3). The core's own round suggests what building the cold path without closures is worth.

## 8. Limits

* **Noise.**
  * The machine had other load. The benchmark is a plain harness, not JMH. Cold times vary by up to a factor of about 1.7 between JVMs of one run.
  * The paired runs (§5.3) are the comparison that holds under that noise, not single runs.
  * `RequirementDraft`'s 5 ms depends on the run (§5.2).
* **Profiles.**
  * JFR's execution samples count Java frames only. Class loading and linking inside the VM appear only where Java code is on the stack, so the shares of §5.3 are shares of samples, not of wall time.
  * At 1 ms sampling a profiled `Booking` takes 10 to 29 ms (`x5-profile-times-*.txt`). These times are not a measurement of A-V8.
* **One oracle.** The golden files are Hibernate 9.1.4's and the JDK 25's. Another version of either may decide an edge case differently; `Golden` writes the files again.
* **The catalog review** covered wording and consistency against Hibernate's own translations; no native speaker other than the author reviewed it.
* **Reflection's revision** is recorded by checksums only, because its artifacts carry none (RR-V6). The checksums are those of AP0's re-run, so V1 ran on revision 13.
* **Size** is measured for one small form. A form that uses more built-ins grows less beyond this, because every built-in is already linked.
* **Native image.** V1 measured size and built the suite. It did not measure speed in the image.
