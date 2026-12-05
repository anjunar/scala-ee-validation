# Scala EE Validation — AP0 re-run against Reflection revision 13

| | |
|---|---|
| Status | The re-run of AP0 that R-V12 and phase V1's prerequisite ask for (`docs/ARCHITECTURE.md`, 15.1 and 17.1). It repeats every run of the first report (`docs/ap0/report.md`) and E-V4, against the Reflection revision that V1 builds on. Draft 0.4 folds it in as E-V27 to E-V31 |
| Date | 2026-12-04 |
| Code | `ap0/`: its sources unchanged since the first run; after the re-run, one comment was added to `ap0/build.sbt` (§2). `spikes/constraint-probe/`, unchanged |
| Evidence | `docs/ap0/evidence/rerun/`: every output cited here, with the commands and versions in its README |
| References | A bare section number, such as (9.2), is a section of `docs/ARCHITECTURE.md`; a section of the first report is written report §n, a section of this one §n |
| Built on | Scala EE Reflection `master` `0edbb13` (2026-12-04, draft 0.9 revision 13), built and published to the local Ivy repository by this re-run on 2026-12-04 between 17:19:59 and 17:24:27; anjunar-stack `38b80ce8`, read only; Hibernate Validator 9.1.4.Final |
| Machine | As in the first run: Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load; Oracle GraalVM 25.3.4.1 (Java 25.0.4.1); sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0; Node.js 26.4.0 |

---

## 1. Result

**AP0's results hold on Reflection revision 13.** AP0 compiled against it without a change to its sources, and every output that the first run compared is identical. The two numbers that may move, speed and size, stay within their budgets. E-V4 was repeated: revision 13 models annotated type arguments, but still reports R101 and R110 for them, so `@Each` stays the container syntax.

| | First run (snapshot of 2026-12-03) | Re-run (revision 13) |
|---|---|---|
| Build | — | AP0 compiles unchanged (§2) |
| X1 | 282 identical result lines on four targets | **Identical**, line for line, to the first run on all four targets (§3) |
| X2 | 68 lines identical to Hibernate's; 2 skipped by default | **Identical** to the first run (§3) |
| X3 | A-V1 to A-V5 hold | **Hold**: their checks are part of the suite's identical output (§3) |
| X4 | Met | **Met**: part of the suite (§3) |
| `@NotBlank` against Hibernate | 9 of 9 cases agree | **Identical** (§3) |
| X5, steady state | 0.72 to 1.08× Hibernate | **0.73 to 1.24×**, under more load; four of five cases as before, `terms-invalid`, the noisiest, at 1.24 and 1.06 (§4.1) |
| X5, metadata | Further classes 3.8 to 5.3 ms; first class 70 to 92 ms (once 144 ms); `Booking` 12 to 14 ms | **The same within the noise:** further classes 3.0 to 6.3 ms, medians 3.9 to 4.8 ms; first class 71 to 88 ms; `Booking` 9.8 to 12.0 ms (§4.2) |
| Size, `fullLinkJS` | +615,973 B raw, +83,226 B gzipped | **+616,199 B raw, +83,173 B gzipped**: within the budget of Q-V15 (§5) |
| Size, native image | +1,466,368 B (+9.8 %) | +774,144 B (+5.0 %), because the base grew (§5) |
| E-V4: `List[String @NotBlank]` | `Unsupported`; R101 and R110 | **`Type.Annotated`** with structural `AnnotationData`; **R101 and R110 remain** (§6) |
| E-V10: the `Annotated` scope | Classes with only property constraints not described | **Unchanged** (§6) |
| Runtime on Scala.js | `% Runtime`; a program on Reflection alone fails at start | **On the compile class path**; `jsRuntimeOnCompile` in `ap0/build.sbt` no longer changes anything (§2) |
| Revision stamp (RR-V6) | None | **Still none** (§2) |

**For the draft.** V1's prerequisite of 17.1 is met: AP0 was re-run against the revision V1 builds on, with the same results, and E-V4 was repeated. R-V12 is closed for revision 13. RR-V2 is met in part, and what remains of it is narrower than before (§6). RR-V6 stays open, so the next re-run again records the publish time and checksums of the artifacts.

## 2. Reflection revision 13 and the build

* **The artifacts.** Reflection's checkout was at `master` `0edbb13`, with a clean working tree. `sbt publishLocal` there built and published all eight artifacts in 4.5 minutes, exit 0 (`reflection-publish.txt`). Their publish times and checksums are in `reflection-artifacts.txt`. The snapshot of the first run was moved aside before, with its checksums, so that it can be restored. Reflection's sources were not changed.
* **AP0 compiles unchanged.** `clean` and `compile` of every AP0 project built against the new artifacts with no change to AP0's sources (`compile.txt`). The new API jar holds `Conformance` and `SourcePosition`, which the first run's did not, so the new artifacts were in use. AP0 uses Reflection only through descriptors, annotations, constructor dispatch, `registry.forClass` and `Reflection.of` (9.2), and none of them changed in a way AP0 notices.
* **The generator's output.** Every AP0 module's generation reports `warnings=0`. The only infos are R122, for classes left undescribed on purpose: the engine's own classes, outside the core's `Annotated` scope, and the suite's catalog object.
* **The runtime on Scala.js is fixed.** `coreJs`, which has no workaround, has `scala-ee-reflection-runtime` on its compile class path, and its `libraryDependencies` list it without the `runtime` configuration (`compile.txt`, `sbt-x1-x2-notblank.txt`). The plugin's source adds it as `% Runtime` on the JVM only (src). `jsRuntimeOnCompile` in `ap0/build.sbt`, the first run's workaround (report §11.1), therefore changes nothing on revision 13. It stays in the build so that the build still runs against the old snapshot.
* **Still no revision stamp.** The manifests record only `0.1.0-SNAPSHOT`, and the plugin's `PluginInfo` only the organisation and the version (src). RR-V6 stays open.

## 3. X1 to X4 and `@NotBlank`

| Output | Re-run file | Against the first run |
|---|---|---|
| The suite on the JVM | `suite-jvm.txt` | Identical |
| The suite on Node.js, `fastLinkJS` | `suite-node-fastlinkjs.txt` | Identical |
| The suite on Node.js, `fullLinkJS` | `suite-node-fulllinkjs.txt` | Identical |
| The suite as a native image (`--exact-reachability-metadata`, no configuration file; 1 min 12 s under load, 16.97 MiB) | `suite-native.txt`, `native-suite-build.txt` | Identical, CRLF line ends as before |
| Hibernate's 68 lines | `x2-lines-hibernate.txt` | Identical |
| X2: Hibernate against AP0 | `x2-hibernate-vs-ap0.txt` | Identical: `IDENTICAL (CrossPropertyMode.Always)`, the same two lines skipped by default |
| `@NotBlank`: Hibernate's validator against AP0's | `notblank-hibernate.txt` | Identical: 9 of 9 cases agree |

The comparison ignores line ends only. The suite's summary is `78 passed, 0 failed` on every target.

What this covers:
* **A-V1 to A-V5 and X4.** Their checks are in the suite, so their results are unchanged (report §5).
* **RR-V3.** `@OverridesAttribute` still reads the annotations on the constructor parameters of annotation classes on all four targets.
* **RR-V4.** The order of properties is unchanged: the suite's order checks and the order of its violations are identical. Revision 13 still does not document the rule for `properties`. It promises members in declaration order only for the generator's output (Refl. rev. 13, 12.3), and does not say where inherited properties go.
* **K2.** The native image still needs no configuration file. The core's sources are unchanged, so the search of report §3.3 was not repeated.

## 4. X5: speed

The harness and the cases are the first run's (report §6.1). The machine had more load than during the first run: the absolute times of both sides were up to 11× the first run's, and varied between the two paired runs by up to 8×. While parts of the two X5 runs were in progress, a text search of the re-run itself also ran for about two minutes.

### 4.1 Steady state

Two paired runs, as in the first run. The ratio is the median of the 20 per-pair ratios, not the quotient of the two medians of ns/op beside it; under this load the two can differ, as in `booking-invalid` of run 1.

| Case | First run, ratio of run 1 / run 2 | Re-run 1: ours / HV ns/op | ratio | Re-run 2: ours / HV ns/op | ratio |
|---|---|---|---|---|---|
| `booking-valid` | 0.79 / 0.72 | 1,405 / 1,669 | **0.79** | 9,663 / 11,155 | **0.80** |
| `booking-invalid` (4 violations) | 0.81 / 0.82 | 19,096 / 14,387 | **0.81** | 2,512 / 3,765 | **0.82** |
| `draft-valid` (`rd-valid`) | 0.89 / 0.99 | 5,206 / 5,838 | **1.04** | 27,364 / 28,161 | **0.76** |
| `terms-invalid` (`gt-many`, 7 violations) | 1.08 / 0.97 | 52,771 / 46,190 | **1.24** | 58,827 / 43,680 | **1.06** |
| `event-invalid` (`se-all`, 7 violations) | 0.75 / 0.78 | 8,775 / 16,633 | **0.75** | 11,180 / 11,872 | **0.73** |

* **Within budget.** The ratios are 0.73 to 1.24, within the 2× of X5 and A-V8, and far from K4's 5×. Both sides check the same violations (`check ours valid=0 invalid=4; hv valid=0 invalid=4`).
* **Four cases as before.** `booking-valid`, `booking-invalid` and `event-invalid` stay within 0.02 of the first run's ratios. `draft-valid` gives 1.04 and 0.76 against 0.89 and 0.99: the same level, with a wider spread.
* **`terms-invalid` is the noisy case.** It was the slowest case in the first run too (1.08). Its rounds vary by up to 19× within one run here (ours 9,111 to 172,165 ns/op in run 2); in the first run they varied by 22× in run 1 and by 1.3× in run 2. Whether its 1.24 in run 1 is load or a change of Reflection cannot be told from these runs. Run 2 gives 1.06.

### 4.2 Metadata, cold

`Bench cold` ran twice, each time three repetitions: each class first in a fresh JVM, then all classes in one JVM. The first time, as part of `Bench` with all parts (`x5-all.txt`), was disturbed by load: Hibernate, which does not use Reflection, was slower as well. The second (`x5-cold-2.txt`) is comparable to the first run's `x5-cold.txt`.

| | First run (`x5-cold.txt`) | Re-run (`x5-cold-2.txt`) | Re-run under load (`x5-all.txt`) |
|---|---|---|---|
| Reflection's registry, start | 53.7 to 59.9 ms | 58.1 to 59.7 ms | 62.4 to 76.8 ms |
| The factory, start | 6.3 to 7.5 ms | 5.4 to 7.3 ms | 5.9 to 7.7 ms |
| AP0, first class of a JVM | 69.6 to 88.9 ms; the suite's `Booking` 91.7 to 144.2 ms | 70.9 to 84.4 ms; `Booking` 85.8 to 88.3 ms | 80.5 to 143.1 ms |
| AP0, `Booking` as a further class | 12.1 to 13.6 ms | 9.8 to 12.0 ms | 12.4 to 24.2 ms |
| AP0, the three other further classes | 3.8 to 5.3 ms | 3.0 to 6.3 ms | 4.2 to 10.4 ms |
| Hibernate, factory | 107 to 117 ms | 102 to 112 ms | 113 to 144 ms |
| Hibernate, first class | 39 to 53 ms | 36 to 51 ms | 41 to 61 ms |
| Hibernate, further class | 5.4 to 16.5 ms | 5.0 to 9.9 ms | 5.9 to 12.8 ms |

* **Unchanged within the noise.** Every figure of the quiet run lies within or next to the first run's range. Reflection's registry starts as fast as before, although its runtime grew (§5).
* **The budgets of A-V8.** A further class's median of three fresh JVMs is 4.2 ms for `ScheduleEvent`, 3.9 ms for `GroupTerms` and 4.8 ms for `RequirementDraft` (first run: 5.26 ms), within 5 ms; `Booking`'s is 9.9 ms, still over it. From a fresh JVM to the first class's metadata AP0 took 140 to 145 ms, Hibernate 145 to 152 ms. Under load it was 156 to 198 ms against 159 to 201 ms, and AP0 was faster in each of the three repetitions.
* **Warm builds.** A new factory per build after warm-up takes 0.03 to 0.15 ms per class with AP0, and 1.5 to 3.4 ms with Hibernate, under load (first run: 0.02 to 0.16 and 0.53 to 1.59 ms).

## 5. Size

| | base: Reflection only | core: Reflection and validation | Growth | First run's growth |
|---|---|---|---|---|
| `fullLinkJS` `main.js` | 1,180,176 B | 1,796,375 B | **+616,199 B (+52 %)** | +615,973 B (+54 %) |
| The same, `gzip -9` | 176,542 B | 259,715 B | **+83,173 B (+47 %)** | +83,226 B (+49 %) |
| Native image | 15,544,320 B | 16,318,464 B | **+774,144 B (+5.0 %)** | +1,466,368 B (+9.8 %) |
| Code area / image heap | 7.03 / 7.38 MiB | 7.62 / 7.50 MiB | +0.59 / +0.12 MiB | +0.75 / +0.62 MiB |

* **On Scala.js the growth is the same.** In `fastLinkJS` it is 1,058,200 B against 1,057,178 B. Every group of `tools/js-breakdown.py` grows as before within 1,800 B: the core's own classes by exactly as much, its generated metadata by 707 B less, Reflection's runtime by 1,723 B more (`size.txt`). The gzipped growth of 83,173 B is within the budget of Q-V15, at most AP0's 83,226 B.
* **Reflection itself grew.** The base program, which uses Reflection only, grew from 1,130,912 to 1,180,176 B in `fullLinkJS` (+49,264 B), and its Reflection runtime in `fastLinkJS` from 732,339 to 837,996 B. That is Reflection's cost, paid by every framework in the family, not validation's.
* **The native growth halved, and not because of validation.** The base image grew by 569,344 B; its image heap by 0.50 MiB, and Reflection's `spi` package is now among its ten largest origins of code (204 KiB). The core image shrank by 122,880 B, mainly in `scala.collection.immutable` (799 to 688 KiB). The difference of the two is therefore smaller. Native image size has no budget; 10.2 gives the first run's value.

## 6. E-V4 and E-V10 repeated

`spikes/constraint-probe` was built from scratch against the new artifacts and run on the JVM, on Node.js and in the `Annotated` scope (`probe-sbt-run.txt`). Its `Booking` declares `addresses: List[Address @valid]`, `tags: List[String @NotBlank]` and `labels: Map[String @NotBlank, Int]`.

**The model has the annotations now.** On the snapshot of the first run, each annotated type argument was `Unsupported`. On revision 13 it is `Type.Annotated`, on the JVM and on Node.js alike:

```
tags: List[String @NotBlank]
  tpe structure: Applied(Class(scala/collection/immutable/List#),
                 ArraySeq(Annotated(Class(java/lang/String#),Vector(AnnotationData(probe/constraints/NotBlank#,Vector(),Vector())))))
```

The probe's own check, written before revision 13 against the case `Type.Annotated`, now finds the container element annotations of all three properties. The `AnnotationData` is structural, as Reflection's revision 13 says (Refl. rev. 13, 8.1). It names only the arguments the occurrence writes: for `@NotBlank` without arguments both lists are empty, and the defaults of `groups` and `message` are not in it.

**R101 and R110 remain.** The generator still reports the constructor of `Booking` as not invocable (R101) and the three properties as not updatable (R110). The reason has changed from an unsupported type to *"outside the renderable subset"*:

```
warning R101 …Domain.scala:17:25: constructor probe/app/Booking#`<init>`(). is not invocable: parameter addresses: List[Address @valid] is outside the renderable subset
warning R110 …Domain.scala:24:5: property probe/app/Booking#tags. is not updatable: its type List[String @NotBlank] or a bound of the class is outside the renderable subset
```

So revision 13 reads annotated types but cannot yet write them into generated code. For validation that means:
* **Reading works.** A validator could find the constraints of a type argument through `Type.Annotated`.
* **The class does not.** A case class that uses the syntax still loses its invocable constructor and the update of those properties. The syntax is therefore still not usable in application classes, and `@Each` stays the container syntax (ADR-V06).
* **A typed instance is further away than assumed.** Building one from `AnnotationData` needs the annotation class's defaults, which the data leaves out. The constructor dispatch of the annotation class has them (its `…WithDefaults` case, Refl. rev. 13, 10.1), as for `@OverridesAttribute`.

**What RR-V2 now asks.** The renderer should write `T @A` as `T`, the annotation dropped, wherever a signature is rendered: generated code needs no type annotation, and `List[String @NotBlank]` can be written `List[String]`. With that, R101 and R110 go away, and V6 can decide on the syntax with the model as it is.

**E-V10 is unchanged.** In the `Annotated` scope, only `MarkedForm` is described; `Booking`, `PlainForm`, `Address`, `Lambda` and `ZipCheck` are not, as before. RR-V1 stays as it is.

**The rest of the probe is unchanged.** Apart from the three annotated properties and the three new lines of its check, its output on the JVM and on Node.js is identical to the first run's, including `@SatisfiesFn` with a function argument (R102, `AnnotationInstanceUnavailable`) and the regular expressions.

## 7. Limits

* **One revision.** The re-run checks revision 13 (`0edbb13`). Reflection's `master` may move before V1 starts. Without a revision stamp (RR-V6), a later run can only tell the artifacts apart by publish time and checksum.
* **Not JMH, on a loaded machine.** As in the first run (report §13), with more load. The cold figures rest on one quiet run of three repetitions; the run under load is kept as evidence and not used for the budgets. The re-run does not separate a change of Reflection from load for `terms-invalid` (§4.1).
* **The probe is a spike.** E-V4 was repeated with the probe of draft 0.1, not with AP0's engine. AP0 does not use type-argument annotations.
* **Other users of the local repository.** Publishing replaced the `0.1.0-SNAPSHOT` that other projects on this machine resolve too. Scala EE CDI's artifacts, for one, were published on 2026-12-03 against the old snapshot. The old snapshot is kept in `ap0/target/reflection-snapshot-2026-12-03/` with its checksums.
