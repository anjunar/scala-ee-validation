# Scala EE Validation — on Scala EE Reflection 1.0

| | |
|---|---|
| Status | The report of Validation's move from Scala EE Reflection 0.1.0-SNAPSHOT (revision 13) to 1.0.0-SNAPSHOT, at the owner's word (*"nimm bitte 1.0.0-SNAPSHOT ist schon lokal gepublished"*), after the siblings' answers (`docs/siblings/2026-12-05.md`). Not a phase of 17.1: a step between V3 and V4, which every sibling takes as well. Draft 0.12 of the architecture document folds it in as E-V45 to E-V47 |
| Date | 2026-12-05 |
| Code | Two lines: `reflectionV` in `build.sbt` and the plugin's version in `project/plugins.sbt`. No source changed. `ap0/` and `spikes/` stay on 0.1.0-SNAPSHOT, the version their evidence records |
| Evidence | `docs/reflection-1.0/evidence/`: every output cited here, with the commands in its README. Scripts in `docs/reflection-1.0/tools/` |
| References | A bare section number, such as (9.2), is a section of `docs/ARCHITECTURE.md`; a section of this report is written §n; V3's report is cited as "V3 §n" |
| Built on | Scala EE Reflection 1.0.0-SNAPSHOT from the local Ivy repository, written there on 2026-12-05 between 06:59 and 07:01, not by this project. Reflection names the tag `v1.0.0` (`12364f9`) as the version to build on and says that its 1.0.0-SNAPSHOT has the same content; 1.0.0 itself is not in the local Ivy repository, and the owner chose the snapshot, which CDI builds on too and Property will (`docs/siblings/2026-12-05.md`) |
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load; Oracle GraalVM 25.3.4.1 (Java 25.0.4.1); sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0; Node.js 26.4.0 |

## 1. Result

Validation runs on Reflection 1.0 without a change to its code, and behaves as on revision 13.

| What | On Reflection 1.0 | |
|---|---|---|
| The build | Every module compiles from clean, main and test sources; Reflection reports what it reported on revision 13 (§3) | E-V45 |
| The conformance suite | 175 passed, 0 failed, on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image without configuration. Each of the four outputs is byte-identical to V3's | E-V45 |
| The golden files | Written again from Hibernate Validator and the JDK, all five byte-identical | E-V45 |
| The plugin's scripted tests | 5 passed, with every diagnostic as often as in V2 | E-V45 |
| `forbiddenApiScan` | 0 hits in 21 sources and 356 class files | E-V45 |
| The forms bundle | +99,028 B gzipped, 431 B more than on revision 13; 15,802 B over Q-V15's budget (§4) | E-V46 |
| `Booking`'s cold build | Unchanged: medians of 9.9 and 11.1 ms on 1.0 against 10.0 and 10.1 ms on revision 13, paired. With JDK 25's AOT cache 6.7 and 7.0 ms; the start to the first class falls from 130 to 138 ms to 78 to 86 ms (§5) | E-V47 |

What Validation asked of Reflection (RR-V1 to RR-V8, 9.2) is as Reflection's answer says: `V201` in the `Annotated` scope and `R101` and `R110` for `List[String @NotBlank]` are reported on 1.0 as on revision 13 (§3).

## 2. What changed

`build.sbt` names the version of Reflection in one value, `reflectionV`, which the check's run-time dependency and the plugin's `addSbtPlugin` use; the metabuild names it again in `project/plugins.sbt`. Both say 1.0.0-SNAPSHOT now. Nothing else changed: no source, no setting, no golden file.

The plugin `sbt-scala-ee-validation` depends on `sbt-scala-ee-reflection` in the same version, so a module that enables the plugin gets Reflection 1.0's plugin, and with it Reflection 1.0's api and runtime, from now on. The plugin's own version stays 0.1.0-SNAPSHOT.

`ap0/` and the spikes in `spikes/` keep 0.1.0-SNAPSHOT. They are records: their evidence names that version and its checksums, and building them on 1.0 would make it untrue.

## 3. The build and the suite

**The build.** A clean compile of every module, main and test sources, succeeds against 1.0 (`sbt-clean-compile.txt`). Reflection's generator reports 268 `R103` and 4 `R116` for the benchmark's Java annotations, which Reflection does not model (its ADR-022), 8 `R122` for the classes outside the `Annotated` scope's selection, and 2 `R112` for the suite's property that is unreadable on purpose. The same codes appear in V3's runs; V3 has no clean compile of every module to count them against.

**The suite.** Its 408 lines on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`, and from the native image are byte-identical to V3's four files (`cmp`). The suite covers everything Validation reads through Reflection: properties and their effective annotations, typed annotation instances, meta-annotations, the constructor dispatch of `@OverridesAttribute`, readability, the registry. The native image has 20.16 MiB, 0.01 MiB more than V3's, and still needs no configuration.

**The scripted tests.** The five scripted tests of the plugin pass in 236 s (V2: 245 s). Each is a fresh build that resolves Reflection 1.0's plugin through Validation's. They report every diagnostic as often as V2's run: among them the 4 `V201` of a class with only property constraints in the `Annotated` scope, which RR-V1 would make unnecessary, and the 2 `R101` and 2 `R110` of an annotated type argument, which RR-V2 would remove. Reflection's answer said both are unchanged in 1.0; the tests show it.

## 4. The size

`main.js` of the size programs after `fullLinkJS` (`size.txt`):

| | Revision 13 (V3) | 1.0 | Difference |
|---|---|---|---|
| `size/base`, Reflection only, gzipped | 176,658 B | 178,230 B | +1,572 B |
| `size/core`, with validation, gzipped | 275,255 B | 277,258 B | +2,003 B |
| Growth by validation, gzipped | +98,597 B | +99,028 B | +431 B |
| Against Q-V15's budget (+83,226 B) | 15,371 B over | 15,802 B over | |

Reflection 1.0 itself is 1.6 KB gzipped larger. The growth by validation rises by 431 B. By origin in `fastLinkJS` (`size-breakdown.txt`), the generated metadata is unchanged at 182,919 B; the part of Reflection's api and runtime that only validation reaches grows from 80,869 to 87,462 B; the core's own code by 106 B. RR-V7 remains what would bring the growth down (9.2).

## 5. `Booking`'s cold time and the AOT cache

`bench.Cold` builds the registry, the factory and the metadata of five classes in a fresh JVM, as V1 measured A-V8. Each round runs three JVMs: on revision 13, on 1.0, and on 1.0 with JDK 25's AOT cache, trained once on the same program. Two series, 9 and 15 rounds, medians in ms (`cold-triplets-1-summary.txt`, `cold-triplets-2-summary.txt`):

| | Revision 13 | 1.0 | 1.0 with the AOT cache |
|---|---|---|---|
| Registry | 74.0 / 71.3 | 70.6 / 67.6 | 51.3 / 47.1 |
| Factory | 6.7 / 7.0 | 8.2 / 7.6 | 2.2 / 2.0 |
| First class (`BBooking`) | 64.1 / 64.7 | 60.4 / 57.6 | 27.9 / 27.4 |
| Start to the first class | 150.1 / 143.2 | 138.5 / 130.3 | 85.6 / 77.5 |
| `Booking` | 10.0 / 10.1 | 11.1 / 9.9 | 7.0 / 6.7 |
| `GroupTerms` | 4.3 / 4.3 | 6.0 / 5.5 | 2.9 / 2.8 |
| `RequirementDraft` | 4.3 / 4.5 | 5.0 / 4.9 | 2.9 / 2.8 |
| `ScheduleEvent` | 3.1 / 3.2 | 3.8 / 2.9 | 1.6 / 1.8 |
| The JVM from launch to exit | 398 / 375 | 388 / 396 | 274 / 249 |

* **1.0 against revision 13.** The start to the first class is 8 to 9 % shorter in both series. `Booking` is the same within the noise. `GroupTerms` is 1.2 and 1.7 ms slower in both series, and its medians, 5.5 and 6.0 ms, now exceed A-V8's 5 ms; `RequirementDraft` is 0.5 ms slower. The JVM's whole run is the same within the noise.
* **The AOT cache**, Reflection's documented remedy for a cold start, takes 40 % off the start to the first class and about 30 % off the JVM's whole run. Every further class but `Booking` takes under 3 ms; `Booking` takes 6.7 and 7.0 ms, still over A-V8's 5 ms.
* **A-V8 on 1.0.** Without the cache, `Booking` and now `GroupTerms` exceed 5 ms; with it, only `Booking`. The owner accepted V1 with `Booking`'s value (Q-V18); `GroupTerms`' excess is new, and comes with Reflection 1.0. These numbers go to Reflection, which asked for them for RR-V8 (§8).

The machine had other load, as in every earlier run; only the comparison within a series counts, and its medians agree across the two series but for `ScheduleEvent`.

## 6. What Reflection 1.0 offers that Validation does not use yet

* **Static conformance (RR-V5).** Reflection 1.0 has `Property.typed[W]`, `Type.conformsTo` and `<:<`, checked against the compiler on 52,900 type pairs. The build check selects a validator by class name and the run time by `isInstance` (4.2, V104); the conformance of a declared `Type` to a validator's value type could replace both for generic types. That is a change of the check, for a later phase.
* **The test kit** (`scala-ee-reflection-testkit`) for every platform. The suite does not need it now.
* **The AOT cache** is a deployment option for applications, not something Validation builds. The documentation of `-time` and the core could name it when a user guide is written.

## 7. Limits

* **The version is a snapshot.** 1.0.0-SNAPSHOT has the content of the tag `v1.0.0` by Reflection's account; this project did not compare the two. When 1.0.0 is on Maven Central, `reflectionV` changes once more, and the suite runs again.
* **The AOT cache was trained on the program it then ran**, its best case. An application trains it on its own start.
* **No speed at steady state** was measured on 1.0. V1 measured it against Hibernate (E-V35); whether Reflection 1.0 changed the per-call path of `MemberProperty.get` is not known here. If it matters, the benchmark's steady part runs in a paired series like §5.
* **The native image's size** was compared by its total only.

## 8. For the owner

* **Nothing to decide here.** The move needed no decision beyond the version, which the owner gave.
* **Reflection asked for `Booking`'s numbers on 1.0, with and without the AOT cache**, for RR-V8. They are §5's, with `GroupTerms`' new excess; this project sends them to Reflection's session.
* **Property** builds against what the local Ivy repository holds; with Validation on 1.0.0-SNAPSHOT, both should use that version, so that a forms module has one Reflection. This project tells Property's session.
* **Next.** Phase V4 waits for Property's move and its artifacts, V5 for a new publish of CDI's artifacts (17.1).

Nothing is committed: every file of this step is in the working tree.
