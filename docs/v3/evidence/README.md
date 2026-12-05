# Phase V3: evidence

The outputs that `docs/v3/report.md` cites, and that `docs/ARCHITECTURE.md` cites as E-V41 to E-V44. They were run on 2026-12-05 on the final code of V3, between 00:59 and 01:02, except the spike (00:42). The code is in the repository's modules (`build.sbt`) and in `spikes/time-tzdb/`.

## Machine and versions

* Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load.
* Oracle GraalVM 25.3.4.1 (Java 25.0.4.1), used for the JVM and for `native-image`.
* sbt 2.1.2, Scala 3.9.0, Scala.js 1.23.0, Node.js 26.4.0; scala-java-time 2.6.0 on Scala.js.
* Scala EE Reflection 0.1.0-SNAPSHOT from the local Ivy repository, revision 13, `master` `0edbb13`: the artifacts of V1 and V2, with the same checksums (`reflection-artifacts.txt`).
* Hibernate Validator 9.1.4.Final with Expressly 6.0.0, in the benchmark module only.

Every sbt command below runs from the repository root as `sbt --server -batch <commands> </dev/null`, with the JVM's `WARNING` lines filtered out. Hibernate's `HV000185` warnings, which its `ParameterMessageInterpolator` logs for each message with EL while `Golden` writes verdicts, are filtered out too. Two `[success]` lines count errors (`, 4 errors`) with no `[error]` line and no failed task, as in V1's `sbt-final.txt`; the tasks of those lines succeeded.

## Files

### The suite on three platforms (E-V41)

| File | What it is | Command |
|---|---|---|
| `sbt-final.txt` | The final batch: the suite on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`; `forbiddenApiScan`; the size programs after `fullLinkJS` and `fastLinkJS`; `writeClasspath`; the golden files written again into a scratch directory | `scalaEeValidationTests/run`, `scalaEeValidationTestsJS/run`, `set LocalProject("scalaEeValidationTestsJS") / scalaJSStage := FullOptStage`, `scalaEeValidationTestsJS/run`, `forbiddenApiScan`, the stage set to `FullOptStage` for `sizeBaseJS` and `sizeCoreJS`, `sizeBaseJS/fullLinkJS`, `sizeCoreJS/fullLinkJS`, the stage set back to `FastOptStage`, `sizeBaseJS/fastLinkJS`, `sizeCoreJS/fastLinkJS`, `writeClasspath`, `bench/runMain com.anjunar.scalaee.validation.bench.Golden <scratch directory>` (with `MSYS_NO_PATHCONV=1`, so that Git Bash leaves the path alone) |
| `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt` | The suite's 408 lines on each platform, cut from `sbt-final.txt` (from `platform` to `summary`) | As above |
| `suite-native.txt` | The same from the native image, its line ends converted from CRLF | `target/native/conformance.exe \| tr -d '\r'` |
| `native-suite-build.txt` | The image's build, with `--exact-reachability-metadata` and no configuration file | PowerShell: `native-image --exact-reachability-metadata -cp (Get-Content target\native-cp-tests.txt) com.anjunar.scalaee.validation.tests.Conformance -o target\native\conformance` |

Each suite file ends with `summary 175 passed, 0 failed`. The four files are identical but for their first line (`platform jvm`, `platform js`, `platform native`) and the line `v3-platform`, which counts the JVM's and the native image's own cases and reads "none of its own" on Scala.js: `diff <(tail -n +2 suite-jvm.txt) <(tail -n +2 suite-<other>.txt)` prints only that line for Node.js and nothing for native, and the two Node.js files are identical. Without the lines V3 added (`v3 `, `v3-platform `, `v3msg `, `idna `, `check ok v3-`, `check ok idna-`) and the summary, `suite-jvm.txt` is identical to `docs/v2/evidence/suite-jvm.txt`.

### The vectors against Hibernate (E-V42)

The checks `v3-golden-complete`, `v3-hibernate-tests`, `v3-hibernate-golden`, `v3-transcription`, `v3-duration-messages`, `v3-extras-messages`, the sixteen `v3-v109-*`, `v3-clock-default-system`, `v3-time-order-valid` and `v3-time-order-broken` in the suite files, and the lines:

* `v3 1082 inputs in 193 cases: 903 with the verdict of a Hibernate test, 23 that only Hibernate's own verdict judges, 156 edge cases of this project; 0 deviations from Hibernate on purpose`;
* `v3-platform jvm: 34 inputs of @Normalized and JapaneseDate, 22 with the verdict of a Hibernate test, 12 edge cases`;
* `v3msg de …`, the German messages for review, and `v3 time-order …`.

The golden file `scala-ee-validation-tests/src/main/golden/v3-hibernate.txt` holds Hibernate's 1,116 verdicts and its 14 English messages. In `sbt-final.txt`, `Golden` wrote all five golden files again into a scratch directory, and each was byte-identical to the file in `scala-ee-validation-tests/src/main/golden/` (`cmp`).

### The IDNA against the JDK (E-V43)

| File | What it is | Command |
|---|---|---|
| The suite files | The checks `idna-golden-complete`, `idna-jdk`, `idna-deviations-used` and the line `idna 56 domains, 11 deviations from the JDK, documented`. The golden file is `scala-ee-validation-tests/src/main/golden/idna-jdk.txt` | As above |
| `jdk-idna-data.txt` | The sizes of the JDK's nameprep profile and normalisation data | `jimage list --verbose <GraalVM>/lib/modules`, filtered |

### Platforms, the core, the size (E-V44)

| File | What it is | Command |
|---|---|---|
| `spike-time-tzdb.txt` | `spikes/time-tzdb/`: scala-java-time on Node.js without and with scala-java-time-tzdb, under `TZ=Europe/Berlin` and `TZ=UTC`; and `-time`'s Scala.js `SystemClock.scala`, compiled from the module's sources without tzdb | From `spikes/time-tzdb/`, in Git Bash: `for tz in Europe/Berlin UTC; do TZ=$tz sbt --server -batch bare/run tzdb/run fallback/run </dev/null; done` |
| `size.txt` | `main.js` of `size/base` and `size/core` after `fullLinkJS`, raw and `gzip -9`; the growth against the budget and against V2 | `stat -c %s` and `gzip -9 -c ... \| wc -c` on `target/out/sjs1/scala-3.9.0/scala-ee-validation-size-{base,core}/...-opt/main.js`, after `sbt-final.txt` |
| `size-breakdown.txt` | The growth in `fastLinkJS` by origin, to compare with `docs/v1/evidence/size-breakdown.txt` | `python ap0/tools/js-breakdown.py <base fastopt main.js> <core fastopt main.js>` |
| `reflection-artifacts.txt` | The modification times of the Reflection artifacts' `ivy.xml` files and the SHA-256 of their jars, recorded after the last run; identical to V2's | `date -r` and `sha256sum` in the local Ivy repository |

The scan's result is the line `forbiddenApiScan: 21 sources, 356 class files, 0 hits` in `sbt-final.txt`.
