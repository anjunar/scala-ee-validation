# Evidence for `docs/ap0/rerun.md`

AP0's re-run against Scala EE Reflection revision 13, on 2026-12-04 between 17:19 and 17:40. AP0's sources were the first run's; only the Reflection artifacts differed. The files keep the output as it was printed, with two kinds of line removed at capture:
* the JDK's `WARNING` lines about sbt's own native access, in every sbt log;
* in the suite, X2 and NotBlank files, the sbt log lines around the program's output (the whole sbt logs are `sbt-*.txt`).

The X5 files keep only the result lines (`bench`, `cold`, `warm`, `check`, `steady`), as in the first run; the whole sbt logs of X5 are `sbt-x5.txt` and `sbt-x5-cold-2.txt`.

## Machine and versions

As in the first run (`../README.md`), except Reflection:

| | |
|---|---|
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load during the runs, among it Java processes of other projects. During parts of the two runs in `sbt-x5.txt`, a recursive text search of the re-run also ran for about two minutes |
| JDK | Oracle GraalVM 25.3.4.1 (Java 25.0.4.1), also used for `native-image` |
| Build | sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0 (sbt plugin); Node.js 26.4.0 |
| Scala EE Reflection | `master` `0edbb13` (2026-12-04 08:41, draft 0.9 revision 13), working tree clean. Built and published to the local Ivy repository by this re-run, 2026-12-04 17:19:59 to 17:24:27, as `0.1.0-SNAPSHOT` (`reflection-publish.txt`, `reflection-artifacts.txt`). The snapshot the first run used (2026-12-03, 03:09 to 03:11) was moved aside first, with its checksums, to `ap0/target/reflection-snapshot-2026-12-03/` (not part of the repository) |
| Hibernate Validator | 9.1.4.Final with Expressly 6.0.0 |

## Files

| File | What it is |
|---|---|
| `reflection-publish.txt` | Reflection's `sbt publishLocal` at `0edbb13`, with start and end time and exit code |
| `reflection-artifacts.txt` | The eight Reflection artifacts: revision, publish times (`ivy.xml`), SHA-256 of the jars |
| `compile.txt` | `clean`, the class paths of `coreJvm` and `coreJs`, and `compile` of every AP0 project against the new artifacts. No source was changed |
| `sbt-x1-x2-notblank.txt` | The `libraryDependencies` of `sizeBaseJs` and `coreJs`; `suiteJvm/run`, `suiteJs/run`, `oracle/run`, `ap0.bench.X2`, `ap0.bench.NotBlankCheck` |
| `sbt-fulllinkjs-size.txt` | `suiteJs/run` after `fullLinkJS`; linking and running the size programs; `writeClasspath` |
| `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt` | The suite's output, cut from the two sbt logs |
| `suite-native.txt`, `native-suite-build.txt` | The suite as a native image: the executable's output (CRLF line ends) and the build log |
| `x2-lines-hibernate.txt`, `x2-hibernate-vs-ap0.txt` | Hibernate's 68 lines, and the comparison with AP0's |
| `notblank-hibernate.txt` | `@NotBlank`, Hibernate's validator against AP0's |
| `size.txt` | Sizes of the two size programs, as in the first run |
| `native-size-base-build.txt`, `native-size-core-build.txt` | The size programs' native-image build logs |
| `x5-all.txt` | `ap0.bench.Bench`, all parts: cold (three times), warm, steady state (paired run 1). Its cold part was disturbed by load (`rerun.md` §4.2) |
| `x5-steady-paired-2.txt` | `ap0.bench.Bench steady`: paired run 2 |
| `x5-cold-2.txt` | `ap0.bench.Bench cold`, run again: the cold figures of the report |
| `sbt-x5.txt`, `sbt-x5-cold-2.txt` | The whole sbt logs of the three X5 runs |
| `probe-sbt-run.txt` | `spikes/constraint-probe`: `clean appJvm/run appJs/run appScoped/run`, for E-V4 and E-V10 |

## Commands

From `ap0/`, with `sbt --server -batch` (left out below). The re-run used the first run's commands (`../README.md`) and these:

```sh
# Reflection, from its own checkout (its sources unchanged)
sbt publishLocal

# Build from scratch against the new artifacts
sbt clean "show coreJvm/Compile/dependencyClasspath" "show coreJs/Compile/dependencyClasspath" compile

# X1, X2, NotBlank
sbt "show sizeBaseJs/libraryDependencies" "show coreJs/libraryDependencies" suiteJvm/run suiteJs/run oracle/run \
    "bench/runMain ap0.bench.X2" "bench/runMain ap0.bench.NotBlankCheck"

# fullLinkJS and size
sbt "set suiteJs/scalaJSStage := FullOptStage" suiteJs/run sizeBaseJs/fastLinkJS sizeCoreJs/fastLinkJS \
    sizeBaseJs/fullLinkJS sizeCoreJs/fullLinkJS "set sizeBaseJs/scalaJSStage := FullOptStage" \
    "set sizeCoreJs/scalaJSStage := FullOptStage" sizeBaseJs/run sizeCoreJs/run writeClasspath

# X5
sbt "bench/runMain ap0.bench.Bench" "bench/runMain ap0.bench.Bench steady"
sbt "bench/runMain ap0.bench.Bench cold"

# E-V4 and E-V10, from spikes/constraint-probe/
sbt clean appJvm/run appJs/run appScoped/run
```

The native images were built into `target\native-rerun\` with the first run's `native-image` commands, all three without `--no-fallback`.
