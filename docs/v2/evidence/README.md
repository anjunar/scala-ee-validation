# Phase V2: evidence

The outputs that `docs/v2/report.md` cites, and that `docs/ARCHITECTURE.md` cites as E-V36 to E-V40. They were all run
on 2026-12-04 on the final code of V2, except where a file says it records an earlier state.

## Machine and versions

* Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load: other builds ran during parts of V2.
* Oracle GraalVM 25.3.4.1 (Java 25.0.4.1).
* sbt 2.1.2, Scala 3.9.0, Scala.js 1.23.0, Node.js 26.4.0.
* Scala EE Reflection 0.1.0-SNAPSHOT from the local Ivy repository: revision 13, `master` `0edbb13`, the artifacts V1
  used, with the same modification times and checksums (`reflection-artifacts.txt`, recorded after V2's last run).

Every sbt command below runs from the repository root as `sbt --server -batch <commands> </dev/null`, with the JVM's
`WARNING` lines filtered out.

## Files

### The include list (E-V36)

| File | What it is | Command |
|---|---|---|
| `spike-annotated-include.txt` | Three modules over one source: `reflectionScope := Annotated`; the same with `reflectionInclude` naming the classes; `All`. Each prints which classes the registry describes: `app.Plain` (property constraints only) is described only under `All` | In `spikes/annotated-include/`: `sbt annotated/run included/run all/run` |

### The scripted tests (E-V37)

| File | What it is | Command |
|---|---|---|
| `scripted-all.txt` | The final run of all five scripted tests, `catalog`, `diagnostics`, `es2018`, `hundred` and `wiring`: 5 passed, 245 s | `plugin/scripted` |
| `scripted-cycle-log.txt`, `scripted-cycle-jstack.txt` | The first run of `diagnostics`, stopped after the first module, and a thread dump of the nested sbt: every task thread idle, the main thread waiting on a task (the cycle of report §6, item 6). The log ends where the run was stopped | `plugin/scripted validation/diagnostics`; `jstack <pid>` |
| `scripted-diagnostics-before-fixes.txt` | The second run of `diagnostics`, after the cycle was fixed: every case passed, with the stack traces, the `?` and the `\` in positions that report §4.7 describes; and `v207` at 4.5 s while another build ran | `plugin/scripted validation/diagnostics` |

In the nested sbt's log, non-ASCII characters that the plugin logs or a forked `run` prints appear as `�`; the
reports, which the tests read back, have them right (report §4.7).

### The check's time for 100 classes (E-V38)

The `validation/hundred` part of `scripted-all.txt`: three lines `info V301 - summary: 101 classes described, ...; <n>
ms`, each followed by `validationCheck[app]: no errors, in <n> ms (forked JVM)`, then `up to date`.

### V111 (E-V39)

| File | What it is | Command |
|---|---|---|
| `regex-gate.txt` | The gate's verdict for each of the 73 patterns of `scala-ee-validation-bench/regex/shared/Corpus.scala` | `regexGate/run` |
| `regex-js-ES5_1.txt`, `regex-js-ES2015.txt`, `regex-js-ES2018.txt` | Whether Scala.js's `java.util.regex` compiles each pattern on Node.js, linked for that version | `set regexOracleJS / scalaJSLinkerConfig ~= (_.withESFeatures(_.withESVersion(org.scalajs.linker.interface.ESVersion.<v>)))`, `regexOracleJS/run`, one sbt per version |
| `regex-oracle.txt` | The comparison: 73 patterns, 0 disagreements | `python docs/v2/tools/regex-oracle.py regex-gate.txt 2011=regex-js-ES5_1.txt 2015=regex-js-ES2015.txt 2018=regex-js-ES2018.txt corpus=scala-ee-validation-bench/regex/shared/Corpus.scala` |

The cross-built module is the `validation/es2018` part of `scripted-all.txt`.

### The core, the check over the suite's module, the size (E-V40)

| File | What it is | Command |
|---|---|---|
| `sbt-suite.txt` | The conformance suite on the JVM and on Node.js after `fastLinkJS`, `forbiddenApiScan`, and the check's compilation | `scalaEeValidationTests/run`, `scalaEeValidationTestsJS/run`, `forbiddenApiScan`, `check/compile` |
| `suite-jvm.txt`, `suite-node-fastlinkjs.txt` | The suite's 353 lines on each platform, cut from `sbt-suite.txt` (from `platform` to `summary`), each byte-identical to the file of the same name in `docs/v1/evidence/` (`cmp`) | As above |
| `check-suite-module.txt`, `check-suite-module.args` | The check run directly over the suite's module: 21 errors, 10 warnings, 1 info, 1 hint. The argument file holds the class path: the suite's JAR, its dependencies and the check's classes | `java @check-suite-module.args com.anjunar.scalaee.validation.check.Main --module com_anjunar_scala_ee_validation_tests --report <file>` |
| `sbt-size.txt`, `size.txt` | `fullLinkJS` of V1's size programs, raw and `gzip -9`, against V1's | `set LocalProject("sizeBaseJS") / scalaJSStage := FullOptStage`, the same for `sizeCoreJS`, `sizeBaseJS/fullLinkJS`, `sizeCoreJS/fullLinkJS`; then `stat -c %s` and `gzip -9 -c ... \| wc -c` on each `main.js` |
| `reflection-artifacts.txt` | The modification times of the Reflection artifacts' `ivy.xml` files and the SHA-256 of their jars | `date -r`, `sha256sum` in `~/.ivy2/local/com.anjunar/` |
