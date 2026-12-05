# Scala EE Validation — Phase V2: the build

| | |
|---|---|
| Status | The report of phase V2 (`docs/ARCHITECTURE.md`, 17.1): the sbt plugin `sbt-scala-ee-validation`, the generated catalogs and the build check `validationCheck` with V101 to V301. Draft 0.7 of the architecture document folds it in as E-V36 to E-V40, with one new question for the owner (Q-V19), and requests RR-V1 from Reflection (`docs/v2/rr-v1.md`). **Decided** on 2026-12-04: the owner accepted Q-V19 as recommended (draft 0.8, §9) |
| Date | 2026-12-04 |
| Code | `sbt-scala-ee-validation` (the plugin, its catalog generator and its scripted tests), `scala-ee-validation-check` (the check's program), `scala-ee-validation-bench/regex` (the oracle of V111), small changes to `scala-ee-validation` (§2), `project/` (the metabuild compiles the plugin's catalog generator), `build.sbt`. `spikes/annotated-include/` is new; `ap0/` is unchanged |
| Evidence | `docs/v2/evidence/`: every output cited here, with the commands in its README. Script in `docs/v2/tools/` |
| References | A bare section number, such as (13.3), is a section of `docs/ARCHITECTURE.md`; a section of this report is written §n; V1's report is cited as "V1 §n" |
| Built on | Scala EE Reflection revision 13, `master` `0edbb13`, the same artifacts as V1, with the same checksums (`reflection-artifacts.txt`); Scala.js 1.23.0 for the oracle and the scripted test `es2018` |
| Machine | Windows 11 Pro 10.0.26200, 28 hardware threads, 32 GB, with other load (other builds ran during parts of V2); Oracle GraalVM 25.3.4.1 (Java 25.0.4.1); sbt 2.1.2; Scala 3.9.0; Scala.js 1.23.0; Node.js 26.4.0 |

## 1. Result

V2 is built. Every acceptance criterion of 17.1 is met; one part of its content, the include list, cannot work and was
replaced (§6, item 1; Q-V19).

| Acceptance criterion (17.1) | Result | |
|---|---|---|
| Every diagnostic has a negative scripted-sbt test | `validation/diagnostics`: one module per diagnostic, 23 modules for the 22 codes (V201 twice; V301 from `good`). Each fails or reports as expected, with a source position (§4.1). With `catalog`, `es2018`, `hundred` and `wiring`: 5 scripted tests, 5 passed | **Met** |
| The check's time for a 100-class module recorded | 101 classes, 901 constraints: 434, 434 and 502 ms in the check; 554 to 642 ms with the forked JVM's start; not run when nothing changed (§4.4) | **Met** |
| A cross-built module passes V111 with ES2018 and fails it below | `validation/es2018`: the JVM row reads ES2018 from its Scala.js row and passes; at ES2015 it fails with V111, and Node.js fails on the same pattern (§4.3). The rules agree with Scala.js in all 219 comparisons of the oracle (§5) | **Met** |

| Content (17.1) | Result |
|---|---|
| `sbt-scala-ee-validation` | Built (§2, §4) |
| Generated catalogs | Built; the same messages as `PropertiesCatalog` (§4.2) |
| `validationCheck` with V101 to V301 | Built; every code reported at its position (§4.1); before `test` and `package` (§4.6) |
| RR-V1 requested from Reflection | `docs/v2/rr-v1.md` (§7) |
| Until RR-V1 lands, the plugin's include list (13.3, Q-V2) | **Not built**: `reflectionInclude` does not make a class a root, and a setting cannot depend on compiled classes (spike, §6). Replaced by V201 over the module's TASTy, with the remedy in the message. Proposed to the owner as **Q-V19**, accepted as recommended (§9) |

The core is unchanged in behaviour: the conformance suite's output is byte-identical to V1's on the JVM and on Node.js
(§3). The `fullLinkJS` growth of V1's size program rose by 168 B gzipped, to +97,889 B (§3).

## 2. What V2 built

**Modules (11.1)**, in `build.sbt`:

* **`sbt-scala-ee-validation`**, the plugin (13.2): `ScalaEeValidationPlugin`, which requires Reflection's plugin. It is not aggregated by the root; its scripted tests consume it, published locally.
* **`scala-ee-validation-check`**, the build check's program (13.1): JVM only, published, run by the plugin in a forked JVM.
* **The catalog generator**, `sbt-scala-ee-validation/src/main/generator`: one source file, compiled into the plugin and into this repository's metabuild (`project/build.sbt`). The core and the conformance suite therefore get their catalogs from the same code as a module that uses the plugin.
* **The oracle of V111**, `scala-ee-validation-bench/regex`: two programs, not published and not aggregated (§5).

**Changes to the core**, small and without effect on the suite's output (§3):

* `ConstraintValidator.acceptsDeclared(declared: Class[?])`, public: whether a property declared with a class can hold values the validator checks. The build check asks it for V104 before any value exists. By default it asks whether the declared class and `valueClass` are related; the built-ins that override `accepts` override it too (12.4).
* `MetadataBuilder.build` in three steps, `classLevel`, `propertyNode` and `finish`, each `private[validation]`. `build` calls them in order, as before; the check calls them one by one, so that it reports the problems of every property, each at its position, instead of the first problem of the class.
* Codes for five messages that had none: V101 for a constraint class that mixes value and cross-property validators, and for three ways an `@OverridesAttribute` cannot be applied; V106 for a cross-property constraint inside a container element constraint.
* `PropertiesCatalog`, on the JVM only: 8.3's run-time catalog for projects without the plugin, which V1 did not have.

**The plugin (13.2)**, as built:

* It requires `sbt-scala-ee-reflection` and is enabled per project (`enablePlugins(ScalaEeValidationPlugin)`).
* It adds `scala-ee-validation` to `libraryDependencies` (`%%`, so the platform's artifact), and resolves the check,
  `scala-ee-validation-check_3`, in a hidden configuration `validation-tool`, in the plugin's own version.
* **Catalogs (8.3).** A source generator reads `ValidationMessages*.properties` (UTF-8) from
  `validationMessagesDirectories` (the module's resource directories), the first directory winning per file name, and
  writes `validationMessagesPackage.ValidationMessages`. The package is derived from `organization` and `name` unless
  set. A resource generator writes `META-INF/com/anjunar/scalaee/validation/catalog`, which names the object. The check
  reads it to find the catalogs of the module and of its dependencies (V207); nothing reads it at run time. Without
  property files, nothing is generated.
* **The check (13.1).** `validationCheck` forks a JVM (`javaHome`, `validationCheckJavaOptions`, default `-Xss4m`) over
  the module's classes, its dependencies and the check's JARs, through a Java argument file, because the class path
  exceeds Windows's command line. It prints each diagnostic as sbt's error, warning or info, writes the report
  `target/validation-check/<module id>.txt`, and fails on errors. A SHA-1 over the command and the class path's files
  (name, size, time) skips the fork when nothing changed ("up to date"); only a run without errors is remembered.
* **Wiring.** `Test / test` and `Compile / packageBin` depend on the check where `validationCheckAuto` is set (the
  default). `package`, `publishLocal` and `run` with `exportJars` therefore run it too.
* **Platforms.** On a Scala.js row the check is skipped with a line in the log. The JVM row passes the ECMAScript
  version of the module's Scala.js rows to V111 (`validationEsVersion`, §6, item 2).
* **The `Annotated` scope.** There the plugin also passes Reflection's TASTy Inspector (from
  `reflectionToolClasspath`, without Reflection's generator) to the check, which scans the module's TASTy for classes
  with constraints that Reflection does not describe (V201).

**The check (13.1, 13.6)** runs the core's own metadata build over every described class of the module, so the check
and the run time cannot disagree, and adds what the run time does not check:

* The metadata build in its three steps (§2), class by class and property by property: each exception of the core
  becomes the diagnostic its code names (V101 to V114), at the position of the property or the class. Reflection's
  `SourcePositions` give the positions.
* Constraint classes: `StaticAnnotation`, `@reflect`, `message` and `groups` (V101). Composed constraints (V108),
  `@OverridesAttribute` (V113), group sequences (V107).
* Declared types: V104 asks `acceptsDeclared` of every validator of a constraint, through composition and through
  `@Each`, `@EachKey` and `@EachValue` to the element type.
* Patterns: V110 by compiling them, V111 by the rules of §5.
* Static warnings and infos: V202 to V207; V112 and V206 from the annotated types that Reflection models.
* V103 from the annotations Reflection records on methods with parameters, their parameters, and constructor
  parameters that are not properties.
* V201 for a `@Valid` into a class without a descriptor, and in the `Annotated` scope from the TASTy scan.
* V301, the summary: classes, constraints, cross-property constraints, dependencies, the counts, and the time.

## 3. The core, unchanged

| Check | V1 | V2 |
|---|---|---|
| The conformance suite on the JVM | 147 passed, 0 failed; 353 lines | The same; the 353 lines byte-identical to V1's `suite-jvm.txt` |
| The suite on Node.js after `fastLinkJS` | The same | The same; byte-identical to V1's `suite-node-fastlinkjs.txt` |
| `forbiddenApiScan` | 20 sources, 352 class files, 0 hits | 21 sources, 354 class files, 0 hits (`PropertiesCatalog`) |
| `fullLinkJS` of V1's size program, `gzip -9` | +97,721 B over the base | +97,889 B: V2's changes to the core add 168 B (320 B raw), 14,663 B over Q-V15's budget |

Not run again in V2: the suite as a native image and after `fullLinkJS`, the benchmark, X2. V2 changed the core only as
§2 lists, and those changes run in the suite above.

## 4. The build check

### 4.1 Every diagnostic in a scripted test

`plugin/scripted` runs five scripted tests against the plugin, the core and the check as `publishLocal` put them into
the local Ivy repository (§6, item 7). `validation/diagnostics` is one build of 23 modules: `good`, without a problem,
and one module per diagnostic, each with the smallest source that must produce it. For an error the script expects
`validationCheck` to fail (`-> vX/validationCheck`); for a warning or an info, to pass. Then the input task
`expect <module> <severity> <code>` requires a line of that severity and code in the module's report, with a position
`<file>.scala:<line>:<column>`. `good` must report nothing but V301 (`expectClean`).

| Code | Module | The case |
|---|---|---|
| V101 | `v101` | `@Constraint() final class NoMessage()`: no `message`, no `groups`; reported at the class and at its use |
| V102 | `v102` | `@NotBlank` on a case class |
| V103 | `v103` | `def find(@NotBlank name: String)` and `@NotNull def compute(x: Int)` |
| V104 | `v104` | `@Size(max = 1) n: Int` |
| V105 | `v105` | `@GreaterThan("nope")` on a class without `nope` |
| V106 | `v106` | a `PropertyRule[Booking, Int]` in `@Satisfies` on another class |
| V107 | `v107` | two group sequences that name each other |
| V108 | `v108` | two composed constraints, each composed of the other |
| V109 | `v109` | `@Size(min = 5, max = 1)` |
| V110 | `v110` | `@Pattern(regexp = "(")` |
| V111 | `v111` | `@Pattern(regexp = "(?<=a)b")` with `validationEsVersion := Some(2015)`; and `validation/es2018` (§4.3) |
| V112 | `v112` | `tags: List[String @NotBlank]` |
| V113 | `v113` | `@OverridesAttribute(classOf[Size], "maximum")`: `@Size` has no `maximum` |
| V114 | `v114` | `@NotBlank def scaled: String ?=> String`, which Reflection cannot read |
| V201 | `v201` | `@Valid hidden: Hidden` with `@unreflected` on `Hidden` |
| V201 | `v201a` | `reflectionScope := Annotated`: `Plain(@NotBlank name: String)` is not described, found in the TASTy (§6, item 1); `@reflect Marked(...)` is |
| V202 | `v202` | `@Valid name: String` |
| V203 | `v203` | `@NotBlank def name: String` |
| V204 | `v204` | `@Size(max = 3) @Size(max = 5)` on one property |
| V205 | `v205` | `@GreaterThan("a")` on `a` |
| V206 | `v206` | `@Each(Array(new NotBlank()))` and `List[String @NotBlank]` on one property; V112 as well |
| V207 | `v207` | a custom constraint with the key `{app.Zip.message}` and no catalog |
| V301 | `good` | the summary, and nothing else |

The hint of V111, for a module without a Scala.js row, is not in a scripted test; the check's run over the
conformance suite's module reports it (§4.5).

### 4.2 Generated catalogs

`validation/catalog`: a module with `ValidationMessages.properties` (the key of a custom constraint) and
`ValidationMessages_de.properties` (that key, and an override of `@NotBlank`'s built-in message), the package `app`
and the default locale `de`.

* The plugin generates `app.ValidationMessages` and the resource that names it; the check finds every key, so it
  reports no V207 (`checkGenerated`).
* `run 1` validates the same object with the generated catalog and with `PropertiesCatalog.load` for `de`, `en` and
  `fr`: the messages are the same, the application's German `@NotBlank` message replaces the built-in one, and `fr`
  falls back to the root bundle.
* After the German file changes, `run 2` sees the new message: the catalog is generated again, and the check runs
  again because the class path changed.

The generated object carries `@unreflected`, so Reflection leaves it out with an info (R122).

### 4.3 V111 on a cross-built module

`validation/es2018`: a `projectMatrix` row pair `shared` (JVM) and `sharedJS` (Scala.js, linked for ES2018), with
`@Pattern(regexp = "(?<=@)[a-z]+")`, a look-behind.

| Step | Result |
|---|---|
| `validationEsVersion` of the JVM row | 2018, read from `sharedJS` |
| `shared/validationCheck` | passes |
| `sharedJS/validationCheck` | skipped: "the module's JVM row checks it" |
| `sharedJS/run` on Node.js | passes: the pattern compiles and validates |
| `sharedJS` set to ES2015; `validationEsVersion` | 2015 |
| `shared/validationCheck` | fails: `error V111 shared/src/main/scala/app/Main.scala:6:58 app.Login.domain: the pattern '(?<=@)[a-z]+' of @Pattern needs ECMAScript 2018 on Scala.js (look-behind), and the module links for ECMAScript 2015` |
| `sharedJS/run` on Node.js | fails as V111 predicted: the core's metadata build throws V110, because Scala.js does not compile the look-behind below ES2018 |
| `sharedJS` set to ES2018 again; `shared/validationCheck` | passes |

### 4.4 The check's time for 100 classes

`validation/hundred`: a source generator writes 100 case classes and a leaf class, each of the 100 with eight
properties: `@NotBlank @Size`, `@Min @Max`, `@Email`, `@Pattern`, `@Valid` on an `Option`, `@Each` with two
constraints, and `@GreaterThan` on another property. The check runs three times in a fresh JVM each (a changed JVM
option changes the fingerprint), then once without a change.

| Run | The check, from `main` to its summary (V301) | The forked JVM, as the plugin measures it | sbt's time for the task |
|---|---|---|---|
| 1 | 434 ms | 564 ms | 1 s |
| 2 | 434 ms | 554 ms | 1 s |
| 3 | 502 ms | 642 ms | 1 s |
| Unchanged | not run: "up to date" | — | 0 s |

V301: 101 classes described, 101 with constraints; 901 constraints, 100 cross-property, 100 dependencies; no
diagnostic. For comparison, in the same run: the module's `compile` took 27 s, of which Reflection's generator took
4.0 s for the 101 classes.

### 4.5 Over the conformance suite's module

The check over `scala-ee-validation-tests`, whose domain classes include the suite's negative cases, run directly
(`check-suite-module.txt`): 99 classes described, 32 with constraints; 232 constraints, 20 cross-property, 31
dependencies; 21 errors, 10 warnings, 1 info, 1 hint; 412 ms. Each error is one of the suite's deliberately broken
declarations, which the suite expects the run time to reject (V101, V102, V104 to V110, V113, V114, V201). The hint is
V111's for a module without a Scala.js row: `(?s).*^ab$.*` with `MULTILINE` needs ES2018, above Scala.js's default.
The warnings are V207 for the suite's custom message keys, because the suite's catalog object is registered in code,
not generated by the plugin, so no resource names it.

### 4.6 Before `test` and `package`

`validation/wiring`: a module with `@Size(max = 1) n: Int` (V104).

| Step | Result |
|---|---|
| `test`, `package` | both fail on the check's error |
| `set validationCheckAuto := false`; `test`, `package` | both run |
| `set validationCheckAuto := true`; `package` | fails again |
| The source fixed (`@Min(1)`); `package`, `test` | the check runs once and passes; `test` finds it up to date |
| Nothing changed; `validationCheck` after a second | up to date: the report is not written again |

A failing check is not remembered, so each failing `test` or `package` forks the check again (0.4 s for this module)
and prints the diagnostics again.

### 4.7 What the scripted runs found

* **A cycle** (§6, item 6). The first run of `validation/diagnostics` stopped after the first module, with every task
  thread idle and sbt's main thread waiting on a task (`scripted-cycle-jstack.txt`): `Runtime / dependencyClasspath`
  holds the module's own `packageBin` under sbt 2's `exportJars := true`, and `packageBin` runs the check.
* **The output.** The second run passed every case, but each failing check printed a stack trace, the forked check's
  `…` arrived as `?` because it wrote in the console's code page, and the positions from the TASTy scan had `\`
  (`scripted-diagnostics-before-fixes.txt`). The plugin now fails with sbt's `MessageOnlyException`, the check writes
  UTF-8, and the scan writes `/`. In the final run (`scripted-all.txt`) the nested sbt still shows non-ASCII characters
  of the plugin's log as `�`; the reports, read back by the tests, have them right. That is the scripted harness's
  console, not the check's.

## 5. V111 against Scala.js

V111 decides on the JVM what Scala.js's `java.util.regex` will do with a pattern on Node.js or in a browser. The rules
are in the check's `RegexGate`, read from Scala.js 1.23.0's `PatternCompiler` (10.3): what needs ECMAScript 2018
(the flag `MULTILINE`, `UNICODE_CHARACTER_CLASS`, look-behind, `\b` and `\B` under `UNICODE_CASE`, character
properties other than the POSIX classes), what needs ECMAScript 2015 (`UNICODE_CASE`), and what Scala.js never
compiles (`CANON_EQ`, `\X`, `\b{g}`, `\N{…}`, `\G` but at the start, Unicode blocks, embedded flags but one group at
the start).

**The oracle** (`scala-ee-validation-bench/regex`, not published) tests the rules against Scala.js itself. One corpus
of 73 patterns with their flags, shared by two programs: `regexGate` prints the gate's verdict for each, on the JVM;
`regexOracleJS` compiles each with Scala.js's `java.util.regex` on Node.js, linked for ES5.1, ES2015 and ES2018.
`docs/v2/tools/regex-oracle.py` compares them: a verdict "from ES*n*" predicts that the pattern compiles at *n* and
above and fails below; "never" predicts that it fails at every version.

| | Patterns | Gate | ES5.1 | ES2015 | ES2018 |
|---|---|---|---|---|---|
| Baseline: groups, back references, named groups, possessive and atomic groups, POSIX classes, `\Q…\E`, `\R`, `\h`, the flags `i`, `x`, `s`, `d` at the start, intersections, `\A`, `\z`, a leading `\G`, look-ahead, `LITERAL` | 42 | from ES5.1 | compile | compile | compile |
| `UNICODE_CASE` or `(?u)` | 4 | from ES2015 | fail | compile | compile |
| `MULTILINE`, `(?U)`, `\b`/`\B` under `UNICODE_CASE`, look-behind, character properties | 16 | from ES2018 | fail | fail | compile |
| `CANON_EQ`, `\X`, `\b{g}`, `\N{…}`, `\G` inside, blocks, embedded flags elsewhere | 11 | never | fail | fail | fail |

**0 disagreements in 219 comparisons** (73 patterns at three versions). The oracle tests whether Scala.js compiles a
pattern, which is what V111 is about: a pattern Scala.js does not compile makes the metadata build throw V110 on that
platform (§4.3). Differences in what a compiled pattern matches are not V111's and were not tested.

## 6. Deviations from the plan

1. **No include list (13.3, Q-V2).** The plan was that the plugin adds the classes with property constraints to
   `reflectionInclude` until RR-V1 lands. Two facts rule it out (spike `spikes/annotated-include/`, E-V36):
   `reflectionInclude` admits a class into the selection but does not make it a root, so in the `Annotated` scope a
   class with only property constraints stays undescribed even when it is named; and a setting cannot depend on the
   compiled classes, which is where the list would come from. Built instead: the check reads the module's TASTy in the
   `Annotated` scope and reports each class with constraints that Reflection does not describe as V201, with the remedy
   (`@reflect` on the class, or `reflectionScope := ReflectionScope.All`). Proposed to the owner as Q-V19 and accepted.
2. **The ECMAScript version comes from the module's other rows.** The plan said that the plugin passes "the module's
   Scala.js `ESVersion`". A module checked on the JVM has none. The plugin reads it from the module's Scala.js rows:
   the projects of the build that share a source directory with it, as `projectMatrix` and `crossProject` rows do. It
   reads their `scalaJSLinkerConfig` by key name and reflection, because the plugin does not depend on Scala.js's
   plugin; `validationEsVersion` overrides it.
3. **The check runs on the JVM row only.** On a Scala.js row `validationCheck` logs that it is skipped. A module that
   exists only for Scala.js is not checked (§8).
4. **A public addition to the SPI** (12.4): `ConstraintValidator.acceptsDeclared(declared: Class[?])`, so that V104 can
   ask a validator about a declared type without a value. Custom validators get a default that is right for a
   validator whose `accepts` is the default.
5. **New message codes.** Five run-time messages had no code (§2); V2 gave them codes of 13.6, because the check maps
   a run-time exception to a diagnostic by its code.
6. **`validationCheck` does not use `Runtime / dependencyClasspath`** but the module's classes, its internal
   dependencies of `Compile` and its external dependencies of `Runtime`. With sbt 2's default `exportJars := true`
   the former contains the project's own `packageBin`, which runs the check first: a cycle that sbt does not report
   for a dynamic task and waits on for ever. Found by the first scripted run.
7. **Scripted tests publish into the local Ivy repository.** `plugin/scripted` publishes the core for the JVM and
   Scala.js, the check and the plugin with `publishLocal`, as Reflection's scripted tests do; the version is the
   snapshot of `version.sbt`.

## 7. RR-V1

Requested from Reflection in `docs/v2/rr-v1.md`: in the `Annotated` scope, a class is a root also when a member, a
constructor parameter or a type argument of a member's type carries an annotation whose class reaches `@reflect`. The
request states the case, what the include list could not do (§6, item 1), what Validation does until RR-V1 lands
(V201 with the remedy), and a test in Reflection's terms. Nothing in Reflection was changed. Reflection's draft r14,
read for the request, makes the classes that inherit `@reflect` from a base class or trait roots, which answers the
second half of E-V10; member annotations stay out in r14.

## 8. Limits

* **Modules only for Scala.js are not checked.** The check runs in a JVM over the module's classes; a module without a
  JVM row has none. Its declarations are checked at run time by the metadata build, as without the plugin.
* **V111 knows Scala.js 1.23.0.** The gate states what Scala.js's `java.util.regex` does today (§5). A later Scala.js
  that supports more below ES2018 makes some errors of V111 too strict, never too lax, as long as Scala.js does not
  drop support; the oracle is the test to rerun on an upgrade.
* **V112 depends on Reflection's renderer.** Reflection r13 models `Type.Annotated` (RR-V2's model), but the renderer
  does not place every annotated type argument (R101, R110). V112 stays an error until the run time reads them.
* **Positions come from Reflection.** Its `SourcePositions` (since its phase 6a) give the declaration of each described
  class, constructor, property and method; the check reports the element's position, else its class's. A class that
  Reflection does not describe gets its position from the TASTy scan (V201 in the `Annotated` scope); a diagnostic
  about no element of the module (a catalog object that cannot be loaded) has `-`.
* **A failing check runs again each time** (§4.6): only a run without errors is remembered.
* **Measured on one Windows machine** with other load, as every figure of the project's phases. The 100-class times
  (§4.4) vary by about 15 % between three fresh JVMs; the first scripted run's `v207` took 4.5 s instead of 0.4 s
  while another build ran (`scripted-diagnostics-before-fixes.txt`, against `scripted-all.txt`).

## 9. For the owner

**Q-V19.** The include list of 13.3 cannot work (§6, item 1). Until RR-V1 lands, how are classes with only
property constraints handled in `reflectionScope := Annotated`?

* **Recommended, built, and accepted by the owner on 2026-12-04** (*"Ja, annehmen"*): the check finds them in the module's TASTy and fails the build with V201, naming the
  remedy: `@reflect` on the class (or a framework annotation that carries it), or `reflectionScope := All`,
  Reflection's default. Nothing is silent: such a class cannot reach the run time undetected.
* Alternative: the plugin sets `reflectionScope := All` for modules that enable it. It takes a decision of Reflection's
  scope away from the build author.
* Alternative: V201 as a warning in that case. A class without a descriptor then throws V201 at run time instead.

**RR-V1** stays requested as decided on Q-V2 (`docs/v2/rr-v1.md`).

**Next step (17.1):** phase V3, the `-time` and `-extras` modules with the ported test vectors, on the owner's word; V4 and V5 need the Property Framework and CDI, V5 also V2.
