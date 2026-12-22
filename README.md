# Scala EE Validation

Constraint validation for Scala 3 with Jakarta Validation's model: constraint annotations, composition, groups,
cascading, paths and messages. Three things differ from Jakarta Validation:

* **Property constraints only.** There is no method validation and no class-level validation.
* **Cross-property constraints.** A constraint on a property may read other properties of the same object, and reports
  on that property's path, so a form can show it at the field it belongs to.
* **One validation on every platform.** The same constraints and messages run on the JVM, in a GraalVM native image
  and in the browser through Scala.js. The metadata comes from Scala EE Reflection at build time.

The built-in constraints agree with Hibernate Validator 9.1.4's verdicts, and the English messages are Hibernate's.

Validation is a member of the [Scala EE family](https://docs.anjunar.com/en/start/family), Jakarta EE's concepts in
Scala 3.

**Documentation: [docs.anjunar.com/en/guides/validation](https://docs.anjunar.com/en/guides/validation)**

The family's entry on GitHub, with a link to every library: [anjunar/scala-ee](https://github.com/anjunar/scala-ee)

## Adding it to a build

```scala
// project/plugins.sbt
addSbtPlugin("com.anjunar" % "sbt-scala-ee-validation" % "1.1.0")

// build.sbt
lazy val app = project.enablePlugins(ScalaEeValidationPlugin)
```

The plug-in enables Scala EE Reflection's plug-in, adds `scala-ee-validation`, generates a catalog object from the
module's `ValidationMessages*.properties` and runs the build check `validationCheck` before `test` and `package`. The
plug-in is optional: a module with Reflection's plug-in and the dependency
`"com.anjunar" %% "scala-ee-validation" % "1.1.0"` validates as well, and meets the same problems at the first
validation instead of in the build. It needs sbt 2.1 and Scala 3.9.0 or later; the family is built and checked on
JDK 25.

1.1.0 is the current release, on Maven Central under `com.anjunar`. The branch `master` builds the next version's
snapshot, which is not published: `sbt publishAllLocal` puts it into the local Ivy repository.

## A first example

```scala
import java.time.LocalDate

import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*

final case class Address(@NotBlank street: String, @NotBlank @Size(max = 40) city: String)

final case class Booking(
    @NotBlank @Size(max = 80) name: String,
    @NotNull start: LocalDate,
    @NotNull @GreaterThan("start") end: LocalDate,                      // reads another property
    @Valid addresses: List[Address],                                    // cascades into each address
    @Each(Array(new NotBlank(), new Size(max = 30))) tags: List[String] // constraints on each element
)

val booking = Booking("", LocalDate.of(2027, 7, 10), LocalDate.of(2027, 7, 3), List(Address("Main Street 1", "")), List("sea", ""))

ValidatorFactory.default.validator.validate(booking).all.map(v => v.path.render -> v.message)
// name              -> must not be blank
// tags[1]           -> must not be blank
// end               -> must be greater than start
// addresses[0].city -> must not be blank
```

## Modules

| Artifact | Contents |
|---|---|
| `sbt-scala-ee-validation` | the sbt 2 plug-in: the message catalogs and the build check `validationCheck` |
| `scala-ee-validation` | the core: constraints, the engine, messages in English and German |
| `scala-ee-validation-property` | constraints on Scala EE Property's holders, and live validation for forms |
| `scala-ee-validation-time` | `@Past`, `@Future` and the others on `java.time` types, `@DurationMin`, `@DurationMax` |
| `scala-ee-validation-extras` | check digits: `@LuhnCheck`, `@CreditCardNumber`, `@EAN`, `@ISBN`; `@Normalized` on the JVM |
| `scala-ee-validation-cdi` | `Validator` and `ValidatorFactory` as CDI beans, validators with injected dependencies |
| `scala-ee-validation-check` | the program `validationCheck` runs in a forked JVM; resolved by the plug-in |

The libraries are published for the JVM and Scala.js.

## Documentation

The family's documentation is one site, [docs.anjunar.com](https://docs.anjunar.com/en). It describes the 1.1 line.

* [Validation guide](https://docs.anjunar.com/en/guides/validation): constraints, constraints over several
  properties, constraints of your own, messages, groups, live validation of a form.
* [Quickstart](https://docs.anjunar.com/en/start/quickstart) and [tutorial](https://docs.anjunar.com/en/tutorial): the
  members at work together, from an empty directory to a complete application.
* Reference: [annotations](https://docs.anjunar.com/en/reference/annotations),
  [the plug-in's keys](https://docs.anjunar.com/en/reference/build),
  [diagnostic codes](https://docs.anjunar.com/en/reference/diagnostics),
  [modules](https://docs.anjunar.com/en/reference/modules).

In this repository:

| Document | For |
|---|---|
| [Architecture](docs/ARCHITECTURE.md) | the specification and the design, with the evidence behind it |
| [Compatibility](docs/compatibility.md) | how a release is checked against the one before |
| [Changelog](CHANGELOG.md), [release](docs/release.md) | what each release changed; the owner's steps to publish |
| [Notice](NOTICE.md) | what is derived from Hibernate Validator |

## Building from source

sbt 2.1, Scala 3.9.0, JDK 25, Node.js for Scala.js. Scala EE Reflection, Property and CDI come from Maven Central.

```text
sbt scalaEeValidationTests/run scalaEeValidationTestsJS/run                   # the conformance suite, JVM and Node.js
sbt scalaEeValidationPropertyTests/run scalaEeValidationPropertyTestsJS/run   # live validation
sbt scalaEeValidationCdiTests/run scalaEeValidationCdiTestsJS/run             # the CDI module, in CDI's test kit
sbt forbiddenApiScan                                                          # the scan of the core
sbt plugin/scripted                                                           # the plug-in's scripted tests
scripts/verify-compatibility.sh                                               # MiMa and TASTy-MiMa (Git Bash)
```

`.github/workflows/ci.yml` runs these checks.

## Licence

MIT ([LICENSE](LICENSE)). What is derived from Hibernate Validator stays under the Apache License 2.0
([LICENSE-APACHE-2.0](LICENSE-APACHE-2.0)); [NOTICE.md](NOTICE.md) lists it.
