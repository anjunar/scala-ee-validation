# Evidence for `docs/ap0/report.md`

Everything here was run for AP0 on 2026-12-04. The files keep the output as it was printed, except for three kinds of line removed at capture (`x2-run.txt` and `size-js-runtime-scope.txt` are whole):
* the JDK's `WARNING` lines about sbt's own native access;
* in the suite files, the sbt log lines around the program's output;
* in `x5-cold.txt`, `x5-steady-sequential.txt` and `x5-steady-paired-*.txt`, every line but the result lines (`cold`, `warm`, `check`, `steady`).

The report cites the files by name. The re-run against Reflection revision 13 (`docs/ap0/rerun.md`) has its own files, in `rerun/`.

## Machine and versions

| | |
|---|---|
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load during the runs |
| JDK | Oracle GraalVM 25.3.4.1 (Java 25.0.4.1), also used for `native-image` |
| Build | sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0 (sbt plugin); Node.js 26.4.0 |
| Scala EE Reflection | `sbt-scala-ee-reflection` and its artifacts 0.1.0-SNAPSHOT, as published to the local Ivy repository on 2026-12-03 between 03:09 and 03:11 (report §11.3) |
| Hibernate Validator | 9.1.4.Final with Expressly 6.0.0, the version anjunar-stack uses; a dependency of `ap0/oracle` and `ap0/bench` only |
| anjunar-stack | `38b80ce8`, read only: the source of the copied classes and validators |
| Python | 3, for the two scripts in `ap0/tools/` |

## Files

| File | What it is | Report |
|---|---|---|
| `suite-jvm.txt` | The suite on the JVM | §3 |
| `suite-node-fastlinkjs.txt` | The suite on Node.js after `fastLinkJS` | §3 |
| `suite-node-fulllinkjs.txt` | The suite on Node.js after `fullLinkJS` | §3 |
| `suite-native.txt`, `suite-native-build.txt` | The suite as a native image: the executable's output (CRLF line ends) and the build log | §3 |
| `x2-hibernate-vs-ap0.txt` | `ap0.bench.X2`: Hibernate's lines against AP0's, in `Always` and default mode | §4 |
| `x2-lines-hibernate.txt` | `ap0.oracle.Oracle`: Hibernate's 68 lines, `<fixture> <path> <message key>` | §4 |
| `x2-run.txt` | `oracle/run` and `ap0.bench.X2` in one sbt call, as printed, with Hibernate's log: the `HV000271` warnings about `@Valid` on a container | §4.2 |
| `x5-before-optimisation.txt` | `ap0.bench.Bench`, all parts, with the engine before the optimisation round (sequential steady-state harness) | §6 |
| `engine-before-optimisation.scala.txt` | That engine's `Engine.scala`. The round's smaller changes to `Interpolator`, `Spi` and `Metadata` are described in the report | §6.3 |
| `x5-profile-before-optimisation.txt` | `tools/jfr-top.py` over JFR execution samples of `ap0.bench.Profile`, `booking-invalid` and `booking-valid`, 20 s each, before the round | §6.3 |
| `x5-after-optimisation.txt` | `ap0.bench.X2` and `ap0.bench.Bench`, all parts, after the round (sequential steady-state harness) | §6 |
| `x5-steady-sequential.txt` | Warm and steady state after the round, sequential harness, under load: the run that led to the paired harness | §6.2 |
| `x5-steady-paired-1.txt`, `x5-steady-paired-2.txt` | Steady state, paired harness: the figures of the report | §6.2 |
| `x5-cold.txt` | Metadata build, cold, three times: each class first in a fresh JVM, then all classes in one JVM | §6.4 |
| `x5-cold-booking-last.txt` | The same, with the suite's `Booking` last, three runs; the first two were disturbed by load | §6.4 |
| `notblank-hibernate.txt` | `ap0.bench.NotBlankCheck`: `@NotBlank`, Hibernate's validator against AP0's | §7 |
| `size.txt` | Sizes of the two size programs: `fullLinkJS` (raw and `gzip -9`), `fastLinkJS` by origin (`tools/js-breakdown.py`), native images | §8 |
| `size-sbt.txt` | Linking and running the size programs on Node.js; `writeClasspath` | §8 |
| `size-js-runtime-scope.txt` | The first run of `sizeBaseJs/run`, before `ap0/build.sbt` had `jsRuntimeOnCompile`: *"No … ReflectionProvider found"* | §8, §11.1 |
| `size-native-base-build.txt`, `size-native-core-build.txt` | The size programs' native-image build logs | §8 |

## Commands

From `ap0/`. sbt was run as `sbt --server -batch <commands>`; the commands below leave out `--server -batch`.

```sh
# X1: the suite on the JVM and on Node.js (fastLinkJS), then after fullLinkJS
sbt suiteJvm/run suiteJs/run
sbt "set suiteJs/scalaJSStage := FullOptStage" suiteJs/run

# X2: Hibernate's lines, then the comparison
sbt oracle/run "bench/runMain ap0.bench.X2"

# X5: all parts (cold, warm, steady), or one part
sbt "bench/runMain ap0.bench.Bench"
sbt "bench/runMain ap0.bench.Bench cold"
sbt "bench/runMain ap0.bench.Bench steady"
sbt "bench/runMain ap0.bench.Cold ours ap0.bench.BBooking ap0.suite.ScheduleEvent ap0.suite.GroupTerms ap0.suite.RequirementDraft ap0.suite.Booking"

# X5: a profile (forward slashes in the path for sbt's `set`)
sbt 'set bench/run/javaOptions += "-XX:StartFlightRecording=filename=C:/…/booking-invalid.jfr"' "bench/runMain ap0.bench.Profile booking-invalid 20"
jfr print --events jdk.ExecutionSample booking-invalid.jfr > booking-invalid.samples.txt
python tools/jfr-top.py booking-invalid.samples.txt booking-valid.samples.txt

# @NotBlank against Hibernate
sbt "bench/runMain ap0.bench.NotBlankCheck"

# Size: link, run, and write the class paths for native-image
sbt sizeBaseJs/fastLinkJS sizeCoreJs/fastLinkJS sizeBaseJs/fullLinkJS sizeCoreJs/fullLinkJS \
    "set sizeBaseJs/scalaJSStage := FullOptStage" "set sizeCoreJs/scalaJSStage := FullOptStage" \
    sizeBaseJs/run sizeCoreJs/run writeClasspath
python tools/js-breakdown.py target/out/sjs1/scala-3.9.0/sizebasejs/sizebasejs-fastopt/main.js \
                             target/out/sjs1/scala-3.9.0/sizecorejs/sizecorejs-fastopt/main.js
```

```powershell
# X1 and size: the native images (writeClasspath has written target\native-cp*.txt)
native-image.cmd --exact-reachability-metadata -cp (Get-Content target\native-cp.txt -Raw).Trim() ap0.suite.Suite -o target\native\suite
.\target\native\suite.exe
native-image.cmd --exact-reachability-metadata -cp (Get-Content target\native-cp-size-base.txt -Raw).Trim() ap0.size.Main -o target\native\size-base
native-image.cmd --exact-reachability-metadata -cp (Get-Content target\native-cp-size-core.txt -Raw).Trim() ap0.size.Main -o target\native\size-core
```

The suite's native image was also given `--no-fallback`. GraalVM 25.3 only prints that the option is deprecated (`suite-native-build.txt`), and the size images were built without it.
