# Compatibility of Scala EE Validation releases

What a release promises its users, and how the build checks it, as in Scala EE Reflection and Scala EE CDI (their
`docs/guide/compatibility.md` and `docs/compatibility.md`).

## 1. The rule

From 1.0.0 on, versions follow semantic versioning (`versionScheme := "early-semver"`):

* a **patch** release (1.0.1) fixes defects and changes no API;
* a **minor** release (1.1.0) may add API and stays binary and TASTy compatible with every earlier 1.x release;
* a **major** release (2.0.0) may break compatibility.

Scala EE Validation 1.x is built on Scala EE Reflection 1.x; `-property` on Scala EE Property 1.x and `-cdi` on Scala EE
CDI 1.x. A release names the releases of its siblings it was built and tested with; their later 1.x releases are
compatible by their own rules.

**The artifacts of one release go together.** `-property` calls the core's engine (`internal.Engine`,
`internal.ValidatorImpl`, which are `private[validation]`), and the check calls the core's metadata builder and
interpolator. Neither tool can hold such calls across artifacts to a promise, so an application uses the same version
of every Scala EE Validation artifact; when its dependencies evict the core to a later version, it raises `-property`
(and `-time`, `-extras`, `-cdi`) to that version too. The plugin resolves the core and the check of its own release.

## 2. What is API

| Artifact | API | Checked by |
|---|---|---|
| `scala-ee-validation` (JVM, Scala.js) | yes, `spi` included, but for its package `internal` | MiMa and TASTy-MiMa (JVM), TASTy-MiMa (Scala.js) |
| `scala-ee-validation-time` (JVM, Scala.js) | yes, but for its package `internal` | the same |
| `scala-ee-validation-extras` (JVM, Scala.js) | yes, but for its package `internal` | the same |
| `scala-ee-validation-property` (JVM, Scala.js) | yes | the same |
| `scala-ee-validation-cdi` (JVM, Scala.js) | yes | the same |
| `sbt-scala-ee-validation` | yes: its keys and tasks are a build's API | MiMa and TASTy-MiMa |
| `scala-ee-validation-check` | no: the plugin runs the check of its own release in a forked JVM | the scripted tests |

Behaviour that users rely on is part of the promise too: the diagnostic codes V101 to V301, in the check's reports and
in the engine's exception messages, keep their meaning, the keys of the built-in catalogs stay, and a module that passes
`validationCheck` under 1.0 passes under every 1.x, unless it relied on a defect.

## 3. The checks

* **MiMa and TASTy-MiMa** against every version of `project/compatibility-baselines.txt`:
  `scripts/verify-compatibility.sh`, a job of CI. TASTy-MiMa runs through Scala EE Reflection's port of sbt-tasty-mima's
  task to sbt 2 (`project/TastyMima.scala`, as Scala EE CDI took it over). Both compare the JAR, what is published.
* **Not checked:** Reflection's generated code, its metadata classes `C$$Reflection` and the package
  `com.anjunar.scalaee.reflection.generated`: no caller refers to them, and Reflection's ABI version governs their
  compatibility. The packages `internal` of the core, `-time` and `-extras` (11.1 of the architecture document): their
  classes are public in the class files and the TASTy, but no application refers to them (section 1 for the artifacts
  of one release). `private[validation]` members are private to the artifacts for TASTy-MiMa
  (`tastyMiMaArtifactPrivatePackages`); MiMa reads their Scala visibility.
* **The generated TASTy files.** MiMa reads the TASTy file that a class file names, so the JARs of the core, `-time`,
  `-extras` and `-cdi`, which Reflection describes, keep the TASTy files of the generated metadata classes that
  Reflection's plugin leaves out elsewhere (`keepGeneratedTasty` in `build.sbt`, as Scala EE CDI's RR-35 asks of
  Reflection). Nothing of them reaches a native image or a Scala.js bundle.
* **The plugin's `PluginInfo`** is `private[sbt]` and types its version as `String`, so that a new version changes no
  type the checks see.

Until 1.0.0 is published there is no released baseline. The script then builds the baseline from the last commit (or,
with `--baseline-dir`, from a directory) and publishes it into a scratch Ivy home as version 1.0.0: that proves the
wiring, not the compatibility of a release. Once the tag `v1.0.0` exists, the baseline is built from it; once 1.0.0 is
on Maven Central, `--use-published` resolves it from there. The siblings' artifacts, which this build resolves from the
local Ivy repository until the family is on Maven Central, are copied into the scratch Ivy home first.

## 4. After a release

A published 1.x release adds its version to `project/compatibility-baselines.txt`, so that later releases stay
compatible with what it added (`docs/release.md`). A major release replaces the list with its own first release.
