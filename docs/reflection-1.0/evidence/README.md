# Validation on Scala EE Reflection 1.0: evidence

The outputs that `docs/reflection-1.0/report.md` cites, and that `docs/ARCHITECTURE.md` cites as E-V45 to E-V47. They were run on 2026-12-05 after the Reflection artifacts were written (07:01) and until 07:19, on V3's code with one change: the build consumes Scala EE Reflection 1.0.0-SNAPSHOT instead of 0.1.0-SNAPSHOT (`build.sbt`'s `reflectionV`, `project/plugins.sbt`). The scripts are in `docs/reflection-1.0/tools/`.

## Machine and versions

* Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load.
* Oracle GraalVM 25.3.4.1 (Java 25.0.4.1), used for the JVM, for the AOT cache and for `native-image`.
* sbt 2.1.2, Scala 3.9.0, Scala.js 1.23.0, Node.js 26.4.0; scala-java-time 2.6.0 on Scala.js.
* Scala EE Reflection 1.0.0-SNAPSHOT from the local Ivy repository, written there on 2026-12-05 between 06:59 and 07:01, not by this project (`reflection-artifacts.txt`). For the paired cold runs also 0.1.0-SNAPSHOT, revision 13, the artifacts of V1 to V3 (`docs/v3/evidence/reflection-artifacts.txt`).
* Hibernate Validator 9.1.4.Final with Expressly 6.0.0, in the benchmark module only.

Every sbt command below runs from the repository root as `sbt --server -batch <commands> </dev/null`, with the JVM's `WARNING` lines and Hibernate's `HV000185` warnings filtered out. Some `[success]` lines count errors (`, 4 errors`) with no `[error]` line and no failed task, as in V1 to V3.

## Files

### The build and the suite (E-V45)

| File | What it is | Command |
|---|---|---|
| `sbt-clean-compile.txt` | Every module compiled from clean against Reflection 1.0, main and test sources, with Reflection's diagnostics: 268 R103 and 4 R116 (the benchmark's Java annotations), 8 R122 (classes outside the `Annotated` scope's selection), and the 2 R112 of the suite's deliberately unreadable property. No source changed | `clean`, `compile`, `Test/compile` (ended 07:09) |
| `sbt-final.txt` | The batch of V3's `sbt-final.txt`, unchanged: the suite on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`; `forbiddenApiScan`; the size programs; `writeClasspath`; the golden files written again into a scratch directory, each byte-identical to `scala-ee-validation-tests/src/main/golden/` (`cmp`) | As in `docs/v3/evidence/README.md` (07:09 to 07:10) |
| `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt` | The suite's 408 lines on each platform, cut from `sbt-final.txt` | As above |
| `suite-native.txt` | The same from the native image, its line ends converted from CRLF | `target/native/conformance.exe \| tr -d '\r'` (07:12) |
| `native-suite-build.txt` | The image's build with `--exact-reachability-metadata` and no configuration file: 20.16 MiB in 56.7 s (V3: 20.15 MiB) | PowerShell: `native-image --exact-reachability-metadata -cp (Get-Content target\native-cp-tests.txt) com.anjunar.scalaee.validation.tests.Conformance -o target\native\conformance` (07:11 to 07:12) |
| `scripted-all.txt` | The plugin's five scripted tests, `catalog`, `diagnostics`, `es2018`, `hundred` and `wiring`: 5 passed, 236 s. Each nested build resolves Reflection's plugin 1.0.0-SNAPSHOT through `sbt-scala-ee-validation`, published locally with the core and the check by `scriptedDependencies`, as in V2 | `plugin/scripted` (07:12 to 07:16) |
| `reflection-artifacts.txt` | The modification times of the Reflection 1.0.0-SNAPSHOT `ivy.xml` files and the SHA-256 of their jars | `date -r` and `sha256sum` in `~/.ivy2/local/com.anjunar/` |

Each of the four suite files is byte-identical to the file of the same name in `docs/v3/evidence/` (`cmp`). The scripted tests report each Reflection and Validation diagnostic as often as V2's `scripted-all.txt` does (counted by code: `grep -o "(info|warning|error) [RV][0-9]{3}" | sort | uniq -c`), among them the 4 V201 of the `Annotated` scope (RR-V1) and the 2 R101 and 2 R110 of an annotated type argument (RR-V2). The scan's line is `forbiddenApiScan: 21 sources, 356 class files, 0 hits`.

### The size (E-V46)

| File | What it is | Command |
|---|---|---|
| `size.txt` | `main.js` of `size/base` and `size/core` after `fullLinkJS`, raw and `gzip -9`; the growth against the budget and against V3 | `stat -c %s` and `gzip -9 -c ... \| wc -c`, after `sbt-final.txt` |
| `size-breakdown.txt` | The growth in `fastLinkJS` by origin, to compare with `docs/v3/evidence/size-breakdown.txt` | `python ap0/tools/js-breakdown.py <base fastopt main.js> <core fastopt main.js>` |

### `Booking`'s cold time and the AOT cache (E-V47)

| File | What it is | Command |
|---|---|---|
| `cold-triplets-1.txt`, `cold-triplets-2.txt` and their `-summary.txt` | Cold metadata builds of `bench.Cold` (the registry, the factory, `BBooking` first, then `Booking`, `ScheduleEvent`, `GroupTerms` and `RequirementDraft`), each in a fresh JVM with `-Xms1g -Xmx1g`, in rounds of three: on Reflection 0.1.0-SNAPSHOT (`r013`), on 1.0.0-SNAPSHOT (`r10`), and on 1.0.0-SNAPSHOT with JDK 25's AOT cache (`r10aot`, JEP 514, trained once with `-XX:AOTCacheOutput`, 21.1 MB). 9 rounds, then 15; the order within a round alternates. Each run is followed by the JVM's wall time from launch to exit | `sbt writeClasspath bench/Compile/packageBin`, and the same in a scratch copy of the code with Reflection 0.1.0-SNAPSHOT (07:14); then `bash docs/reflection-1.0/tools/cold-triplets.sh <the copy's target/bench-cp.txt> <rounds>` and `python docs/reflection-1.0/tools/cold-triplets.py <output>` (07:17 and 07:18) |

The scratch copy is this repository's code without `target/`, `docs/`, `ap0/` and `spikes/`, with the two version lines set back to 0.1.0-SNAPSHOT; it is not kept. The AOT cache is trained on the program it then runs, which is its best case.
