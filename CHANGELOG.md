# Changelog

Scala EE Validation follows semantic versioning from 1.0.0 ([docs/compatibility.md](docs/compatibility.md)).

## 2.0.0 (2026-12-28)

- Discover programmatic constraint sources and run field, aggregate, nested and live-validation rules through the existing engine and build checker.

## 1.1.0 (2026-12-13)

- **Security** (ARCHITECTURE 4.4, 8.4, E-V53; 1.0.0 is affected, and there is no 1.0.1: update to this release): checks
  whose cost a client could drive up with the value it sends. `@Email` refuses a domain label of more than 63 characters
  before it encodes it, where it took a second of CPU for 40,000 characters beyond ASCII and four times that for twice
  as many. `@Digits` and the other numeric checks read a text of at most 4,096 characters as a number. `@UniqueElements`
  finds duplicates among many texts, `Long`s or UUIDs by their order, not by hash codes that the client chooses. The
  messages' caches hold at most 256 locales, and a locale tag of more than 100 characters has no parents.
- **Live validation with CDI** (the Anjunar stack plan's A-V3): `ValidationExtension` takes a `ValueAccess` bean, so
  `PropertyValueAccess.default` needs no `ValidatorFactoryCustomizer` (declare it `@Dependent` or `@Singleton`), and
  `LiveValidation` accepts an injected `Validator`, CDI's client proxy, which 1.0.0 rejected. No change of the API.
- **On Scala EE Reflection 1.1** (its RR-V1 and RR-V2, which Validation had asked for): with
  `reflectionScope := ReflectionScope.Annotated` a class with constraints on its members only is described and needs
  no `@reflect`; V201 remains for a class that `@unreflected`, `reflectionExclude` or its visibility keeps out. A
  constructor or a method with container element constraints in its parameter types, `List[String @NotBlank]`, is
  invocable, where 1.0 reported R101 or R110.
- **Canonical paths** (Q-V21, Scala EE Property's Q-P54; the stack plan's A-V4, which the ORM's WP8 needs): every
  violation the engine reports carries Scala EE Property's `PropertyPath` as `Violation.propertyPath`, the members'
  own names with `each`, `eachKey` and `eachValue` where its `Path` has positions, and `Violations.at(path)` finds the
  violations of a canonical path at every index and key. `Violation.withPropertyPath` sets one; `copy` returns a
  violation without it, and it is not part of `equals`. A rule may name a dependency by path,
  `dependency(PropertyPath[Booking](_.start))`, typed as `dependency(_.start)`. Live validation keeps the canonical
  paths of the objects it cascades into. The core now depends on `scala-ee-property-path`, which needs
  Reflection's api only (ADR-V08 amended); additions only, `Path` and the API of 1.0 are unchanged.
- **`HijrahDate` in a native image** (ARCHITECTURE 10.2, E-V52): documented that it needs a GraalVM that
  initialises `HijrahChronology` at build time, as the innovation releases from 25.1 on do; Oracle GraalVM 25.0.4
  does not, and the first `HijrahDate` fails there. This applies to 1.0.0 as well; CI builds with Oracle GraalVM 25.3.

## 1.0.0 (2026-12-08)

The first release, on Scala EE Reflection 1.0.1 (the release the whole family moves to), for the JVM, native images and Scala.js. What it contains is
described in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md); the reports of phases V1 to V3 in `docs/v1` to `docs/v3`
record how each part was built and verified; V4 and V5 are described in its sections 9.3 and 9.4 and verified by their suites.

- **The core** (phase V1, `scala-ee-validation`): Jakarta Validation's model for Scala 3 with property constraints
  only: constraints, composition, groups, sequences, cascading, paths and messages; cross-property constraints; the
  built-in catalog in English and German.
- **The build** (phase V2, `sbt-scala-ee-validation`, `scala-ee-validation-check`): generated catalogs and
  `validationCheck` with the diagnostics V101 to V301.
- **Time and extras** (phase V3, `scala-ee-validation-time`, `scala-ee-validation-extras`): the temporal and duration
  constraints, the check-digit constraints and `@Normalized`; `@Email` and `@URL` completed, each against Hibernate
  Validator's own test vectors.
- **Live validation** (phase V4, `scala-ee-validation-property`): `PropertyValueAccess`, which reads Scala EE Property's
  holders as their values, and `LiveValidation`, which keeps a form's violations current as its properties change,
  re-running only the changed property's constraints and those that depend on it; on Scala EE Property 1.0.0.
- **CDI** (phase V5, `scala-ee-validation-cdi`): `ValidationExtension`, which makes `Validator` and `ValidatorFactory`
  injectable, obtains validator classes from the container and destroys them with the factory, and takes the factory's
  SPIs from beans; on Scala EE CDI 1.0.0.

- **Live validation per field** (2026-12-07, Scala EE UI's XR-UI8): a change publishes only the fields it can
  change, and the list of every violation is kept from the first call of `violations` on; an `Int` message parameter
  prints its digits on Scala.js as on the JVM.
- **Holders in the build check and in rules** (2026-12-08, the stack audit's F-AS7): `validationCheck` reads Scala EE
  Property's holders as `PropertyValueAccess` does when the module has `scala-ee-validation-property`, so `@NotBlank`
  on a `Property[String]`, `@Size` on a `ListProperty` and `@Valid` on a list of entities pass; V106 compares a rule
  with what the factory's `ValueAccess` reads (`ValueAccess.valueClass`, new); a rule's `dependency(_.start)` on a
  `Property[LocalDate]` is typed as a `LocalDate`.

Parts of this release are derived from Hibernate Validator 9.1.4.Final under the Apache License 2.0; `NOTICE.md` lists
them. The JARs of the core, `-time` and `-extras`, binary and source, carry `LICENSE`, `LICENSE-APACHE-2.0` and
`NOTICE.md` in `META-INF`.
