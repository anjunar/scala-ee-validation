# Evidence for `docs/ARCHITECTURE.md`

Every experiment was run for the architecture document on 2026-12-03. Its output is kept here as it was printed; the
document cites it as E-V*n* (Appendix A). The experiments are probes, not an implementation: they show what Scala EE
Reflection, the Scala 3 compiler and the three platforms do today, and nothing in `spikes/` is meant to be reused.

## Machine and versions

| | |
|---|---|
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB |
| JDK | Oracle GraalVM 25.3.4.1 (Java 25.0.4.1), also used for `native-image` |
| Build | sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0 (sbt plugin); Node.js 26.4.0 |
| scala-cli | 1.16.0, with its default Scala.js version, for the single-file probes |
| Scala EE Reflection | `sbt-scala-ee-reflection` 0.1.0-SNAPSHOT from the local Ivy repository, built from `scala-ee-reflection` `master` `607d1e6` (draft 0.9 revision 9) |
| anjunar-stack | `38b80ce8` of 2026-12-03 (read only); counted first at `d49d3a84` of 2026-12-02 with the same numbers |

## Files

| File | What it is |
|---|---|
| `raw-sbt-run.txt` | The constraint probe (`spikes/constraint-probe`) built and run on the JVM (`appJvm`), on Node.js (`appJs`) and with `reflectionScope := Annotated` (`appScoped`), with the generator's diagnostics; then `writeClasspath` |
| `raw-native-build.txt`, `raw-native-run.txt` | The same probe as a native image: the build log and the executable's output |
| `platform-diff.txt` | The three outputs compared line by line |
| `raw-platform-js.txt` | The single-file probes of `spikes/platform-js`, each on the JVM and on Node.js |
| `raw-typed-dependencies.txt` | `spikes/typed-dependencies` on the JVM and on Node.js |
| `anjunar-usage.txt` | Counts over anjunar-stack by `spikes/usage-count/count.sh`, with `members.py` (members by kind) and `patterns.py` (pattern portability) |

## Commands

```sh
# E-V1 to E-V7, E-V10, E-V15 (JVM, Node.js, Annotated scope); the class path for the native image
cd spikes/constraint-probe
sbt -batch appJvm/run appJs/run appScoped/run writeClasspath > ../../docs/evidence/raw-sbt-run.txt 2>&1

# E-V8, E-V9 (native image; PowerShell)
$cp = (Get-Content target\native-cp.txt -Raw).Trim()
native-image.cmd --exact-reachability-metadata --no-fallback -cp $cp probe.app.Probe -o target\probe *> ..\..\docs\evidence\raw-native-build.txt
.\target\probe.exe *> ..\..\docs\evidence\raw-native-run.txt

# E-V11 to E-V13 (each file on the JVM, then on Node.js)
cd spikes/platform-js
scala-cli.bat run --server=false ResourceBundleProbe.scala
scala-cli.bat run --server=false --js ResourceBundleProbe.scala      # likewise Locale-, MessageFormat-, JavaTime-, GroupClassProbe

# E-V16
cd spikes/typed-dependencies
scala-cli.bat run --server=false .
scala-cli.bat run --server=false --js .

# E-V14 (from the anjunar-stack checkout, read only)
PYTHON=/c/msys64/ucrt64/bin/python.exe sh ../../scala-ee-validation/spikes/usage-count/count.sh > .../docs/evidence/anjunar-usage.txt
```

## Index

| Id | Claim | Where |
|---|---|---|
| E-V1 | Reflection's public API gives a validator every property's effective constraint annotations with site, source, inheritance from a trait member, explicit versus default values and a typed instance | `raw-sbt-run.txt` 26–86 (`describe`) |
| E-V2 | A composed constraint's meta-annotations are its composing constraints, with typed instances; a stable object as an argument gives a typed instance whose field is that very object | `raw-sbt-run.txt` 87–90 (`typed:`) and the `meta @NotBlank`, `meta @Size` lines under `login` |
| E-V3 | A selector macro turns `_.start` into `"start"` and rejects anything but a parameterless member of the class at compile time | `raw-sbt-run.txt` 91–95 (`selector:`) |
| E-V4 | A type annotation on a type argument (`List[Address @valid]`) is `Unsupported` in Reflection today, which makes the constructor not invocable (R101) and the property not updatable (R110) | `raw-sbt-run.txt` 15–18 and the `tpe structure` lines |
| E-V5 | A function as an annotation argument gives R102, `Unevaluated` and `AnnotationInstanceUnavailable` | `raw-sbt-run.txt` 19–20 and 74–77 (`Lambda`) |
| E-V6 | Container element constraints written as nested annotation instantiations (`@each(Array(new NotBlank(), …))`) work: structural values and typed nested instances | `raw-sbt-run.txt` 78–86 (`Tagged`) |
| E-V7 | A validation walk over the public API finds the expected 11 violations: property, composed, cross-property (by name and by rule object), cascaded through `List` and `Option`, container elements and map keys; a constraint of another group is skipped | `raw-sbt-run.txt` 96–107 (`violation:`) |
| E-V8 | The probe prints the same lines on the JVM, as a native image and on Node.js, except the platform line and the regular-expression lines | `platform-diff.txt` |
| E-V9 | The native image builds with `--exact-reachability-metadata` and no configuration file, and runs; 15.34 MiB, 19.7 s | `raw-native-build.txt` |
| E-V10 | In `reflectionScope := Annotated`, a class whose only annotations are property constraints is not described; a class extending a `@reflect` trait is not described either | `raw-sbt-run.txt` 233–244 (R122, `scoped:`) |
| E-V11 | On Scala.js with the default ECMAScript target, look-behind, `\p{…}` and `(?U)` throw `PatternSyntaxException`; possessive quantifiers, named groups, class intersection and `\Q…\E` work and match as on the JVM | `platform-diff.txt`, `regex` lines |
| E-V12 | `java.util.ResourceBundle`, `java.util.Locale` (with `java.text.DecimalFormat`), `java.text.MessageFormat` and `java.time.LocalDate` do not link on Scala.js without extra libraries | `raw-platform-js.txt` |
| E-V13 | `Class.isAssignableFrom` between traits answers as on the JVM on Scala.js: group inheritance by class literals works on both | `raw-platform-js.txt`, `GroupClassProbe` |
| E-V14 | How anjunar uses Jakarta Validation: counts per constraint, groups, payload, method validation, the 23 class-level constraints and where they report, constrained members by kind, the portability of its patterns | `anjunar-usage.txt` |
| E-V15 | The generator's time for the probe: 1.65 s for 16 classes (cold), 0.70 s for 12 | `raw-sbt-run.txt` 7, 14 |
| E-V16 | Typed dependencies of a rule object: `dependency(_.start)` is a `Dependency[Booking, Int]`, registered on the rule; a snapshot reads it with pending changes overlaid; a type mismatch, a misspelt name, an expression and another class's dependency are compile errors; same on the JVM and on Node.js | `raw-typed-dependencies.txt` |

Two observations that are not claims: the sbt lines that end the `appScoped` and `writeClasspath` runs say
`[success] … 1 error` with no error printed and exit code 0, which is not understood; the generator reports R102 twice
for `Lambda.value`, once for the constructor parameter's field `_$value` and once for the property.
