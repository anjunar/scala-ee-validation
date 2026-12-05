# Phase V1: evidence

The outputs that `docs/v1/report.md` cites, and that `docs/ARCHITECTURE.md` cites as E-V32 to E-V35. They were all run on 2026-12-04 on the final code of V1, except where a file says it records an earlier state. The scripts are in `docs/v1/tools/`, and the code is in the repository's modules (`build.sbt`).

## Machine and versions

* Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load (as in AP0).
* Oracle GraalVM 25.3.4.1 (Java 25.0.4.1), used for the JVM and for `native-image`.
* sbt 2.1.2, Scala 3.9.0, Scala.js 1.23.0, Node.js 26.4.0.
* Scala EE Reflection 0.1.0-SNAPSHOT from the local Ivy repository: revision 13, `master` `0edbb13`, published by AP0's re-run on 2026-12-04 between 17:19:59 and 17:24:27. The checksums in `reflection-artifacts.txt` are identical to the re-run's (`docs/ap0/evidence/rerun/reflection-artifacts.txt`), because the artifacts carry no revision of their own (RR-V6).
* Hibernate Validator 9.1.4.Final with Expressly 6.0.0, in the benchmark module only.

Every sbt command below runs from the repository root as `sbt --server -batch <commands> </dev/null`, with the JVM's `WARNING` lines filtered out.

## Files

### Suite, scan, X2 (E-V32)

| File | What it is | Command |
|---|---|---|
| `sbt-final.txt` | The final batch: the suite on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`; the size programs; `forbiddenApiScan`; `writeClasspath`; X2. Its last command, `Golden`, failed there because Git Bash rewrote the path argument, and was run again on its own (`sbt-golden.txt`) | `scalaEeValidationTests/run`, `scalaEeValidationTestsJS/run`, `set LocalProject("scalaEeValidationTestsJS") / scalaJSStage := FullOptStage`, `scalaEeValidationTestsJS/run`, `sizeBaseJS/fastLinkJS`, `sizeCoreJS/fastLinkJS`, the stage set to `FullOptStage` for `sizeBaseJS` and `sizeCoreJS`, `sizeBaseJS/run`, `sizeCoreJS/run`, `forbiddenApiScan`, `writeClasspath`, `bench/runMain com.anjunar.scalaee.validation.bench.X2` |
| `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt` | The suite's 353 lines on each platform, cut from `sbt-final.txt` (from `platform` to `summary`) | As above |
| `suite-native.txt` | The same from the native image | `target\native\conformance.exe` |
| `native-suite-build.txt` | The image's build, with `--exact-reachability-metadata` and no configuration file | PowerShell: `native-image --exact-reachability-metadata -cp (Get-Content target\native-cp-tests.txt) com.anjunar.scalaee.validation.tests.Conformance -o target\native\conformance` |
| `x2-run.txt` | X2's lines from `sbt-final.txt`: Hibernate's 68 lines against ours, in both cross-property modes | `bench/runMain ...bench.X2` |
| `sbt-golden.txt` | The golden files written again from Hibernate and the JDK into a scratch directory; each was byte-identical to the file in `scala-ee-validation-tests/src/main/golden/` (`cmp`) | `MSYS_NO_PATHCONV=1 sbt ... "bench/runMain com.anjunar.scalaee.validation.bench.Golden <directory>"` |

The four suite files are identical but for their first line (`platform jvm`, `platform js`, `platform native`): `diff <(tail -n +2 suite-jvm.txt) <(tail -n +2 suite-<other>.txt)` prints nothing for each. The scan's result is the line `forbiddenApiScan: 20 sources, 352 class files, 0 hits` in `sbt-final.txt`.

### The built-ins against Hibernate (E-V33)

The suite's checks `builtins-golden-complete`, `builtins-hibernate`, `builtins-deviations-used` and `shortest-decimal` in the suite files, with the summary line `builtins 668 inputs, 19 deviations from Hibernate on purpose`. The golden files themselves are in `scala-ee-validation-tests/src/main/golden/`, reproduced by `sbt-golden.txt`.

### Size (E-V34)

| File | What it is | Command |
|---|---|---|
| `size.txt` | `main.js` of `size/base` and `size/core` after `fullLinkJS` and `fastLinkJS`, raw and `gzip -9`; the growth and the budget | `stat -c %s` and `gzip -9 -c ... \| wc -c` on `target/out/sjs1/scala-3.9.0/scala-ee-validation-size-{base,core}/...-{opt,fastopt}/main.js`, after `sbt-final.txt` |
| `size-breakdown.txt` | The growth in `fastLinkJS` by origin | `python ap0/tools/js-breakdown.py <base fastopt main.js> <core fastopt main.js>` |
| `reach-experiments.txt` | Three series of the reach variants A and A+B: two on earlier states of the code, the third (`final2`) on the final code | Per variant: `python docs/v1/tools/reach-variant.py <original Constraints.scala> <Constraints.scala> A\|AB`, then `sbt sizeCoreJS/fullLinkJS` and the size of `main.js`; afterwards the original restored and its SHA-1 checked (`883991245518cace15a818a065dd89ad07be60c8`), and `sizeCoreJS/fullLinkJS` run again, which gave the baseline's size |
| `native-size-base-build.txt`, `native-size-core-build.txt` | The two size programs as native images | PowerShell: `native-image --exact-reachability-metadata -cp (Get-Content target\native-cp-size-{base,core}.txt) com.anjunar.scalaee.validation.size.Main -o target\native\size-{base,core}` |

### Speed (E-V35)

| File | What it is | Command |
|---|---|---|
| `sbt-x5.txt`, `x5-all.txt` | The benchmark as AP0 ran it: cold (each class first in a fresh JVM; then the registry, the factory and every class in one fresh JVM; three rounds), warm, and steady state; then steady state a second time. `x5-all.txt` holds the result lines | `bench/runMain com.anjunar.scalaee.validation.bench.Bench`, `bench/runMain com.anjunar.scalaee.validation.bench.Bench steady` |
| `sbt-x5-cold-2.txt`, `x5-cold-2.txt` | The cold part a second time, with nothing else running | `bench/runMain com.anjunar.scalaee.validation.bench.Bench cold` |
| `x5-before-cold-rewrite.txt` | The benchmark's result lines on the code before V1's work on the cold path (an earlier state) | As `sbt-x5.txt` |
| `x5-cold-paired-1.txt`, `x5-cold-paired-2.txt` and their `-summary.txt` | Paired cold runs, each pair a fresh JVM with the core before the work on the cold path ("before") and one with the core after it ("after"), alternating: 7 pairs after the first round of that work, 9 pairs after the second, which is the final code | `sbt writeClasspath bench/Compile/packageBin`, then `bash docs/v1/tools/cold-paired.sh <the core jar before> <pairs>` and `python docs/v1/tools/cold-paired.py <output>` |
| `x5-cold-profile.txt` | JFR execution samples of 40 fresh JVMs each, before the second round and after it: the first build (registry, factory, `BBooking`) and `Booking`'s build after a pause | Per JVM: `java -Xms1g -Xmx1g "-XX:StartFlightRecording:filename=r<i>.jfr,settings=profile,jdk.ExecutionSample#period=1ms" -cp <target/bench-cp.txt> com.anjunar.scalaee.validation.bench.Profile cold com.anjunar.scalaee.validation.bench.BBooking com.anjunar.scalaee.validation.tests.Booking`, then `jfr print --stack-depth 200 --events jdk.ExecutionSample`; summarised with `python docs/v1/tools/cold-profile.py second\|first split\|reflection "<glob>"` |
| `x5-profile-times-before.txt`, `x5-profile-times-after.txt` | The times those profiled JVMs printed (`profile cold Booking <ms> ms`). Under 1 ms sampling they are 10 to 29 ms and are not a measurement of A-V8 | As above |

The raw JFR prints (34 MB) stayed in `target/v1/prof/` and are not kept here; the commands above make them again.

### Versions of the artifacts

`reflection-artifacts.txt`: the modification times of the Reflection artifacts' `ivy.xml` files and the SHA-256 of their jars, recorded during V1.
