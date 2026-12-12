# Scala EE Validation — Architecture Document

| | |
|---|---|
| Status | Draft 0.23: **what a value may cost** (4.4, 8.4, 2026-12-12, E-V53): the family's security review found `@Email` taking the square of a domain label's length in time (its VA-2) and the messages' caches growing with every locale a request names (VA-1); both are bounded, and so are the other checks a long value could stall; also for 1.0.1. Draft 0.22: **CI on GraalVM 25.3, `HijrahDate` in native images** (10.2, 2026-12-08, E-V52): the first CI runs failed in the native suite's first `HijrahDate`, which Oracle GraalVM 25.0.4 initialises at run time without `java.home`; CI builds with Oracle GraalVM 25.3, as this repository is verified locally, and 10.2 names the limit for applications. Draft 0.21: **canonical paths** (7.2, 5.4, 2026-12-08, the Anjunar stack plan's A-V4, Q-V21 as decided for 1.1): every violation carries Scala EE Property's `PropertyPath` beside its `Path`, `Violations.at` finds violations by one, a rule may name its dependency by one, and live validation keeps them; the core depends on `scala-ee-property-path` (ADR-V08 amended, 9.1), no change of 1.0's API (E-V51). Draft 0.20: **1.1 on master begins** (2026-12-08, the Anjunar stack plan's A-V3, A-V5 and A-V6): a `ValueAccess` bean reaches the factory and `LiveValidation` takes an injected, proxied `Validator` (9.4); the family's requests to validation recorded (15.5: the mapper's XR-J1, UI's XR-UI4 and XR-UI7); 9.5 says how the mapper validates; `-cdi`'s platforms corrected (11.1). Draft 0.19: **holders in the build check and in rules** (9.3, 2026-12-08, the stack audit's F-AS7, A-V2, built into 1.0.0 at the owner's word): the check reads Property's holders as `PropertyValueAccess` does, V106 compares a rule with what the factory's `ValueAccess` reads, and a rule's dependency on a holder is typed as its value. Draft 0.18: **Q-V21 decided** (15.3, 2026-12-08, E-V50): Property's Q-P54, canonical paths, as recommended: validation 1.0 stays as it is, and 1.1 adopts `PropertyPath` as an addition without a break. Draft 0.17: the compatibility checks of 1.0 (17.1, 2026-12-08): MiMa and TASTy-MiMa of the core, `-time`, `-extras`, `-property`, `-cdi` and the plugin against `project/compatibility-baselines.txt`, `docs/compatibility.md`, a CI workflow; XR-V1 verified (15.4, E-V48). Draft 0.16: Scala EE UI's XR-UI8 applied on the owner's word of 2026-12-07 (9.3, 8.5): a change publishes only the fields it can change, and an `Int` message parameter prints its digits on Scala.js too. Draft 0.15: phase V5 built (17.1, 9.4): `scala-ee-validation-cdi` with `ValidationExtension`, for the JVM and Scala.js, on Scala EE CDI 1.0.0-SNAPSHOT; `Validator` and `ValidatorFactory` carry `@reflect`, so that the module can generate their client proxies. V5's suite passes in CDI's test kit on the JVM and on Node.js; the JSON mapper's switch is that repository's and waits. By the owner's decision of the same day V5 is part of 1.0, as V4. Draft 0.14: phase V4 built (17.1, 9.3): `scala-ee-validation-property` with `PropertyValueAccess` and `LiveValidation`, for the JVM and Scala.js, on Scala EE Property 1.0.0-SNAPSHOT; by the owner's decision of 2026-12-05 V4 is part of 1.0, which replaces 1.0 holding V1 to V3 only. V4's suite passes on the JVM and on Node.js, A-V7 included; the adapters in `scalajs-ui`'s forms are that repository's and wait. Draft 0.13: prepared for the release of 1.0 (`docs/release.md`): by the owner's decision of 2026-12-05, 1.0 holds V1 to V3 and V4 and V5 follow in 1.x (17.1); the build consumes Reflection's release 1.0.0 (the tag v1.0.0) instead of its snapshot; version `1.0.0-SNAPSHOT`, POM metadata, the licences (MIT for the project, the owner's choice for the family; Apache 2.0 for what is ported from Hibernate Validator, `NOTICE.md`), signing and staging. Draft 0.12: draft 0.11 with Validation moved to Scala EE Reflection 1.0.0-SNAPSHOT at the owner's word (E-V45 to E-V47, `docs/reflection-1.0/report.md`): its code unchanged, the suite identical to V3's on the three platforms, the scripted tests with V2's diagnostics; the forms bundle 431 B gzipped larger; `Booking`'s cold build as on revision 13, `GroupTerms`' now over A-V8's 5 ms, and with JDK 25's AOT cache every further class but `Booking` under 3 ms. Property published its artifacts the same day, built on the same Reflection version, so V4's prerequisites are met (17.1). No decision changed; every decision of this draft is accepted. Draft 0.11: draft 0.10 with the sibling projects' answers of 2026-12-05 folded in (9.2 to 9.4, 17.1; `docs/siblings/2026-12-05.md`). Reflection 1.0.0 is released; it takes RR-V1 to RR-V8 as additions for 1.x on its owner's go, and Validation moves to it next. Property's resolution engine exists; its owner decided the same day that Property moves to Reflection 1.0 after the review of its phase 6 and then publishes its artifacts locally; CDI's phase C2 is done, its artifacts are to be published again. No decision changed; every decision of this draft is accepted. Draft 0.10: draft 0.9 with the owner's decision of 2026-12-05 applied: Q-V20 accepted as recommended. The core's IDNA stays as V3 built it, on every platform, with its eleven differences from the JDK documented (4.4). Then, on a further decision of the owner that day, every [D] that draft 0.9 added: the four additions to the core (6.6, 8.2, 4.4, 12.4), `-time` without a formatter (11.1), its default clock on Scala.js without the time-zone database (10.3), `RegexpURLValidator` not ported and no `java.util.Date` or `Calendar` for the temporal constraints (4.4). Every decision of this draft is accepted. Draft 0.9: draft 0.8 with phase V3's result folded in (17.1, E-V41 to E-V44, `docs/v3/report.md`). `-time` and `-extras` are built, and `@Email` and `@URL` completed; every verdict over Hibernate's test vectors equals Hibernate Validator's. Its proposals are a question for the owner, Q-V20 (the IDNA's documented differences from the JDK, 4.4), and the [D]s V3 adds: four small additions to the core (6.6, 8.2, 4.4, 12.4), `-time` without a formatter (11.1), its default clock on Scala.js without the time-zone database (10.3), `RegexpURLValidator` not ported and no `java.util.Date` or `Calendar` for the temporal constraints (4.4). Q-V20 and these [D]s are open; every other decision of this draft is accepted. Draft 0.8: draft 0.7 with the owner's decision of 2026-12-04 applied: Q-V19 accepted as recommended. Until RR-V1 lands, the build check fails the build with V201 for each class with constraints that the `Annotated` scope does not describe, naming the remedy; this replaces the include list (13.3). Every decision of this draft is accepted. Draft 0.7: draft 0.6 with phase V2's result folded in (17.1, E-V36 to E-V40, `docs/v2/report.md`). The include list of 13.3 cannot work; the build check reports the classes it was for as V201 instead, proposed to the owner as Q-V19 (15.3). RR-V1 is requested from Reflection (9.2, `docs/v2/rr-v1.md`). 8.3, 10.3, 12.4 and section 13 describe what V2 built. Q-V19 is open; every other decision of this draft is accepted. Draft 0.6: draft 0.5 with the owner's decisions of 2026-12-04 applied: Q-V16 to Q-V18 accepted as recommended, and with Q-V17 the deviations from Hibernate Validator of 4.4. V1 is accepted with its measured size and `Booking`'s cold time; RR-V7 and RR-V8 are requested from Reflection; the budgets of Q-V15 and A-V8 stay. Then, on a further decision of the owner that day, the two other [D]s that draft 0.5 added: reading floating point by its shortest decimal (4.4) and the metadata's cold path without closures (13.4). Every decision of this draft is accepted. Draft 0.5: draft 0.4 with phase V1's result folded in (17.1, E-V32 to E-V35, `docs/v1/report.md`); it added proposals: the deviations from Hibernate Validator of 4.4, the questions Q-V16 to Q-V18 and the requirements RR-V7 and RR-V8. Draft 0.4: draft 0.3 with AP0's re-run against Reflection revision 13 folded in, which V1's prerequisite asked for (16.5, E-V27 to E-V31); it changes no decision. Draft 0.3: draft 0.2 with the owner's decisions of 2026-12-04 applied: every recommendation of 15.3 accepted (Q-V1 to Q-V15), and with them the decision records those questions decide; then the rest, so that every record from ADR-V01 to ADR-V13 is accepted (section 14); and finally every other [D] of the document, those added by draft 0.2 included. Every decision of this draft is accepted. Draft 0.2 folded in the proof of concept AP0. Draft 0.1 was grounded in sixteen experiments run on 2026-12-03 (E-V1 to E-V16); AP0 ran on 2026-12-04 and is reported in `docs/ap0/report.md` (E-V17 to E-V26, 16.5), its re-run the same day in `docs/ap0/rerun.md` (E-V27 to E-V31). No kill criterion fired; the assumptions A-V1 to A-V5 are verified; the report's deviations and proposals are applied here (Appendix C). The product is not implemented: AP0 is a prototype (16.1). A decision added by a later draft is a proposal until the owner accepts it; the questions for the owner, with their decisions, are in 15.3. |
| Project | Scala EE Validation, a member of the Scala EE family; directory and build name `scala-ee-validation`, root package `com.anjunar.scalaee.validation`, organisation `com.anjunar`, artifacts `scala-ee-validation-*` (decided, Q-V1) |
| Date | 2026-12-08 (draft 0.1: 2026-12-03) |
| Responds to | The owner's request: *"Wir brauchen nun das Scala EE Validation Framework auf Grundlage von Hibernate-Beanvalidation. Aber ohne Method Validation und Class Validation, dafür mit Crossvalidation bei den Properties."*, and the brief that specifies it (cited as "brief") |
| Builds on | Scala EE Reflection, draft 0.9 revision 9, `master` `607d1e6` ("Refl.", cited by section of that revision). AP0 ran against Reflection 0.1.0-SNAPSHOT as published to the local Ivy repository on 2026-12-03 between 03:09 and 03:11, whose revision the artifacts do not record (15.4, RR-V6). Reflection's `master` has since reached revision 13 (`0edbb13`, 2026-12-04). AP0 was re-run against it the same day, with the same results (16.5, E-V27 to E-V31); beyond that re-run and what 9.2 notes, this draft does not fold revision 13 in, and "Refl." still cites revision 9. Phases V1, V2 and V3 were built and measured on the same artifacts, with the same checksums (E-V32, E-V40, E-V44); V2 read Reflection's draft revision 14 for RR-V1 (9.2). Since draft 0.12 Validation builds on Reflection 1.0.0-SNAPSHOT, which has the content of the tag `v1.0.0` by Reflection's account (E-V45, `docs/reflection-1.0/report.md`); "Refl." still cites revision 9 unless it names another. Scala EE Property, draft 0.4, decided on 2026-12-03 ("Prop."); Scala EE CDI, draft 0.12 ("CDI"); Jakarta Validation 3.1 ("BV", the specification, cited by section); Hibernate Validator 9.x, reference guide ("HV", cited by section). The siblings' state on 2026-12-05 (Reflection 1.0.0, Property draft 0.14, CDI draft 0.36) and their answers to Validation are recorded in `docs/siblings/2026-12-05.md`; beyond 9.2 to 9.4 and 17.1 this draft does not fold them in |
| Scope | The constraint model, cross-property validation, the validation routine, messages, the integration with Reflection, the Property Framework, CDI, the JSON mapper and the ORM, the platforms, the modules and the public API, the decisions, risks and questions, the proof of concept AP0 with its result, and the roadmap |
| Not in scope | An implementation; the JSON mapper, the ORM and the forms of `scalajs-ui` themselves (only where they meet validation) |

## How to read this document

Every non-trivial statement carries one of these markers, as in the Reflection, CDI and Property documents. Section 15 collects the risks, assumptions and questions.

| Marker | Meaning |
|---|---|
| **[V]** | Verified. Evidence in Appendix A: `E-V1` to `E-V16` are experiments run for draft 0.1 on 2026-12-03 (spikes in `spikes/`, output in `docs/evidence/`); `E-V17` to `E-V26` are the runs of AP0 on 2026-12-04 (code in `ap0/`, output in `docs/ap0/evidence/`, report in `docs/ap0/report.md`, cited as "report §n"); `E-V27` to `E-V31` are its re-run against Reflection revision 13 the same day (output in `docs/ap0/evidence/rerun/`, report in `docs/ap0/rerun.md`, cited as "rerun §n"); `E-V32` to `E-V35` are the runs of phase V1 the same day (code in the modules of `build.sbt`, output in `docs/v1/evidence/`, report in `docs/v1/report.md`, cited as "V1 §n"); `E-V36` to `E-V40` are the runs of phase V2 the same day (code in the modules of `build.sbt` and the plugin's scripted tests, output in `docs/v2/evidence/`, report in `docs/v2/report.md`, cited as "V2 §n"); `E-V41` to `E-V44` are the runs of phase V3 on 2026-12-05 (code in the modules of `build.sbt` and `spikes/time-tzdb/`, output in `docs/v3/evidence/`, report in `docs/v3/report.md`, cited as "V3 §n"); `E-V45` to `E-V47` are the runs on Reflection 1.0.0-SNAPSHOT the same day (output in `docs/reflection-1.0/evidence/`, report in `docs/reflection-1.0/report.md`, cited as "R1 §n"); `E-V48` and `E-V49` are the runs of 2026-12-08, XR-V1 and the compatibility checks (each file in `docs/evidence/` gives its commands and versions); `E-V50` records the owner's decision on Q-V21 the same day; `E-V51` is the run of canonical paths for 1.1 the same day (`docs/evidence/E-V51-canonical-paths.txt`); `(src)` marks a reading of source code, `(doc)` a reading of a specification or document. |
| **[D]** | Design decision. Either a rule the owner has already set (the brief, or a decision recorded in a sibling document, cited), or a decision this document proposes; the larger ones have a decision record (ADR-V*nn*, section 14). In draft 0.3 the owner has accepted every [D] of the document. A [D] added by a later draft is a proposal, a working assumption on which later sections build, until the owner accepts it. |
| **[A]** | Assumption: designed for, not yet verified. Each names the phase that verifies it (15.2). |
| **[Q-Vn]** | Question for the owner, with a recommendation (15.3). |
| **[E]** | Experimental: may ship behind an explicit opt-in, may be removed. |
| **[U]** | Explicitly unsupported; the build check reports it where it can (13.6), the documentation says so where it cannot. |

Identifiers carry the letter V for this project: ADR-V*nn*, Q-V*n*, A-V*n*, R-V*n* (risks), E-V*n* (evidence), RR-V*n* (requirements on Reflection), XR-V*n* (requirements on the other sibling projects), and the diagnostics V*nnn* of the build check.

**Names used throughout.** A *constraint* is an annotation whose class carries the meta-annotation `@Constraint`; a *validator* is the code that checks one. A *property* is what Reflection describes as one (`val`, `var`, `lazy val`, parameterless `def`, a JavaBean pair; Refl. 7.3), or, with the Property Framework, a logical property (Prop. 12.4). A *simple constraint* reads only the value of the property it is declared on; a *cross-property constraint* also reads other properties of the same object, its *dependencies*. The *owner* of a property is the object that holds it. Reflection's member descriptor `com.anjunar.scalaee.reflection.Property[T, V]` is written `MemberProperty`, through a renaming import, wherever the Property Framework's `Property[T]` could be meant (Prop. 12.6).

## Contents

1. [Executive summary](#1-executive-summary)
2. [Starting point](#2-starting-point)
3. [Goals and non-goals](#3-goals-and-non-goals)
4. [Constraint model](#4-constraint-model)
5. [Cross-property validation](#5-cross-property-validation)
6. [The validation routine](#6-the-validation-routine)
7. [Results](#7-results)
8. [Messages](#8-messages)
9. [Integration](#9-integration)
10. [Platforms](#10-platforms)
11. [Module architecture](#11-module-architecture)
12. [Public API](#12-public-api)
13. [Build integration and diagnostics](#13-build-integration-and-diagnostics)
14. [Decision records](#14-decision-records)
15. [Risks, assumptions and open questions](#15-risks-assumptions-and-open-questions)
16. [Proof of concept AP0](#16-proof-of-concept-ap0)
17. [Roadmap and acceptance criteria](#17-roadmap-and-acceptance-criteria)

Appendices: [A — Evidence](#appendix-a--evidence), [B — Sources](#appendix-b--sources), [C — Change log](#appendix-c--change-log)

---

## 1. Executive summary

Scala EE Validation brings Jakarta Validation's model to the Scala EE family:

* constraints declared as annotations on properties;
* constraints composed from other constraints;
* groups and group sequences;
* cascading through object graphs and containers;
* violations with a property path and an interpolated, localised message.

It adopts the concepts and the ergonomics of Jakarta Validation and Hibernate Validator, not their API, and it reuses none of their code at run time **[D]** (ADR-V01). The reasons are the family's rules, each verified against what Hibernate Validator needs (2.1):

* Only Scala annotations are modelled (Refl. ADR-022).
* No `java.lang.reflect` invocation, and no bytecode generated at run time.
* Native image first.
* The same validation in the browser through Scala.js.

**What it does not do, by the owner's decision [D].** There is no method validation (parameters, return values, cross-parameter constraints, executable validation) and no class-level validation (constraints on types, `@ScriptAssert`). A constraint on a class or a method is a build error (13.6).

**What it does instead.** *Cross-property constraints*: a constraint on a property may read other properties of the same object, and its violation is reported on the path of the property it is declared on **[D]** (ADR-V03). There are two forms:

1. **Built-in constraints that name the other property** (`@GreaterThan("start")`, `@EqualTo("password")`, `@RequiredWhen("provider", in = Array("INTERNAL"))`). The name is checked when the metadata is built and in the build check.
2. **Rule objects** with typed Scala code and typed dependencies (`@Satisfies(EndWithinSeason)`). A dependency is declared as `dependency(_.start)`, a macro that the compiler checks for the property's existence and type. The rule reads its dependencies only through a snapshot that offers no other access. The typing is verified **[V]** (E-V16). That the dependencies are complete when the metadata is built, and that sealing rejects a late one, AP0 verified on all four targets **[V]** (E-V20); that a rule reads nothing around its snapshot rests on documentation (5.4).

**The brief challenged (3.3 to 3.5).** The challenge used anjunar, the largest user of Jakarta Validation in the owner's code:

* All 23 of its class-level constraints report every violation on a property, never on the object **[V]** (E-V14).
* Each of their 40 checks through `ConstraintChecks.field`, and the indexed reports of four more (`fields[2].key`), was read and mapped to a property constraint or a cross-property constraint on that property **(src)** (3.5). AP0 re-expressed three of the classes, 9 of the call sites and the indexed reports of `GroupTerms`: for 61 fixtures, they give Hibernate Validator's 68 violations with the same paths and message keys **[V]** (E-V19). Seven of the twelve re-expressions read only their own property.
* It uses no method validation **[V]** (E-V14).

The loss is real but small: a message that belongs to no single property must be attached to one.

**Evaluation is two-level, not a graph [D]** (ADR-V05). Simple constraints run first. Cross-property constraints run after them, and by default a cross-property constraint is skipped when one of its dependencies already failed. The result of a constraint never feeds another constraint, so dependencies form a mapping from properties to the constraints that read them, never a chain: cycles cannot arise in evaluation (5.6). The same mapping drives live re-validation in forms through the Property Framework: when `start` changes, the constraints of `start` and every constraint that depends on `start` run again (5.9, 9.3).

**Built on Reflection's public API.** Reflection already gives a validator what it needs **[V]** (E-V1, E-V2, E-V7):

* every property's effective annotations, including those inherited from trait members;
* typed annotation instances;
* composed constraints through meta-annotations;
* stable objects as annotation arguments;
* property values through generated dispatchers.

A tiny validation walk written over that API found the expected violations, and printed identical lines on the JVM, as a native image built without any configuration file, and on Node.js **[V]** (E-V7, E-V8, E-V9).

**Two gaps in Reflection** become requirements:

* **RR-V1:** in the `Annotated` discovery scope, a class whose only annotations are property constraints is not described **[V]** (E-V10).
* **RR-V2:** annotations on type arguments (`List[String @NotBlank]`) are not modelled before Reflection's phase 4, and on revision 9 they make a constructor not invocable and a property not updatable **[V]** (E-V4). On revision 13 they are modelled as `Type.Annotated`, but R101 and R110 remain, because the generator does not yet render annotated types **[V]** (E-V29).

Until RR-V2 is met, container element constraints are written as `@Each(Array(new NotBlank()))`, which works today on every platform **[V]** (E-V6). AP0 leaves a smaller requirement open, a documented property order (RR-V4), and adds one, a revision stamp in Reflection's artifacts (RR-V6).

**Messages without EL and without `ResourceBundle` [D]** (ADR-V07):

* `ResourceBundle`, `Locale`, `MessageFormat` and `java.time` do not link on Scala.js **[V]** (E-V12).
* Hibernate Validator's EL interpolation is a known injection risk (HV 12.9).

So templates use `{key}` and `{parameter}` only. The build turns the familiar `ValidationMessages_xx.properties` files into Scala catalogs, so that server and browser share one set of messages.

**Modules (11.1).**

* `scala-ee-validation` is the core: annotations, engine, metadata and results. It is cross-built for the JVM and Scala.js, used in native images, and depends only on `scala-ee-reflection-api`.
* `-time` holds the temporal constraints, `-extras` the check-digit constraints.
* `-property` holds logical-property access and live validation, `-cdi` the injectable validator.
* `-check` and `sbt-scala-ee-validation` hold the build check and the message catalogs.

The JSON mapper and the ORM depend on validation, never the reverse.

**AP0's result (16.5).** The proof of concept ran on 2026-12-04, and no kill criterion fired:

* **One validation everywhere.** Its suite gives identical output on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image without configuration **[V]** (E-V17, E-V18).
* **anjunar re-expressed.** Three of anjunar's classes, re-expressed, give Hibernate's paths and message keys (X2, above).
* **Assumptions and partial calls.** A-V1 to A-V5 hold, and `validateChanges` and `validateAffected` behave as specified **[V]** (E-V20, E-V21).
* **Speed.** After one optimisation round, the engine runs at 0.72 to 1.08× Hibernate Validator at steady state **[V]** (E-V22).
* **Metadata.** A factory starts about as fast as Hibernate's, and further classes take 3.8 to 5.5 ms **[V]** (E-V23). `Booking`, the richest class, takes 11 to 14 ms, and V1 must bring it down (A-V8).
* **Size.** A forms bundle grows by about 83 KB gzipped, with every built-in linked whether used or not **[V]** (E-V24). The owner set that growth as the budget (Q-V15).
* **Re-run on revision 13.** Against Reflection's `0edbb13`, AP0 compiles unchanged and gives identical outputs on all four targets; speed and size stay within their budgets, and the metadata build is as fast as before **[V]** (E-V27 to E-V31). It met V1's prerequisite (17.1).

Draft 0.2 folds in the report's deviations and proposals (Appendix C).

**V1's result (17.1).** Phase V1 built the core on 2026-12-04 (`docs/v1/report.md`):

* **One validation everywhere.** The conformance suite has 147 checks. It gives identical output on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image without configuration. X2 gives Hibernate's 68 lines, and a scan finds no `java.lang.reflect` in the core **[V]** (E-V32).
* **The built-ins against Hibernate.** 668 inputs agree with Hibernate Validator 9.1.4, but for nineteen where this library reads the value exactly, on purpose (4.4, Q-V17) **[V]** (E-V33).
* **Speed.**
  * Steady state: 0.65 to 1.20× Hibernate.
  * A factory starts faster than Hibernate's.
  * Further classes take medians of 2.6 to 5.7 ms, but `Booking` 8.7 to 11.0 ms, over A-V8's 5 ms. Most of what remains there is Reflection's first decode of a class **[V]** (E-V35).
* **Size.** A forms bundle grows by 97.7 KB gzipped, 14.5 KB over the budget of Q-V15, because every built-in is linked. Per-class reach in Reflection would give 71.9 KB **[V]** (E-V34).

So two acceptance criteria are not met, and both depend on Reflection. RR-V7 and RR-V8 ask Reflection for what is missing (9.2). The owner accepted V1 with both values as measured; the budgets stay and are measured again once Reflection delivers (Q-V16, Q-V18).

**Decided.** On 2026-12-04 the owner accepted every recommendation of 15.3 (Q-V1 to Q-V15), and with them the decision records those questions decide; then the rest, so that every record from ADR-V01 to ADR-V13 is accepted (section 14); and finally every other [D] of the document. Every decision of draft 0.4 is accepted. Of the proposals of draft 0.5, the owner accepted Q-V16 to Q-V18 the same day, as recommended (15.3), and with them the deviations of 4.4 (Q-V17) and the requests RR-V7 and RR-V8 (9.2). Then the owner accepted the two other [D]s of draft 0.5 as well: reading floating point by its shortest decimal (4.4) and the metadata's cold path without closures (13.4). Every decision of draft 0.6 is accepted. Of draft 0.7's proposals, the owner accepted Q-V19 the same day, as recommended (15.3). Every decision of draft 0.8 is accepted. Of draft 0.9's proposals (V3's result, below), the owner accepted Q-V20 on 2026-12-05, as recommended (15.3), and then every [D] of draft 0.9 the same day. Every decision of draft 0.10 is accepted.

**V2's result (17.1).** Phase V2 built the sbt plugin, the generated catalogs and the build check on 2026-12-04 (`docs/v2/report.md`):

* **Every diagnostic in a scripted test.** One module per code, V101 to V301, each reported at its source position; the catalogs, the wiring before `test` and `package`, and a cross-built module in four more scripted tests **[V]** (E-V37).
* **The check's time.** 0.43 to 0.50 s for a module of 101 classes and 901 constraints, 0.55 to 0.64 s with the forked JVM's start, nothing when the module did not change **[V]** (E-V38).
* **V111.** A cross-built module passes with ES2018 and fails below it, as Node.js does; the check's rules agree with Scala.js 1.23.0 on 73 patterns at three ECMAScript versions **[V]** (E-V39).
* **The core** behaves as in V1: the suite's output is byte-identical on the JVM and on Node.js; the forms bundle grows by 168 bytes gzipped **[V]** (E-V40).

One part of V2's content cannot work: the include list that was to describe classes with only property constraints in `Annotated` scopes until RR-V1 lands (13.3) **[V]** (E-V36). V2 reports such classes as V201 instead, with the remedy; the owner accepted that replacement on 2026-12-04 (Q-V19) **[D]**. RR-V1 is requested from Reflection (`docs/v2/rr-v1.md`).

**V3's result (17.1).** Phase V3 built `-time` and `-extras` and completed `@Email` and `@URL` on 2026-12-05 (`docs/v3/report.md`):

* **Hibernate's test vectors pass everywhere.** 903 inputs from thirteen of Hibernate 9.1.4's test classes pass on the JVM, on Node.js and as a native image, and 22 more of `@Normalized` and `JapaneseDate` on the JVM and native. With the 23 inputs that only Hibernate's own verdict judges and 168 edge cases of this project, all 1,116 verdicts equal Hibernate Validator's, with no deviation **[V]** (E-V41, E-V42).
* **Messages.** The duration and check-digit messages equal Hibernate's in English; the German ones are reviewed. A duration's bound is a translated parameter, built without EL **[V]** (E-V42).
* **The IDNA** of `@Email` agrees with the JDK on 45 of 56 domains. The eleven others need Unicode's tables; two of them are accepted here and rejected by Hibernate **[V]** (E-V43). The owner accepted these differences as documented on 2026-12-05 (Q-V20) **[D]**.
* **Platforms.** The suite of 175 checks gives identical output on all three, but for one line that counts the JVM's own cases. On Scala.js without the time-zone database, `-time`'s default clock falls back to the zone's offset **[V]** (E-V41, E-V44).
* **The core** gains four small things (6.6, 8.2, 4.4): a default for an extension, a parameter that is a template, more of nameprep in the IDNA, and the URL's port read as the JDK reads it. The forms bundle grows by 708 B gzipped **[V]** (E-V44).

**On Reflection 1.0 (2026-12-05).** At the owner's word Validation builds on Reflection 1.0.0-SNAPSHOT (`docs/reflection-1.0/report.md`):

* **No change to the code.** Two version lines change. The suite's output is byte-identical to V3's on all three platforms, so are the golden files, and the plugin's scripted tests report every diagnostic as often as in V2 **[V]** (E-V45).
* **The forms bundle** grows by 431 B gzipped, to +99,028 B, 15,802 B over Q-V15's budget **[V]** (E-V46).
* **Cold metadata.** `Booking` takes medians of 9.9 to 11.1 ms, as on revision 13; `GroupTerms` now 5.5 to 6.0 ms, over A-V8's 5 ms. With JDK 25's AOT cache `Booking` takes 6.7 to 7.0 ms, every other further class under 3 ms, and the start to the first class 78 to 86 ms instead of 130 to 138 ms **[V]** (E-V47).

**Next step.** The siblings answered on 2026-12-05 (`docs/siblings/2026-12-05.md`). Validation sends Reflection its numbers on 1.0 for RR-V8 (E-V47). Reflection proposes to its owner RR-V4 and RR-V6 for 1.0.1, RR-V1, RR-V2 and RR-V8 for 1.1.0, and a design spike for RR-V7; the size and the cold time are measured again when RR-V7 or RR-V8 lands. Phase V4 can start: Property published its artifacts the same day, built on Reflection 1.0.0-SNAPSHOT (`docs/siblings/2026-12-05.md`, section 2). V5 can start once CDI's artifacts are published again from its `master` (17.1), which is CDI's owner's decision.

---

## 2. Starting point

### 2.1 Jakarta Validation and Hibernate Validator: what is taken, what is not

Jakarta Validation 3.1 (Jakarta EE 11, final 2024-03-28) defines the concepts this framework adopts **(doc)**:

| Concept | Source |
|---|---|
| Constraint annotations with `message` and `groups` | BV 3.1 |
| Composition, with `@ReportAsSingleViolation` and `@OverridesAttribute` | BV 3.3 |
| Validators, null as valid by convention, a context for custom violations | BV 3.4 |
| Groups, group inheritance and group sequences | BV 5.4 |
| Container element constraints and value extraction | BV 4, 5.5 |
| The validation routine with its cycle rule | BV 5.7 |
| `validate`, `validateProperty` and `validateValue` | BV 6.1 |
| The violation with its path and message | BV 6.2 |
| Message interpolation | BV 6.3 |
| The built-in constraints | BV 8 |
| CDI integration | BV 11.3 |

Hibernate Validator 9 (the current line, 9.2.0.Final of 2026-11-20) implements it and adds:

* fail-fast (HV 12.2);
* constraints beyond the specification (HV 2.3.2);
* programmatic constraint mappings (HV 12.4);
* dynamic message parameters (HV 12.13.1);
* EL feature levels (HV 12.9);
* a parameter-only interpolator (HV 12.10);
* resource-bundle locators and a locale resolver (HV 12.11, 12.12);
* a property-name provider (HV 12.18);
* an annotation processor for compile-time checks (HV 13) **(doc)**.

**Why it cannot be the engine [V] (doc).** Hibernate Validator works on Java annotation types:

* its programmatic API still names annotation classes and creates annotation instances as JDK proxies;
* it reads fields and getters through `java.lang.reflect`;
* it interpolates with Jakarta EL by default (BV 6.3, HV 12.9).

Each of these breaks a family rule:

* Scala annotations only (Refl. ADR-022);
* no `java.lang.reflect` invocation;
* Scala.js support.

Hibernate's own native-image support for the validator factory exists only when Quarkus manages it (HV, native image notes). Of everything Hibernate Validator is, only its *design* and its *algorithms* survive these rules.

**What can be reused soundly (Q-V9).** Hibernate Validator is licensed under the Apache License 2.0 **(doc)**:

1. **Algorithms**, ported to Scala with attribution: the check-digit algorithms of `@LuhnCheck`, `@Mod10Check`, `@Mod11Check`, `@CreditCardNumber`, `@EAN` and `@ISBN`, the e-mail and URL checks, and `@UniqueElements`. They are small and well tested, and porting keeps their behaviour.
2. **Test vectors**: the valid and invalid inputs of Hibernate Validator's tests for those constraints, and the edge cases that BV 8 states for the built-ins, become this framework's conformance data.
3. **Translations**: the default messages of the built-in constraints in Hibernate Validator's `ValidationMessages` files, in many languages, as the default catalog (8.3).
4. **Nothing linked**: no artifact of Hibernate Validator, of the Jakarta Validation API or of Jakarta EL on any class path. A JVM-only bridge that delegates to Hibernate Validator would split behaviour between platforms and is rejected (ADR-V01).

**Names kept for migration [D]** (Q-V14). The built-in constraints keep Jakarta's names and attribute names (`@Size(min, max)`, `@Pattern(regexp)`, `@Min(value)`, `@Digits(integer, fraction)`, `message`, `groups`). Migrating a class is then mostly an import change: `jakarta.validation.constraints.Size` becomes `com.anjunar.scalaee.validation.constraints.Size`, and `jakarta.validation.Valid` becomes `com.anjunar.scalaee.validation.Valid`.

### 2.2 Scala EE Reflection: what a validator gets

The constraint probe (`spikes/constraint-probe`) is a validation walk of about seventy lines, written over Reflection's public API with stand-in constraint classes **[V]** (E-V1 to E-V7):

* **Effective annotations per property.** A constraint on a trait member reaches the implementing case class's property along the override chain:
  * `Named.name` carries `@NotBlank`, and `Booking.name` reports it with `inherited=true` and the source `Named#name()` (Refl. 8.7).
  * Constraints on case-class parameters arrive with the site `ConstructorParameter`.
  * Default arguments are marked as not explicit.
* **Typed instances.** `property.annotation[Size]` gives a `Size` with its `min` and `max`. A stable object as an argument yields that very object: `Satisfies.rule eq EndAfterStart` is `true` (E-V2).
* **Composition.** The meta-annotations of a composed constraint (`@NotBlank @Size(min = 3, max = 20) final class Username`) come with typed instances (E-V2).
* **Values.** `Reflection.ofInstance(obj)` and `MemberProperty.get` read every property through generated dispatchers, with no `java.lang.reflect` (Refl. 10.1).
* **Limits:**
  * a function as an annotation argument is outside Reflection's argument subset: R102, an `Unevaluated` value and no typed instance (E-V5, Refl. 8.6);
  * type-argument annotations are not modelled (E-V4; for what Reflection's revision 13 states, see 9.2);
  * the `Annotated` scope misses classes with only property constraints (E-V10).

The probe printed identical lines on the JVM, in a native image and on Node.js, apart from the platform line and the regular-expression lines (E-V8).

### 2.3 Scala EE Property, Scala EE CDI

**Property [V] (doc).** Draft 0.4 of the Property Framework is decided **[D]** (Prop., status). Its section 12.9 already fixes validation's place:

* validation resolves the logical model through `scala-ee-property-resolution`;
* it reads constraints from `LogicalProperty.annotations`, which are the member's effective annotations;
* it validates `get` values;
* for live validation it subscribes `onChange` on the instances;
* error messages per field can themselves be properties.

The JSON mapper's deserialisation validates in a first phase and writes only without errors, inside one `Property.batch` (Prop. 13.3). The dependency graph puts validation among the consumers of the resolution engine, and nothing in the core depends on a consumer (Prop. 3.2).

**CDI [V] (doc).** Scala EE CDI draft 0.12 follows CDI 4.1 with Weld as the model:

* portable extensions (CDI 10.1);
* interceptors with `@Priority` (CDI 9.1);
* proxies generated at build time (owner decision of 2026-12-03, CDI 7.2);
* a build-time deployment validation run, `cdiValidate` (CDI 3.4, 12.5).

That run validates the *deployment*, not objects: the two meanings of "validation" must not be confused in names. This document's build task is therefore `validationCheck` (13.1).

### 2.4 How anjunar uses Jakarta Validation today

anjunar-stack (`38b80ce8` of 2026-12-03, Scala 3.9, Hibernate Validator 9.1.4.Final with Expressly 6.0.0) is the owner's largest user **[V]** (E-V14, (src)).

| Kind | Count |
|---|---|
| `@Size` | 363 |
| `@NotBlank` | 219 |
| `@NotNull` | 194 |
| `@Pattern` | 160 (86 distinct expressions, counting the constants they name) |
| `@Min` / `@Max` | 64 / 41 |
| `@Valid` (all on `java.util.List` properties) | 32 |
| `@Email` | 16 |
| `@AssertTrue` / `@AssertFalse` | 6 / 2 |
| `@Digits` | 6 |
| `@DecimalMin` | 5 |
| `@NotEmpty` | 4 |
| Temporal constraints, `@GroupSequence`, `@ConvertGroup`, Hibernate's own constraints, `payload` | 0 |
| Method validation | 0 files |
| `groups = Array(classOf[...])` | 55 (`Publication` 29, `McpTextEditing` 26; the latter extends `Default`) |
| Custom constraints | 23 Java `@interface`s, all `@Target(TYPE)`, with 23 Scala validators |
| Constrained members by kind | 608 `var`, 43 `val`, 58 `def`, 9 other |

What this shows:

* **The 23 class-level constraints report on properties.** Every violation goes through a helper, `ConstraintChecks.field(context, name, message)(valid)`, which calls `addPropertyNode(name)`. Four of them report indexed paths below a list property (`fields[i].key`, `consents[i].text`). Not one reports on the object (E-V14). What they check is classified in 3.5.
* **The 58 constrained `def`s are never validated by Hibernate Validator**, which only knows JavaBeans getters (BV 5.1) **(src)**. They sit on response models (`ContentMcpModels`) and feed the JSON Schema export of the JSON mapper. This framework would validate them, because Reflection describes parameterless `def`s as properties (Q-V4).
* **Messages** are catalog keys (`{com.anjunar.stack.validation.*}`) in `ValidationMessages_de` and `_en` **(src)**. They are interpolated by a `RequestMessageInterpolator` that wraps Hibernate's `ParameterMessageInterpolator` (no EL) with the request's locale. The `ValidatorFactory` is a CDI `@ApplicationScoped` producer.
* **Results.** `BeanValidation.validate(entity, validator, groups*)` unproxies Hibernate ORM proxies and converts paths into JSON arrays (`["fields", 2, "key"]`), replacing names by their `@JsonbProperty` names **(src)**. Failures become HTTP 400 `problem+json` with `errors: [{path, message}]`.
* **Patterns.** None of the 86 distinct expressions uses a feature that needs ECMAScript 2018 (look-behind, `\p{…}`, `(?U)`), and none uses flags **[V]** (E-V14). They would run unchanged on Scala.js (10.3).

### 2.5 The JSON mapper

The JSON mapper (`json-mapper`, Scala 3.3) **(src)**:

* takes an optional `jakarta.validation.Validator`;
* calls `validateValue(instance.getClass, property.name, value)` per property during deserialisation, collects the violations and writes nothing on error;
* never validates the whole object after deserialisation, so a cross-property rule cannot run there today;
* maps constraints to JSON Schema in `JsonSchemaDerivation` (9.5).

Hibernate Validator is a test dependency of the mapper only.

### 2.6 The validators of `scalajs-ui`

The forms of `scalajs-ui` have their own validation, unrelated to Jakarta's **(src)**:

* **Annotations:** `StaticAnnotation` case classes in `ui/forms/validators/`.
* **Dispatch:** a `ValidatorFactory.createValidator` that switches on the annotation's class-name *string*. Annotations come from the owner's older macro reflection (`reflect.Annotation(annotationClassName, parameters)`).
* **Validators:** `Validator[-V].validate(value): Option[String]`; a `MessageValidator` with `i18n"..."` messages and a German catalog `ValidationI18n.german`.
* **Temporal checks:** through scala-java-time and the browser's clock.
* **Controls:** a `Control` holds `validators: ListProperty` and `errors: ListProperty[String]`. It validates only once dirty, unless forced. Server messages arrive through `setErrors`, and `Formular.setErrorResponses(Seq[ErrorResponse(message, path)])` distributes them by the head of the path.
* **Gaps:** there is no cross-field validation. The server's constraints and the form's validators are kept in sync by hand (`@(X @field)` in anjunar's frontends).

Section 10.5 says what these validators become.

---

## 3. Goals and non-goals

### 3.1 Goals

* **G1 Jakarta's model, Scala's syntax [D].** Constraints, composition, groups, sequences, cascading, container elements, paths and messages, as a Jakarta Validation user knows them, written as Scala 3 annotations.
* **G2 Cross-property constraints [D]** (brief). They are type-safe where Scala allows it, checked by the build where it does not, and reported on the constrained property.
* **G3 No run-time reflection, native image first [D]** (brief). All metadata comes from Reflection's build-time output. A native image needs no reachability metadata for validation **[V]** (E-V9).
* **G4 The same results on every platform [D].** JVM, native image and Scala.js give the same violations for the same object, the same groups and the same catalog. The documented exceptions are regular-expression features (10.3) and the formatting of numbers and dates in messages (8.5).
* **G5 Forms in the browser [D]** (brief). Live validation of a form's model, re-running exactly the constraints a change affects, with the same constraints and messages as the server.
* **G6 Deterministic and explainable [D].** Evaluation order is defined (6.5), so fail-fast and tests are deterministic. The build check explains every rejected declaration (13.6).
* **G7 A small core [D].** The core depends on `scala-ee-reflection-api` only; integrations are separate modules.

### 3.2 Non-goals

* **Method validation [U]** (brief): parameter, return-value and cross-parameter constraints, `@ValidateOnExecution`, the CDI interceptor of BV 11.3.3, constructor validation.
* **Class-level constraints [U]** (brief): constraints on types, `@ScriptAssert`, `@GroupSequenceProvider` (it is declared on the class).
* **Jakarta API compatibility [U]** (brief). No `jakarta.validation` types, no `validation.xml`, no `ValidationProviderResolver`, no JNDI. Jakarta's ecosystem (Jakarta REST, Faces and Persistence integrations, BV 11.4 to 11.6) does not see this validator.
* **Expression Language [U]** in messages (8.1).
* **Asynchronous validators [U] in 1.0.** Validators are synchronous and pure; a server round trip, such as "is this e-mail taken?", is the application's or the form's concern.
* **Java annotations as constraints [U]** (Refl. ADR-022). anjunar's 23 Java `@interface`s become Scala constraints or rules (3.5).

### 3.3 What is lost without class-level constraints

Class-level constraints serve five purposes in Jakarta Validation (BV 5.2, HV 2.1.4, 6.2) **(doc)**. Each is weighed here against what this design offers.

| Purpose | With class-level constraints | Here | Loss |
|---|---|---|---|
| A rule over several properties | `@ValidPassengerCount` on the class, reading the fields | A cross-property constraint on the property the rule is about (section 5) | None for the rule itself |
| Reporting on a property | `addPropertyNode("x")` in a custom violation | The constrained property's path, the default | None; simpler |
| Reporting below a property | `addPropertyNode("fields").addPropertyNode("key").inIterable().atIndex(i)` | The same sub-path below the constrained property (5.5) | None |
| Reporting on the object | The default: an empty path, `ElementKind.BEAN` | Not possible: a message must be attached to one property | A form-level message has no home. **[D]** accepted. |
| Scripts | `@ScriptAssert(lang = "javascript", script = …)` | None | Intended: no script engine on native or Scala.js |

**Reuse across classes** is kept by both forms. A class-level `@DateRange(start = "from", end = "to")` becomes `@GreaterThan("from")` on `to`. A rule object that several classes share takes a common trait as its owner type (5.3).

**Inheritance** is kept: constraints on a trait's members reach every implementing class (Refl. 8.7) **[V]** (E-V1).

**Cascading** is kept: a class whose properties carry cross-property constraints is validated wherever it is reached through `@Valid`.

**The one real loss** is a message about the object as a whole ("the booking overlaps another booking"). Such checks usually need services or a database and belong in the application anyway. For the rest, attaching the message to the property whose change would fix it is usually the better user experience. The owner decided this trade **[D]** (brief). AP0's kill criterion K1 (16.4) tested it and did not fire **[V]** (E-V19).

### 3.4 What is lost without method validation

Method validation is Jakarta's tool for service and endpoint contracts (BV 5.6, 6.1.2, 11.3.3) **(doc)**:

* constraints on parameters and return values;
* cross-parameter constraints;
* Liskov rules for overriding methods;
* a CDI interceptor at priority 4800 that validates every call.

Without it:

* **Endpoints and services validate their inputs explicitly.** An input object is validated after deserialisation (the JSON mapper does this, 9.5) or by a call (`validator.validate(command).orThrow()`). anjunar has no method validation at all **[V]** (E-V14), and its REST layer already calls `BeanValidation.validate` explicitly **(src)**.
* **There is no constructor validation**, so a case class is not checked when it is built. `validator.validated(value)` returns `Either[Violations, T]` for the smart-constructor pattern (12.1).
* **No interceptor is needed** (9.4). This removes a run-time cost on every intercepted call and a dependency on CDI's interception for correctness.

**Return values** are a contract that only tests check.

**Recommendation [D].** Accept the brief. Revisit only if a REST layer of the family wants declarative endpoint contracts. Even then, validate a request object rather than parameters.

### 3.5 Do cross-property constraints cover what anjunar does with class-level constraints?

Each of the 40 checks through `ConstraintChecks.field`, and the four validators with indexed reports, was read and classified **(src)**. E-V14 counts them; the classification below is a reading, not a measurement. The table shows how each kind is expressed here.

| Kind | Examples in anjunar | Here |
|---|---|---|
| **Order of two properties** | `endsAt` ≥ `startsAt` (`ScheduleEvent`); `lastDate` after the first date (`ScheduleSeries`); `minimum` ≤ `capacity` (`GroupTerms`) | `@GreaterThan("startsAt", orEqual = true)` on `endsAt`; `@LessThan("capacity", orEqual = true)` on `minimum` |
| **Required or forbidden depending on another property** | `audio` required if `provider == "INTERNAL"` and empty otherwise; `url` must be `https://` unless internal (`TrackSource`); `amount` required unless the pricing is "on request" (`OfferingPrice`); `priceAmount` required if paid and on sale (`Course`); `targetId` given if and only if `targetType` is (`NewsletterSequence`) | `@RequiredWhen("provider", in = Array("INTERNAL"))`, `@NullWhen("provider", notIn = Array("INTERNAL"))`, `@BothOrNeither("targetType")`; a rule object where two conditions combine (`priceAmount`) |
| **A state that requires other properties** | `status == "READY_FOR_REVIEW"` requires a title, goal, desired behaviour and an acceptance criterion, reported on `status` (`RequirementDraft`) | A rule object on `status` with four dependencies |
| **An aggregate over many properties** | All requirement texts together ≤ 8,000 UTF-8 bytes, reported on `goal` (`RequirementDraft`) | A rule object on `goal` whose dependencies are the text properties |
| **A collection invariant that reads the owner** | Unique keys of `fields`; every entry's `owner.id == value.id` (`GalleryImage`, `SiteProfile`); unique chapter ids, at most 500 lessons (`Course`) | A rule object on the collection, with the dependency `_.id` where the owner is read |
| **A collection invariant with indexed reports** | Duplicate consent keys and links reported at `consents[i].key` and `consents[i].text` (`GroupTerms`); reserved or duplicate field keys at `fields[i].key` (`InquiryForm`, `GroupTerms`); overlapping hours (`CalendarAvailability`, `CommissionTerms`) | A rule object without dependencies on the collection that reports `atIndex(i).property("key")` below it (5.3, 5.5); for `GroupTerms` **[V]** (E-V19) |
| **A single property, written as a class constraint** | A valid `ZoneId` in `timeZone`; an image that is not a new upload; the length of a schedule text; a reserved page address in `slug`; the waveform's `peaks` | A plain custom constraint on that property: no cross-property constraint needed |

Every check of the 23 constraints has a place in this table, with the same path **(src)**.

**AP0's result (X2, report §4).** AP0 re-expressed `ScheduleEvent`, `GroupTerms` and `RequirementDraft`: 9 of the 40 call sites and the indexed reports of `GroupTerms`, in twelve re-expressions. For 61 fixtures, Hibernate Validator 9.1.4 running anjunar's own validators and AP0 give the same 68 violations, with the same paths and message keys **[V]** (E-V19). The other 31 call sites remain classified by reading **(src)**; the forms that cover their kinds have now run, except required and forbidden values (`TrackSource`), which ran only in AP0's own suite (E-V17). Three consequences:

* **Most checks are property constraints.** Seven of the twelve re-expressions read nothing but their own property: a plain property constraint (the last row), or a rule without dependencies on a collection (the indexed reports, and distinct references). In anjunar they sit in the class-level validators beside the real cross-property checks **(src)**. Migration starts with these (17.3), because they never need a dependency.
* **Rule objects carry the rest.** The ones that read many properties (`RequirementDraft`) need as many declared dependencies: `TextWithinLimit` has 14. That is the price of exact re-validation, and the build check lists them (13.6).
* **`isValidAbsent` carries semantics.** Two of anjunar's checks fail or count on an absent value: the time zone, and the text budget. They give Hibernate's results only because `isValidAbsent` is part of the validator (4.2, 5.3) **[V]** (E-V19).

---

## 4. Constraint model

### 4.1 Constraint annotations

A constraint is a Scala annotation class that meets four conditions **[D]** (ADR-V04):

1. It extends `StaticAnnotation`.
2. It carries Reflection's `@reflect`. Reflection then enforces public `val` parameters (R115) and fails the build for an argument outside its subset (Refl. 8.6) **[V] (doc)**.
3. It carries the meta-annotation `@Constraint`, which names its validators.
4. It has a `message: String` parameter and a `groups: Array[Class[?]]` parameter, both with defaults.

```scala
package com.anjunar.scalaee.validation.constraints

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.Constraint
import com.anjunar.scalaee.validation.internal.validators.{SizeOfString, SizeOfIterable, SizeOfMap, SizeOfArray}
import scala.annotation.StaticAnnotation

@reflect @Constraint(validatedBy = Array(SizeOfString, SizeOfIterable, SizeOfMap, SizeOfArray))
final class Size(
    val min: Int = 0,
    val max: Int = Int.MaxValue,
    val message: String = "{scalaee.validation.Size.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation
```

Every element of this declaration was verified in the probe **[V]** (E-V1, E-V2):

* the `@reflect` constraint class;
* default arguments, marked as not explicit;
* `groups` as class literals (`groups=[classOf[Strict]]`);
* stable objects as arguments, with typed instances.

The one element draft 0.1 left open, `validatedBy` as an *array* of objects (A-V1), AP0 verified on all four targets: the array yields the validator objects themselves **[V]** (E-V20).

**Where constraints may stand [D]** (ADR-V02):

* on a property: a `val`, `var` or `lazy val`, a parameterless `def`, or a case-class constructor parameter, which Reflection reports as the property's constructor-parameter site **[V]** (E-V1);
* on an abstract member of a trait, from where it reaches every implementation (Refl. 8.7) **[V]** (E-V1).

**Where they may not stand [U]**, each reported by the build check (13.6):

* a class (V102), except a constraint class itself, whose meta-constraints are its composing constraints (4.3);
* a method with parameters, or one of its parameters (V103);
* an unreadable property, whose type is outside Reflection's renderable subset (V114).

**No payload, no `validationAppliesTo` [D].** `validationAppliesTo` exists only for method validation (BV 3.1.1.4). anjunar never uses `payload` **[V]** (E-V14), and a severity is better expressed by a group. The owner decided to leave it out of 1.0 (Q-V10); it can be added later without breaking anything.

### 4.2 Validators

```scala
package com.anjunar.scalaee.validation.spi

import scala.reflect.ClassTag

/** Checks constraints of type A on present values of type V. Implementations are stateless and thread-safe. */
abstract class ConstraintValidator[A <: StaticAnnotation, V](using val valueClass: ClassTag[V]):

  /** The check. `value` is never null and never an `Option`: absent values are decided by `isValidAbsent`. */
  def isValid(value: V, constraint: A, context: ConstraintContext): Boolean

  /** Whether an absent value (null, None) satisfies the constraint. True for every built-in but the three below. */
  def isValidAbsent(constraint: A): Boolean = true

/** A validator that prepares a constraint's attributes once per declaration, such as a compiled pattern. */
abstract class PreparingValidator[A <: StaticAnnotation, V: ClassTag, P] extends ConstraintValidator[A, V]:
  def prepare(constraint: A): P                                          // when the metadata is built
  def check(value: V, prepared: P, context: ConstraintContext): Boolean  // what the engine calls
  final def isValid(value: V, constraint: A, context: ConstraintContext): Boolean =
    check(value, prepare(constraint), context)                           // for direct use, unprepared
```

The rules **[D]** (ADR-V04):

* **Resolution at build time or by explicit registration, never by discovery.** The validators of a constraint are named in its `@Constraint`:
  * `validatedBy` takes stable objects: stateless validators, used as they are;
  * `validatedByClass` takes classes, which are instantiated once per `ValidatorFactory`. This goes through Reflection's constructor dispatch (Refl. 10.1), or through CDI when the class is a bean (9.4).

  A `ValidatorFactory` can add validators for constraints it does not own (`ValidatorFactory.builder.validator[Size](SizeOfMyRange)`), and the metadata build sees exactly those. The validator never scans the class path and never uses `ServiceLoader` for validators.
* **Selection by the value's class.** Among a constraint's validators, the first whose `valueClass` accepts the value applies. Primitive values are compared through their boxes. Generic arguments are erased, so `SizeOfIterable` serves `List[String]` and `Set[Int]` alike.

  The build check makes the same choice statically from the property's declared type, where Reflection's `Type` names a class (V104). Precise static selection over generic types needs Reflection's conformance algebra of phase 4 (RR-V5).

  At run time, a value that no validator accepts is a `ConstraintDeclarationException` naming the constraint, the property and the value's class: a declaration error, not a violation (BV 3.4 says the same with `UnexpectedTypeException`).
* **No `initialize`.** The typed annotation instance is passed to every call. A validator that needs a prepared form of its attributes extends `PreparingValidator`. Its `prepare` runs once per declaration when the metadata is built, and the result is kept in the constraint's descriptor (12.3). `@Pattern` keeps its compiled `java.util.regex.Pattern` there.
* **Absent values.** `null` and `None` are absent. A validator sees only present values; for absent ones `isValidAbsent` decides. For `null` it is `true` for every built-in except `@NotNull`, `@NotEmpty` and `@NotBlank`, as BV 8 recommends **[D]**.

  For `None` the owner decided the Scala reading (Q-V5): every constraint except `@NotNull` passes, so `@NotBlank name: Option[String]` means "if present, not blank". Jakarta's reading of `Optional` would make `None` fail `@NotBlank` and `@NotEmpty` too.
* **Purity.** A validator must not change the value or the object (BV 3.4). The only side channel is its context, for message parameters and custom violations (6.6).

A custom constraint, with its validator, in the style anjunar needs for `timeZone`:

```scala
import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.Constraint
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}
import scala.annotation.StaticAnnotation

@reflect @Constraint(validatedBy = Array(ZoneIdValidator))
final class ValidZoneId(
    val message: String = "{com.anjunar.stack.validation.time-zone}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object ZoneIdValidator extends ConstraintValidator[ValidZoneId, String]:
  def isValid(value: String, constraint: ValidZoneId, context: ConstraintContext): Boolean = zone(value)
  // anjunar checks ZoneId.of("") for a missing zone, which fails: an absent zone is invalid
  override def isValidAbsent(constraint: ValidZoneId): Boolean = zone("")
  private def zone(id: String): Boolean = scala.util.Try(java.time.ZoneId.of(id.trim)).isSuccess

final class ScheduleEvent(
    @NotBlank @ValidZoneId var timeZone: String,
    // ...
)
```

AP0 ran this constraint against anjunar's own validator, with the same results **[V]** (E-V19). Without the `isValidAbsent` override, an absent zone would pass and the results would differ. On Scala.js, `java.time.ZoneId` needs `scala-java-time` and its time-zone database, which AP0's suite adds (10.3).

### 4.3 Composition

A constraint whose class carries other constraints is *composed*; its meta-constraints are its *composing constraints* (BV 3.3) **[D]**. This is verified for `Username` in E-V2:

```scala
@reflect @NotBlank @Size(min = 3, max = 20) @Pattern(regexp = "[a-z0-9_]+")
@Constraint(validatedBy = Array())
final class Username(
    @OverridesAttribute(classOf[Size], "max") val max: Int = 20,
    val message: String = "{app.Username.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

final case class Account(@Username(max = 30) login: String)
```

* **Groups.** The composing constraints inherit the composed constraint's groups; their own `groups` are ignored, as in BV 3.3.
* **Reports.** Each failing composing constraint is reported with its own message, unless the class carries `@ReportAsSingleViolation`. Then one violation with the composed constraint's message is reported **[D]**.
* **Composition with a validator of its own.** A composed constraint may also have validators; they run after its composing constraints **[D]**.
* **`@OverridesAttribute`.** It sits on a constructor parameter of the composed constraint. The metadata build then creates the composing instance with the overridden value through the composing class's constructor dispatch: every constraint class is described (`@reflect`), so its constructor is invocable (Refl. 10.1). Reflection reports annotations on the constructor parameters of annotation classes, so RR-V3 is met: AP0's `@Username(max = 8)` builds its composing `@Size` with `max = 8` on all four targets **[V]** (E-V20, A-V3).
* **Not in 1.0 [U]** (Q-V11): Hibernate's boolean composition `@ConstraintComposition(OR)` (HV 12.6.2).
* **Cycles.** A composition that contains itself, directly or indirectly, is V108 at build time and a `ConstraintDefinitionException` when the metadata is built **[D]**.

### 4.4 The built-in constraints

The Jakarta set, with Scala's types added. In the table, "absent" means null or `None`; every constraint not listed as failing on absent values accepts them **[D]**.

| Constraint | Attributes | Accepts | Absent | Notes |
|---|---|---|---|---|
| `@Null`, `@NotNull` | — | Any | `@NotNull` fails | On an `Option`, `@NotNull` means `Some` (Q-V5) |
| `@AssertTrue`, `@AssertFalse` | — | `Boolean` | — | |
| `@Min`, `@Max` | `value: Long` | `Byte`, `Short`, `Int`, `Long`, `BigInt`, `BigDecimal` (Scala and `java.math`), `Float`, `Double` | — | Unlike BV 8, floating point is accepted; it is compared exactly as a `BigDecimal` of the double's value. HV accepts it too. |
| `@DecimalMin`, `@DecimalMax` | `value: String`, `inclusive = true` | As `@Min`, and `CharSequence` | — | `value` is parsed when the metadata is built; a bad number is V109 |
| `@Positive`, `@PositiveOrZero`, `@Negative`, `@NegativeOrZero` | — | As `@Min` | — | |
| `@Digits` | `integer`, `fraction` | As `@DecimalMin` | — | |
| `@Size` | `min`, `max` | `CharSequence`, `Iterable`, `Map` (Scala and Java), `Array`, the Property Framework's collection properties (9.3) | — | |
| `@NotEmpty` | — | As `@Size` | Fails on null; `None` per Q-V5 | |
| `@NotBlank` | — | `CharSequence` | Fails on null; `None` per Q-V5 | Blank means `Character.isWhitespace` for every character, as in HV: Hibernate 9.1.4's validator and AP0's agree on nine edge cases, among them NUL and the no-break space (not blank) and the em space, the ideographic space and the line separator (blank) **[V]** (E-V25) |
| `@Pattern` | `regexp`, `flags: Array[Pattern.Flag]` | `CharSequence` | — | The whole value must match (`matches`). The expression compiles at build time on the JVM (V110), and the build checks its portability to Scala.js (V111, 10.3). |
| `@Email` | `regexp = ".*"`, `flags` | `CharSequence` | — | Hibernate's algorithm, ported (2.1). Hibernate converts an internationalised domain with `java.net.IDN`, which Scala.js lacks: the port carries its own IDNA ToASCII (Punycode, RFC 3492) and uses it on every platform, so that they agree **[D]**. It follows nameprep but for what needs Unicode's tables; the differences are below (Q-V20). With full IPv6 literals it passes all 389 of Hibernate's e-mail vectors **[V]** (E-V42) |
| `@Past`, `@PastOrPresent`, `@Future`, `@FutureOrPresent` | — | `java.time` types | — | In `scala-ee-validation-time` (10.3), on `Instant`, `LocalDate`, `LocalDateTime`, `LocalTime`, `MonthDay`, `OffsetDateTime`, `OffsetTime`, `Year`, `YearMonth`, `ZonedDateTime` and every `ChronoLocalDate` (`JapaneseDate` on the JVM and native only, 10.3). Not on `java.util.Date` and `Calendar`, which Hibernate accepts **[D]**. The clock comes from a `ClockProvider` registered on the factory as an extension (6.6, BV 9.2.5), by default the system clock. Hibernate's temporal validation tolerance is a second extension, `ClockProvider.ToleranceKey` **[V]** (E-V42) |

From Hibernate Validator (HV 2.3.2), chosen for general use and portability **[D]** (Q-V9):

| Constraint | Module | Notes |
|---|---|---|
| `@Length(min, max)`, `@CodePointLength(min, max)` | core | Length of a `CharSequence` in UTF-16 units or in code points |
| `@Range(min, max)` | core | `@Min` and `@Max` in one |
| `@URL(protocol, host, port, regexp)` | core | Hibernate's default `URLValidator`, without `java.net.URL`, which Scala.js lacks; ported. It passes Hibernate's 102 URL vectors **[V]** (E-V42). Hibernate's `RegexpURLValidator`, an alternative chosen by configuration, is not ported **[D]** |
| `@UUID(allowEmpty, allowNil, version, variant, letterCase)` | core | |
| `@UniqueElements` | core | Equality per `==` |
| `@LuhnCheck`, `@Mod10Check`, `@Mod11Check`, `@CreditCardNumber`, `@EAN`, `@ISBN` | `-extras` | Check-digit algorithms, ported with their test vectors, which pass **[V]** (E-V42). Bad indexes, multipliers and weights are V109. `@CreditCardNumber` and `@EAN` are composed as Hibernate's are, of `@LuhnCheck` and `@Mod10Check` |
| `@Normalized(form)` | `-extras`, JVM and native only | Uses `java.text.Normalizer`, which Scala.js does not provide. Its source is among `-extras`' JVM sources, so the module has no `@Normalized` on Scala.js **[V]** (E-V41) |
| `@DurationMin`, `@DurationMax` | `-time` | The bound in the message is the parameter `{duration}`, its units translated (8.2). A bound that overflows a `Duration` is V109 |
| `@Currency`, the country-specific constraints (`@CPF`, `@PESEL`, …), `@BitcoinAddress`, `@ScriptAssert`, `@ParameterScriptAssert` | — | **[U]**: a money API, country rules without a user here, a class-level script and method validation |

The cross-property built-ins are in 5.2, the cascade marker `@Valid` in 6.3, the container element constraints `@Each`, `@EachKey` and `@EachValue` in 6.4.

**Against Hibernate Validator [V]** (E-V33). Phase V1's conformance suite validates 668 inputs against the built-ins: numbers of every type at and around their bounds, NaN, the infinities, -0.0, `BigDecimal` beyond a double's range, strings for the text built-ins, containers. It compares each verdict with Hibernate Validator 9.1.4's, recorded in a golden file (17.2). All of them agree but nineteen, where this library decides otherwise on purpose **[D]** (Q-V17):

* **Exact bounds.** `@Min` and `@Max` compare floating point exactly (above). Hibernate converts the bound to a double, so its `@Max(Long.MaxValue)` accepts the double 2⁶³. One input.
* **NaN has no sign.** NaN fails every bound and every sign constraint. Hibernate's validators for `Double` agree. Its validator for `Number`, which a property of a general number type gets, orders NaN above zero (`Double.compare`), so `@Positive` accepts it. Two inputs.
* **A `BigDecimal` is read exactly.** `1E-400` is positive. Hibernate's validator for `Number` reads it as a double, which is zero. Two inputs.
* **-0.0 is zero** for `@Min`, `@Max` and the sign constraints, as `@DecimalMin` reads it in both libraries. Hibernate's `@Min` and sign validators order it below zero (`Double.compare`), so `@PositiveOrZero` rejects it and `@Negative` accepts it. Eight inputs.
* **NaN and the infinities have no digits.** `@Digits` fails on them, where Hibernate throws a `ValidationException`. Four inputs.
* **`@UniqueElements` compares with `==`.** `1` and `1L` are duplicates, and so are `0.0` and `-0.0`; Hibernate's `equals` keeps them apart. NaN is a duplicate of NaN in both, as `Double.equals` has it. Two inputs.

Against a decimal (`@DecimalMin`, `@DecimalMax`, the sign constraints, `@Digits`), floating point is read by its shortest decimal, as Hibernate reads it through `BigDecimal.valueOf` and `Float.toString`, so that `0.1` meets `@DecimalMin("0.1")` **[D]**. Scala.js prints numbers as JavaScript does, so the core computes the JDK's shortest decimal itself there. The suite compares it with the JDK's on 1,538 values (10.3) **[V]** (E-V33).

**Phase V3's constraints against Hibernate Validator [V]** (E-V42). The conformance suite holds the vectors of thirteen of Hibernate 9.1.4's test classes as data: those of the check digits, `@Normalized`, the durations, the temporal validation tolerance, `@Email` and `@URL`. Each input is checked against the verdict the test expects and against Hibernate's own, recorded in a golden file. A third check compares the two, so that an error in porting a test cannot pass silently. All 1,116 verdicts equal Hibernate's. That includes the 23 inputs only Hibernate's `RegexpURLValidator` rejects, and the 168 edge cases of this project: now, and one step before and after it, per temporal type. None is a deviation on purpose. Sixteen bad declarations are V109, where Hibernate throws from `initialize` (V3 §3).

**What a value may cost [V]** (1.0.1 and 1.1, E-V53). A client chooses the value a constraint reads, so no built-in costs the square of its length. `@Email` refuses a domain label of more than 63 code points before Punycode, whose cost is the square of a label's different characters; the verdict is the same, since the result would be longer still. A text of more than 4,096 characters is no number for `@Digits`, whose conversion is quadratic too. `@UniqueElements` finds duplicates by their order where more than 64 texts, `Long`s or UUIDs are compared, since their hash codes are the client's choice as well. An application's own `regexp` can still backtrack as any regular expression can, and `@Size` beside it does not help: both run.

**The IDNA of `@Email` [D]** (Q-V20). The core's ToASCII follows RFC 3490 and nameprep (RFC 3491) in the parts that need no Unicode tables:

* table B.1 is removed, and `Character.toLowerCase` stands for B.2's case folding;
* the prohibited characters of tables C.1.2 to C.9 that survive normalisation are rejected;
* the bidirectional rule holds, with table D.1, and the Latin letters for D.2;
* empty labels fail, and a trailing separator stays, as in the JDK.

It leaves out B.2's folding beyond lower case (`ß`, `ς`, `İ`, `ǅ`), NFKC (ligatures, full-width forms, `Ⅻ`, a decomposed `é`) and the check against Unicode 3.2's unassigned code points (table A.1). On 56 domains it agrees with `java.net.IDN.toASCII` on 45. Of the other eleven, nine convert on both sides to another ASCII form, and two the JDK rejects, so `@Email` accepts `user@a͸b.com`, which Hibernate rejects **[V]** (E-V43). The JDK carries the missing data in 20.7 KB of nameprep profile and 56 KB of normalisation data. Agreeing on every domain would cost a multiple of what remains of Q-V15's budget, on every platform (V3 §7). The owner accepted these differences as documented on 2026-12-05 (Q-V20).

### 4.5 Groups

Groups are types **[D]**, as in BV 5.4:

* A group is a trait. `com.anjunar.scalaee.validation.Default` is the group of every constraint that names none.
* **Group inheritance.** Validating group `G` validates the constraints of `G` and of every group `G` extends, transitively (BV 5.4.1). So anjunar's `trait McpTextEditing extends Default` keeps its meaning.
* **Group membership** is tested with `Class.isAssignableFrom` on the class literals. That is allowed by Refl. ADR-007, and behaves the same on the JVM and Scala.js **[V]** (E-V13).
* **Group sequences.** A trait annotated `@GroupSequence(Array(classOf[Basic], classOf[Expensive]))` is a sequence. The validator takes its groups in order and stops after the first group that produced a violation (BV 5.4.2).

  The annotation is on a group trait, not on a validated class, and is not a constraint. The trait becomes described because `@GroupSequence`'s class carries `@reflect` (Refl. 9.1).

  A cyclic sequence is V107 at build time and a `GroupDefinitionException` when the metadata is built.
* **Not in 1.0 [U]** (Q-V11), all unused in anjunar **[V]** (E-V14):
  * redefining `Default` per class (BV 5.4.3), since it is declared on the class;
  * `@GroupSequenceProvider` (HV 5.4.2);
  * group conversion `@ConvertGroup` (BV 5.4.5). It would be a parameter of `@Valid` (`@Valid(convert = Array(new ConvertGroup(classOf[A], classOf[B])))`, nested annotations of Refl. 8.6), and can be added without breaking anything.

```scala
trait Publication extends Default       // validating Publication also validates Default
trait Basic
trait Expensive
@GroupSequence(Array(classOf[Basic], classOf[Expensive])) trait Complete

final class Article(
    @NotBlank var title: String,                                              // Default
    @NotBlank(groups = Array(classOf[Publication])) var teaser: String,     // only when publishing
    @Pattern(regexp = "^[a-z0-9-]+$", groups = Array(classOf[Expensive])) var slug: String
)

validator.validate(article)                       // title
validator.validate(article, classOf[Publication]) // title and teaser
validator.validate(article, classOf[Complete])    // Basic first; Expensive only if Basic passed
```

---

## 5. Cross-property validation

### 5.1 The concept

A cross-property constraint has four parts **[D]** (ADR-V03):

1. It is declared on one property, the *constrained property*.
2. It reads that property's value and the values of a declared set of other properties of the same object, its *dependencies*.
3. It reports violations on the constrained property's path, or below it (5.5).
4. It belongs to groups, composes and is reported like any other constraint.

**What it does not do:**

* It does not read properties of other objects, except through the value of a dependency. A rule may follow `in(address).country`, but the dependency is `address`: replacing `address` re-validates, mutating `address.country` in place does not (5.9).
* It does not see the object itself. That keeps its dependencies complete, which re-validation needs (5.4).

There are two forms, because two kinds of rules exist (3.5).

### 5.2 Form 1: built-in constraints that name a property

Most cross-property rules in practice are comparisons and conditional presence (3.5). They get built-in constraints with the other property's name as a string literal **[D]**:

| Constraint | Meaning on the constrained property `p` with value `v` and the named property `q` with value `w` |
|---|---|
| `@GreaterThan(q, orEqual = false)`, `@LessThan(q, orEqual = false)` | `v > w` (or `>=`), `v < w` (or `<=`), for numbers, `CharSequence`, `java.time` types (with `-time`) and any `Comparable`; valid when `v` or `w` is absent |
| `@EqualTo(q)`, `@NotEqualTo(q)` | `v == w`, `v != w` |
| `@RequiredWhen(q, in = Array(...), notIn = Array(...))` | `v` must be present when `w`'s string form is in `in` (or not in `notIn`); with neither, when `w` is present |
| `@NullWhen(q, in, notIn)` | `v` must be absent under the same conditions |
| `@BothOrNeither(q)` | `v` is present exactly when `w` is present |

**An absent dependency never meets a condition [D].** For `@RequiredWhen` and `@NullWhen` with `in` or `notIn`, an absent `w` meets neither: with `in` that follows from the definition; with `notIn` it is a choice, because absent is "not in" any list. So `@RequiredWhen("provider", notIn = Array("INTERNAL"))` does not require `url` while `provider` is absent; `provider`'s own `@NotBlank` reports that. AP0 implements this rule (E-V17), and the JSON Schema mapping (9.5) follows it.

**String forms in `in` and `notIn`:**

* a Scala `enum` case or a Java enum constant by its name;
* a `Boolean` as `"true"` or `"false"`;
* a number by its decimal form;
* a `CharSequence` as it is.

Enum cases cannot be used directly, because the array would be untyped. Enum case arrays are in Reflection's argument subset (Refl. 8.6), so a typed variant `@RequiredWhenCase(q, cases = Array(Provider.Internal))` is possible later **[E]**.

**Checking the name [D]:**

* **At build time:** the build check (13.1) resolves `q` against the class's described properties. An unknown name is V105. A type that does not fit the constraint is V106, for example `@GreaterThan` on a `Boolean`, or between an `Int` and a `String`.
* **At run time:** the metadata build does the same and throws `ConstraintDeclarationException`, so a project without the build check fails at its first validation, not silently.

A string literal in an annotation is the only form Reflection's argument subset allows: a selector function is outside it and loses its typed instance **[V]** (E-V5).

```scala
import com.anjunar.scalaee.validation.constraints.*

final class TrackSource(
    @NotBlank var provider: String,
    @RequiredWhen("provider", in = Array("INTERNAL"))
    @NullWhen("provider", notIn = Array("INTERNAL"))
    var audio: Media,
    @Pattern(regexp = "^https://.*") @RequiredWhen("provider", notIn = Array("INTERNAL"))
    var url: String
)

final class ScheduleEvent(
    @NotNull var startsAt: LocalDateTime,
    @NotNull @GreaterThan("startsAt", orEqual = true, message = "{com.anjunar.stack.validation.event-time-order}")
    var endsAt: LocalDateTime
)
```

### 5.3 Form 2: rule objects

A rule that combines conditions, aggregates values or inspects a collection is Scala code **[D]** (ADR-V03). It is a stable object that extends `PropertyRule[T, V]`:

* `T` is the owner's class, or a trait that several owners share;
* `V` is the type of the constrained property.

It is named by `@Satisfies(rule)`. Reflection gives the annotation's typed instance with the object itself **[V]** (E-V2).

```scala
package com.anjunar.scalaee.validation

/** A cross-property rule on a property of type V of an owner of type T. Stateless; one instance per rule. */
abstract class PropertyRule[T, V](using val ownerClass: ClassTag[T], val valueClass: ClassTag[V]):
  private val declared = Vector.newBuilder[Dependency[T, ?]]
  private var sealedAfterInit = false   // set when the metadata is built; a later dependency(...) throws (5.4)

  /** Declares a dependency on the property that `selector` selects; checked by the compiler (5.4). */
  protected inline def dependency[W](inline selector: T => W): Dependency[T, W] =
    register[W](PropertyRef.name[T, W](selector))
  protected final def register[W](name: String): Dependency[T, W] = ...   // appends, unless sealed
  final def dependencies: Seq[Dependency[T, ?]] = ...

  def isValid(value: V, in: Snapshot[T], context: ConstraintContext): Boolean
  def isValidAbsent(in: Snapshot[T], context: ConstraintContext): Boolean = true

final class Dependency[T, W] private[validation] (val name: String)

/** The owner as a rule may see it: only through declared dependencies. */
trait Snapshot[T]:
  def apply[W](dependency: Dependency[T, W]): W
```

Rules from anjunar, re-expressed (3.5):

```scala
/** Course: a price is required when the course is paid and on sale (two conditions: a rule, not @RequiredWhen). */
object PriceWhenSold extends PropertyRule[Course, java.math.BigDecimal]:
  private val accessMode   = dependency(_.accessMode)
  private val salesEnabled = dependency(_.salesEnabled)
  def isValid(price: java.math.BigDecimal, in: Snapshot[Course], context: ConstraintContext) = true
  override def isValidAbsent(in: Snapshot[Course], context: ConstraintContext) =
    in(accessMode) != Course.Paid || !in(salesEnabled)

/** RequirementDraft: a draft ready for review needs its texts; reported on `status`. */
object ReadyForReview extends PropertyRule[RequirementDraft, String]:
  private val title    = dependency(_.title)
  private val goal     = dependency(_.goal)
  private val behavior = dependency(_.desiredBehavior)
  private val criteria = dependency(_.acceptanceCriteria)
  private def filled(s: String) = s != null && s.trim.nonEmpty
  def isValid(status: String, in: Snapshot[RequirementDraft], context: ConstraintContext) =
    status != "READY_FOR_REVIEW" ||
      (Seq(in(title), in(goal), in(behavior)).forall(filled) &&
        in(criteria).asScala.exists(c => c != null && c.trim.length >= 12 && c.trim.split("\\s+").length >= 3))

/** GalleryImage: unique keys, and every entry points back at its owner; reports the entry below `fields`. */
object FieldsBelongToOwner extends PropertyRule[GalleryImage, java.util.List[GalleryField]]:
  private val id = dependency(_.id)
  def isValid(fields: java.util.List[GalleryField], in: Snapshot[GalleryImage], context: ConstraintContext) =
    val seen = collection.mutable.Set.empty[String]
    val bad = fields.asScala.zipWithIndex.filterNot { (field, _) =>
      field != null && (field.owner == null || field.owner.id == in(id)) && seen.add(field.key)
    }
    bad.foreach((_, i) => context.violation("{com.anjunar.stack.validation.gallery-fields}").atIndex(i).property("key").add())
    bad.isEmpty                                          // every bad entry is reported, as anjunar does

final class RequirementDraft(
    @Satisfies(ReadyForReview, message = "{com.anjunar.stack.validation.requirement-ready}") var status: String,
    // ...
)
```

**A rule without dependencies [D].** A rule may declare no dependency. It is the form for a collection invariant that reads nothing but the collection: distinct references reported on the collection itself, or entries reported below it (`fields[i].key`, 5.5). Such a check is no cross-property check; a rule is chosen because it is plain Scala code with access to the context. It runs in level 2 like every rule, and is never skipped for a failing dependency (5.6). AP0 has four: `GroupTerms`' indexed reports became `AnswerableFields` and `SafeConsents`, with Hibernate's paths, and `RequirementDraft`'s distinct references `DistinctCapabilities` and `DistinctKnowledge` **[V]** (E-V19, 3.5).

**`isValidAbsent` of a rule** sees the snapshot too, so a rule can decide on an absent constrained value from its dependencies. AP0's `TextWithinLimit` on `RequirementDraft.goal` still counts its 14 dependencies, seven texts and seven lists, when `goal` is absent, as anjunar does **[V]** (E-V19).

**Checking the owner and value types [D].** A rule's `ownerClass` must accept the class it is declared in, and its `valueClass` the constrained property's values. The metadata build checks the first with `isAssignableFrom` (Refl. ADR-007) and the second like a validator's value class (4.2). The build check reports a mismatch as V106.

### 5.4 Type-safe property references

**For rule objects, the compiler checks [V]** (E-V16). `dependency(_.start)` is an inline macro that accepts only the selection of a parameterless member of `T` and yields a `Dependency[T, W]`, with `W` inferred from the member's type. The spike showed that each of the following fails to compile, on the JVM and on Scala.js:

| Mistake | Compiler message |
|---|---|
| A misspelt name | "value startt is not a member of dep.Booking - did you mean …start?" |
| An expression instead of a property | "expected the selection of a property of dep.Booking, such as _.start, but got …" |
| A dependency used at the wrong type | `v >= in(label)` with an `Int` `v` and a `String` `label`: no overload of `Int`'s `>=` |
| Another class's dependency passed to the snapshot | "Found: dep.Dependency[String, Int]" |

**Keeping dependencies complete [D].** The rule reads its dependencies through `Snapshot[T]`, which offers nothing but `apply(dependency)`, and the object itself is never passed. The spike verified the typing and the overlay of pending changes **[V]** (E-V16). Completeness rests on three further rules (A-V5):

* **Only the framework creates dependencies.** `Dependency` has no public constructor; the spike's was a public case class. AP0's has a `private[validation]` constructor **(src)**.
* **Dependencies are declared during initialisation.** `dependency(...)` registers during the rule object's initialisation. After the metadata is built the rule is sealed, and a later call, for example from inside `isValid`, throws `IllegalStateException` (R-V10). AP0 verified both on all four targets: `TextWithinLimit` has its 14 dependencies, in declaration order, when the metadata is built, and a registration after sealing throws **[V]** (E-V20).
* **No reading around the snapshot.** A rule must not reach the owner through a value: `field.owner` in a collection rule, or captured global state. The documentation forbids it, and nothing enforces it. A rule that does so is re-validated late, never wrongly validated in a full `validate`.

The overlay is how the JSON mapper validates before it writes (9.5).

**For built-in constraints, the build checks.** The property name is a string literal (5.2), checked by V105 and V106 at build time and again when the metadata is built.

**For callers.** `validator.validateProperty(booking, _.end)` and `validateValue[Booking](_.end, …)` use the same selector macro as `dependency`, verified in E-V3. The string forms remain for frameworks that work by name.

**By canonical path (1.1, Q-V21) [D].** `dependency(PropertyPath[Booking](_.start))` declares the same dependency as `dependency(_.start)`, from a path written once and shared with the ORM or a policy, and is typed the same way: the path's value type, or for a holder of the Property Framework what `PropertyValueAccess` reads it as (a `Vector` for a list property). A rule reads only its owner's properties (5.3), so a path of more than one step, or one that walks into elements, keys or values, is refused with an `IllegalArgumentException` when the rule is built. The selector macro stays the shorter form.

**Why not a selector in the annotation?** `@GreaterThan[Booking](_.start)` would be the most direct form, but an annotation argument that is a function has no typed instance and no stable representation in Reflection's metadata **[V]** (E-V5). Both forms therefore keep the selector out of the annotation: the name as a literal, or the selector inside a rule object.

### 5.5 The violation's path

A cross-property constraint reports on the path of its constrained property, `endsAt` **[D]** (ADR-V03). A violation built through the context may add nodes *below* that property:

* an index, a key or a nested property name (`fields[2].key`);
* never a sibling or the object.

`context.violation(template)` therefore offers only `atIndex`, `atKey` and `property`, each appending a node; there is nothing to go up. This covers anjunar's indexed reports (3.5) and keeps two properties' messages apart: a message is always shown on the field whose constraint failed. The rule may still *read* any dependency.

### 5.6 Evaluation order, dependencies and cycles

**Two levels [D]** (ADR-V05). For one object in one group, the validator evaluates in this order:

1. **Simple constraints** of every property: those that read only their property.
2. **Cross-property constraints** of every property.
3. **Cascades** into the values of `@Valid` properties (6.3).

**Skipping [D]** (Q-V6). By default a cross-property constraint is skipped when one of its dependencies has a violation from level 1 in the same pass. Examples:

* `@GreaterThan("startsAt")` on `endsAt` is not evaluated while `startsAt` violates `@NotNull`.
* A rule that reads a malformed `timeZone` waits until it is valid.

This avoids the follow-up errors that make forms noisy. `ValidatorFactory.builder.crossProperty(CrossPropertyMode.Always)` evaluates them anyway, as Jakarta would. Skipped constraints are listed in the result with their paths (`Violations.skipped`), so that nothing is silently unchecked, and a live form can clear a message whose constraint is now skipped (5.9).

**Rules must still handle absent and invalid values.** A dependency may be absent without any constraint, its constraints may belong to another group than the rule (5.7), and `Always` evaluates regardless. Skipping removes noise; it does not make a rule's inputs valid.

**Partial calls skip by the same rule [D].** `validateProperty`, `validateAffected` and `validateChanges` with `Affected` evaluate only some constraints. So that skipping does not depend on which call is made, they also evaluate the simple constraints of every dependency of each cross-property constraint they run. Those violations decide the skip and are reported only if their property is itself among the evaluated ones.

**Why there are no cycles.** The result of a constraint never feeds another constraint: level 2 reads level 1's *violations* only to skip, and level-2 constraints never look at each other. Dependencies therefore form a bipartite mapping from properties to the constraints that read them, never a chain. Consider `@GreaterThan("start")` on `end` together with `@LessThan("end")` on `start`, a "cycle" between `start` and `end`:

* both are evaluated in the same level;
* each reads the other's value, not its result;
* both report independently.

No order between them is needed and none is defined. A rule with a dependency on its own constrained property is allowed and pointless; the build check says so (V205, a warning).

**Order within a level** is the declaration order of properties as Reflection reports it, then the order of the constraints on each property **[D]**:

* a composed constraint's composing constraints first, in meta-annotation order, then its own validators;
* container element constraints after the container's own constraints.

The order affects only fail-fast (6.5) and the order of the result list, never the set of violations. Reflection reports properties by a fixed rule, the same on all four targets **[V]** (E-V20, A-V2):

* a case class in constructor order;
* members of a class body in declaration order;
* a class's own properties before inherited ones: `Article extends Entity` gives `title body id createdBy`.

Reflection does not yet document this rule, so RR-V4 stays open (9.2); until it does, the order of violations rests on observed behaviour.

### 5.7 Groups

A cross-property constraint has its own groups, like any constraint **[D]**:

* it is evaluated only when one of its groups is validated;
* its dependencies need not belong to the same groups, since it reads their values, not their constraints;
* the skipping rule of 5.6 considers only violations produced in the same pass (6.2): the requested plain groups together, or one group of a sequence.

So under `Basic` then `Expensive`, a `@GreaterThan("start", groups = Array(classOf[Expensive]))` on `end` is not skipped because of a `@NotNull` on `start` in `Basic`: had `Basic` failed, the sequence would have stopped before `Expensive` (4.5).

### 5.8 Cascading

**Cross-property constraints and cascading are independent [D].** A cross-property constraint reads the *values* of its dependencies. When a dependency is a cascaded object, the rule reads that object, and that object's own constraints are validated by the cascade. A rule on `addresses` that reports `addresses[1].zip` and `Address`'s own `@Size` on `zip` give two violations on the same path with different constraints. Both are reported, as in Jakarta, where a class-level and a property-level constraint can do the same.

**A dependency does not cascade.** Reading `in(home)` does not validate `home`; only `@Valid` on `home` does.

**Paths of skipped constraints are not mixed with cascades.** The skip of 5.6 looks only at the owner's own level-1 violations, not at the violations of cascaded objects. A rule on `addresses` is not skipped because `addresses[1].zip` failed **[D]**.

### 5.9 Re-validation when a dependency changes

The metadata of a class holds a *dependents index* **[D]**: for each property, the constraints that must run again when it changes. That is:

* the property's own constraints;
* every cross-property constraint that depends on it, through a name (form 1) or a `Dependency` (form 2).

`Validator.validateAffected(instance, changed: Set[String])` evaluates exactly these, with the two levels and the skipping rule of 5.6. It returns, for every constraint it evaluated, the constraint's new violations or its skip: the evaluated pairs are in `Violations.evaluated`, the skipped ones in `Violations.skipped` (7.1). AP0 verified that a change of `RequirementDraft.title` evaluates exactly `title`'s two constraints and the two rules that depend on it **[V]** (E-V21). The live validation of the Property integration (9.3) is built on it:

* a change of `startsAt` re-runs the constraints of `startsAt` and the `@GreaterThan("startsAt")` of `endsAt`;
* results are replaced per pair of path and constraint. `endsAt`'s `@NotNull`, which did not run, keeps its violation; the `@GreaterThan` gets its new result, and a skip clears its old violation.

A change *inside* a dependency's value does not trigger re-validation. For example, `address.country` changes while the dependency is `address`. The Property Framework reports that change on the nested object's property, not on the owner's. A cascade does not help, since it validates `Address`'s own constraints, not the owner's rule. In 1.0 the remedy is an explicit re-run, `live.revalidate(_.shipping)`, from a listener the application registers **[D]**. Nested dependencies (`dependency(_.address.country)`), with subscriptions of their own, are a candidate for later **[E]**. The documentation says so (R-V6).

---

## 6. The validation routine

### 6.1 Entry points

| Call | Validates | Cascades | Jakarta |
|---|---|---|---|
| `validate(obj, groups*)` | Every constraint of `obj`, then of the objects it reaches through `@Valid` | Yes | `validate` (BV 6.1.1) |
| `validateProperty(obj, _.p, groups*)` | The constraints of `p`, simple and cross-property; dependencies read from `obj` | No | `validateProperty` |
| `validateValue[T](_.p, value, groups*)` | The simple constraints of `p` against `value`, without an instance; cross-property constraints cannot run and are counted as skipped | No | `validateValue` |
| `validateChanges(obj, changes, scope, groups*)` | `obj` as if `changes`, a tree of `Change`s (below), were applied. `scope = Affected` covers the changed properties and their dependents (5.9); `scope = All` covers every constraint. Cascades follow the changed values. | Into changed values | — |
| `validateAffected(obj, changed, groups*)` | The constraints affected by a change to the named properties (5.9) | No | — |
| `validated(obj, groups*)` | `validate`, as `Either[Violations, T]` | Yes | — |

Notes on these entry points **[D]**:

* **Selector and string forms.** The `_.p` forms are checked by the selector macro (5.4, E-V3); each has a string form for frameworks that work by name.
* **`validateChanges` is new.** It is what the JSON mapper needs to validate before it writes (Prop. 13.3) with cross-property constraints included. `validateValue` cannot do that, and the mapper calls it today (2.5). The overlay is the snapshot of 5.4, whose principle E-V16 shows **[D]**. Changes form a tree, because the mapper merges nested objects in place (Prop. 13.3, 13.6):

  ```scala
  enum Change:
    case Set(value: Any)                          // a new value; a new object in it is validated whole if @Valid cascades
    case Merge(changes: Map[String, Change])      // merged into the object the property holds now
  ```

  An object that the JSON creates rather than merges is a `Set`. It has no target to overlay, so it is validated as itself with `validate`. Its owner's cross-property constraints read it through the overlay. A collection is validated as the result of its reconciliation (Prop. 13.5).

  A `Merge` into an `Option` property merges into the content of `Some`, so `Merge` sees through the `Option` as cascading does (6.3). A `Merge` into an absent value (`None` or null) has no target: it throws `IllegalArgumentException`, because the caller must send a `Set` there **[D]**. AP0 implements this (report §10.9).
* **`validateAffected`** serves live validation (9.3).

### 6.2 The routine

For one call, the validator runs the following **[D]**:

```text
validate(root, requested):
  plain     := the requested groups that are not sequences     // validated together, in one pass
  sequences := the requested sequences, each a list of groups  // (4.5)
  out := []
  if plain ≠ ∅ then visit(root, path = ⟨⟩, onPath = ∅, plain, out)
  for seq in sequences:
    for g in seq:
      step := []
      visit(root, ⟨⟩, ∅, {g}, step)                 // skips (constraint, path) pairs already evaluated in this call
      out ++= step
      if step ≠ ∅ then break                        // a sequence stops at its first failing group (BV 5.4.2)
  return out

visit(obj, path, onPath, groups, out):
  if obj ∈ onPath (by identity) then return      // the cycle rule of BV 5.7.1
  meta := metadata(classOf(unwrap(obj)))         // built once per class, cached (6.8)
  failed := ∅
  for p in meta.properties, c in p.simpleConstraints ∩ groups:           // level 1
    report(c, p, path, read(obj, p)) ; if it failed then failed += p
  for p in meta.properties, c in p.crossConstraints ∩ groups:            // level 2
    if mode = SkipOnDependencyViolation and c.dependencies ∩ failed ≠ ∅ then skipped += c
    else report(c, p, path, read(obj, p), snapshot(obj))
  for p in meta.properties where p is @Valid and traversal.isCascadable(obj, p):   // level 3
    for (subPath, value) in elements(read(obj, p)):                     // object, Option, Iterable, Map values
      visit(value, path ++ p ++ subPath, onPath + obj, groups, out)
```

Three rules complete the routine:

* Every constraint is evaluated at most once for each object on each navigation path (BV 5.7). Within one pass this holds by construction: `visit` goes through each property's constraints once per object and path, so the pass keeps no set. Only the steps of a group sequence keep the set of evaluated (constraint, path) pairs, because only there can one call reach a constraint twice **[D]**. AP0 kept the set for every call at first, and the set's `contains` and `add` took 23 % of the profile samples of a valid booking **[V]** (E-V22).
* An object reached on two different paths is validated on both, and its violations are reported with both paths (BV 5.7.1) **[D]**.
* `read` goes through Reflection's getter (`MemberProperty.get`) or, with the Property integration, through the logical property (9.3).

### 6.3 Cascading

`@Valid` on a property validates the property's value **[D]** (BV 5.1.3):

| Value | What is validated | Path nodes |
|---|---|---|
| A described object | The object | `home.zip` |
| `Option[T]` | The content, if present | `home.zip`: no node for the `Option` |
| `Iterable[T]` (Scala, `java.util.Collection`), `Array[T]` | Every element | `addresses[1].zip` |
| `Map[K, V]` (Scala, `java.util.Map`) | Every value | `byCode[DE].name` |
| The Property Framework's `ListProperty`, `SetProperty`, `MapProperty` | Through the logical value (9.3) | as above |
| null, `None` | Nothing | — |

* **The pattern is verified** for objects, `Option` and `List` **[V]** (E-V7). The rest is the same pattern over more container types. AP0's suite cascades over `List` and `Option`, and through a cyclic graph, with the same output on all four targets **[V]** (E-V17).
* **Cascading into a container cascades into its elements**, as `@Valid List<Address>` does in Jakarta. anjunar's 32 uses are of this kind **[V]** (E-V14).
* **`@Valid` on the container stays the form [D].** Hibernate 9.1 deprecates it: for anjunar's classes in AP0 it warns four times, *"HV000271: Using `@Valid` on a container (java.util.List) is deprecated"*, and asks for `List<@Valid Address>` **[V]** (E-V19). Here, `@Valid` on the container property is the form, because an annotation on a type argument needs RR-V2 (6.4). The migration keeps anjunar's `@Valid` as written (17.3).
* **Map keys** are cascaded only through `@EachKey(Array(new Valid()))` (6.4).
* **A cascade target must be described.** A value whose class Reflection does not describe is a `ValidationException` naming the class and the path. The build check reports the declared type as V201 where it can, for example for a `@Valid home: Address` whose `Address` is outside the discovery scope (RR-V1).

### 6.4 Container element constraints

Jakarta writes them on type arguments: `List<@NotBlank String>` (BV 5.5). In Scala that is `List[String @NotBlank]`. Reflection models such types only from phase 4 (`Type.Annotated`, Refl. 6.3). On revision 9 they are `Unsupported`, and the generator then reports the constructor not invocable (R101) and the property not updatable (R110) **[V]** (E-V4). Hydration by the JSON mapper and the ORM depends on both, so the syntax cannot be used before RR-V2 is met.

**Until then, and as the portable form afterwards [D]** (ADR-V06, Q-V3):

```scala
final case class Tagged(
    @Each(Array(new NotBlank(), new Size(max = 30))) tags: List[String],
    @EachKey(Array(new NotBlank())) @EachValue(Array(new Min(0))) quotas: Map[String, Int],
    @Each(Array(new Valid())) addresses: List[Address],        // the same as @Valid on a container
    @Each(Array(new Each(Array(new Positive())))) matrix: List[List[Int]]   // nested containers (A-V4)
)
```

* **`@Each(constraints)`** applies its constraints to every element of an `Iterable`, an `Array` or a Java `Collection`, and to the content of an `Option`. **`@EachKey`** and **`@EachValue`** do the same for a map's keys and values.
* **`@Each` on a map [D]** applies to its values, with the key in the path (`quotas[DE]`), as `@Valid` on a map does (6.3). It is the same as `@EachValue`; a map's keys are reached only through `@EachKey`. AP0's engine implements this **(src)**, but its suite does not test it (report §10.4); the conformance suite does (17.2).
* **The arguments are nested annotation instantiations**, which Reflection's argument subset allows (Refl. 8.6). They come with typed instances **[V]** (E-V6), and the probe reported the expected `tags[1]`, `tags[2]` and `labels<key>[ ]` violations (E-V7). Nested containers arrive as nested typed instances on all four targets **[V]** (E-V20, A-V4).
* **Paths [D]:**
  * an element by its index: `tags[1]`;
  * a map value by its key: `quotas[DE]`;
  * a map key by its key with a key marker: `quotas<key>[DE]`. This keeps a key's violation apart from its value's, as BV's `<map key>` node does.
* **After RR-V2,** `List[String @NotBlank]` is read into the same metadata as `@Each(Array(new NotBlank()))`. Both forms stay valid; the build check warns when one property uses both (V206).

### 6.5 Order and fail-fast

**The order is defined [D]** (G6). It is the order of the routine in 6.2:

1. sequence steps;
2. for one object, levels 1 to 3;
3. within a level, properties in declaration order, then constraints in declaration order (5.6);
4. container elements in iteration order. The source collection must iterate deterministically, as `List`, `Vector`, `LinkedHashMap` and `TreeMap` do; a `HashSet`'s order is the platform's.

Jakarta defines no order (BV 5.7), and Hibernate Validator says so for fail-fast (HV 12.2) **(doc)**.

**Fail-fast modes [D]**, set on the factory or per call:

| Mode | Behaviour | Use |
|---|---|---|
| `FailFast.Off` (default) | Every violation | Servers, APIs |
| `FailFast.FirstViolation` | Stops at the first violation of the whole call; deterministic by the order above | Cheap yes-or-no checks, guards |
| `FailFast.FirstPerProperty` | At most one violation per property path, the first in order; other properties go on | Forms: one message per field |

Notes:

* `FirstViolation` is HV's `failFast` (HV 12.2).
* `FirstPerProperty` resembles HV's incubating `failFastOnPropertyViolation` (HV 12.19), but that mode concerns class-level constraints. Here it is per property.
* The forms integration uses `FirstPerProperty` by default (9.3).

### 6.6 The constraint context

```scala
trait ConstraintContext:
  /** A message parameter for this constraint's message, available as {name} (8.2). */
  def parameter(name: String, value: Any): ConstraintContext
  /** A custom violation; the default violation of this evaluation is then not reported. */
  def violation(messageTemplate: String): ViolationBuilder
  /** A value registered on the factory under a key, such as the -time module's clock (10.3). */
  def extension[E](key: ExtensionKey[E]): E

trait ViolationBuilder:
  def atIndex(index: Int): ViolationBuilder        // appends [index]
  def atKey(key: Any): ViolationBuilder            // appends [key]
  def property(name: String): ViolationBuilder     // appends .name; never a sibling (5.5)
  def parameter(name: String, value: Any): ViolationBuilder
  def add(): Unit
```

* **It follows Jakarta's builder** (BV 3.4.1) and Hibernate's message parameters (HV 12.13.1), without:
  * expression variables, since there is no EL;
  * a dynamic payload, since there is no payload;
  * any way up the path.
* **Default and custom violations.** If a validator returns `false` and added no violation, the default violation with the constraint's `message` is reported. If it added any, only those are reported, which is Jakarta's `disableDefaultConstraintViolation()` without the call **[D]**.
* **Extensions** carry what a module's validators need from the factory without the core knowing its type. `-time` registers its `ClockProvider` under `ClockProvider.Key`, and its validators read it with `context.extension(ClockProvider.Key)`. The core has no `java.time` (10.3).
* **A key may have a default [D]** (phase V3). `ExtensionKey.withDefault(name)(default)` gives the value the factory supplies when none is registered. A key made with `ExtensionKey(name)` has none, and reading it unregistered throws `ValidationException`, as before. `-time`'s `ClockProvider.Key` defaults to the system clock and its `ClockProvider.ToleranceKey`, Hibernate's temporal validation tolerance, to zero, so a factory validates dates without either, as Hibernate's does **[V]** (E-V42).

### 6.7 Traversal, cycles and proxies

* **Cycles.** As in BV 5.7.1, an object already on the current navigation path is not visited again **[D]**:
  * the check is by identity (`eq`), as in the probe's code **(src)**; AP0's suite ran it on a cyclic graph, which is visited once per object and path on all four targets **[V]** (E-V17);
  * an object reached on two different paths is validated on each;
  * there is no depth limit. A `maxDepth` option is **[E]**, for graphs that are large but acyclic.
* **Traversal policy.** The SPI `TraversalPolicy` (BV 5.7.3, HV 9.2.2) answers `isReachable(owner, property)` before a property is read and `isCascadable(owner, property)` before a cascade **[D]**. The default allows everything. The ORM supplies a policy that stops at unloaded associations (9.6).
* **Proxies.** The SPI `Unwrapper` turns a proxy into the instance behind it before its class is looked up; the default is the identity **[D]**. anjunar unproxies Hibernate ORM proxies today **(src)**.
  * CDI's client proxies are generated at build time, and a client proxy always delegates to a separate target (CDI 7.2). CDI therefore supplies an `Unwrapper` that returns the target (XR-V2).
  * Validating a normal-scoped bean through its client proxy is unusual anyway: validation is for values, not services.

### 6.8 Metadata, caching and threads

Metadata is built per class at the first validation that reaches the class, and cached in the `ValidatorFactory` **[D]**. The metadata of a class consists of:

* its properties;
* their constraints with typed instances, chosen validators and prepared attributes (compiled patterns, parsed decimals);
* the dependents index (5.9).

Two more properties **[D]**:

* **The cache holds metadata only, never application objects**, and is bounded by the number of described classes.
* **Thread safety.** Metadata is immutable; validators are stateless; a `Validator` is immutable and safe to share between threads. On the JVM the cache is a concurrent map; on Scala.js the same code runs single-threaded.

`ValidatorFactory.preload(classes)` builds metadata eagerly, for a server that wants its declaration errors at start-up rather than at the first request. The build check does this at build time for every described class (13.1).

---

## 7. Results

### 7.1 The result model

```scala
package com.anjunar.scalaee.validation

final case class Violation(
    path: Path,                          // from the root object, structured (7.2)
    constraint: ConstraintDescriptor,    // the constraint: annotation instance, groups, attributes (12.3)
    messageTemplate: String,             // "{scalaee.validation.Size.message}"
    parameters: Map[String, Any],        // attributes and the validator's parameters (8.2)
    message: String,                     // interpolated in the call's locale (8.4)
    invalidValue: Any,                   // the value that failed; for a cross-property constraint, the constrained one
    rootClass: String,                   // Reflection's name of the root's class
    leaf: AnyRef                         // the object that owns the constrained property
)

final case class Skipped(path: Path, constraint: ConstraintDescriptor)   // a cross-property constraint not evaluated (5.6)
final case class Evaluated(path: Path, constraint: ConstraintDescriptor) // evaluated by a partial call, failing or not (5.9)

final case class Violations(all: Vector[Violation], skipped: Vector[Skipped], evaluated: Vector[Evaluated]):
  def isEmpty: Boolean
  def at(path: Path): Vector[Violation]
  def byProperty: Map[Path, Vector[Violation]]
  def orThrow(): Unit                    // throws ConstraintViolationException(this) unless empty
  def render(locale: LocaleTag, messages: MessageCatalog): Violations   // re-interpolates (8.6)
```

Design decisions **[D]** (ADR-V11):

* **A `Vector`, not a `Set`.** Jakarta returns a `Set` (BV 6.1). Here the order is defined (6.5) and a `Vector` keeps it. Equal violations cannot arise, because each constraint is evaluated once per path (6.2).
* **Template and parameters are kept with the message**, so a client in another locale can re-render the message (8.6).
* **`evaluated` is filled by the partial calls only**: `validateProperty`, `validateValue`, `validateChanges` and `validateAffected`. It lists every (path, constraint) pair the call evaluated, with or without a violation, so that live validation can replace stale violations pair by pair (5.9). `validate` and `validated` leave it empty: they evaluate everything, and recording it would cost every call. AP0 added this field, which 5.9 needs and draft 0.1 left out of the model (E-V21; report §10.1).
* **No executable parameters or return value**, because there is no method validation (BV 6.2).
* **`leaf` and `invalidValue` are references.** A `Violations` that is serialised for a client drops them (7.3).

### 7.2 Paths

```scala
enum PathNode:
  case Property(name: String)
  case Index(index: Int)
  case Key(key: Any)          // a map value's key
  case MapKey(key: Any)       // a map key itself (6.4)

final case class Path(nodes: Vector[PathNode]):
  def /(name: String): Path
  def render: String           // "addresses[1].zip", "quotas<key>[DE]": for people and logs
  def segments: Vector[Any]    // Vector("addresses", 1, "zip"): for JSON and for forms
```

* **A plain sequence, not Jakarta's node model.** `ElementKind` (BV 6.2) distinguishes executable nodes and bean nodes, which do not exist here **[D]**.
* **`segments`** is what anjunar builds by hand today (`["fields", 2, "key"]`) **(src)**, and what the forms of `scalajs-ui` consume (2.6).
* **Names.** A `PropertyNameProvider` (HV 12.18) maps property names to external names. The JSON mapper provides one that uses JSON names (9.5), as anjunar does with `@JsonbProperty` **[D]**. Its signature, as AP0 used it (E-V17):

  ```scala
  trait PropertyNameProvider:
    def name(owner: ClassDescriptor[?], property: String): String   // the name in paths
  object PropertyNameProvider:
    val Identity: PropertyNameProvider                                // the default: the property's own name
  ```

**Canonical paths (1.1, Q-V21) [D].** Beside its `Path`, every violation the engine reports carries Scala EE Property's canonical path, the key the family's other members use for the same property: the ORM's queries and fetch plans, a policy's rules (Prop. 23). Added without a break; `Path` stays as 1.0 has it, and keeps the positions.

```scala
final case class Violation(path: Path, …):          // the fields of 1.0, unchanged
  def propertyPath: Option[PropertyPath[?, ?]]       // the canonical path; None for one built by hand or by copy
  def withPropertyPath(p: PropertyPath[?, ?]): Violation

final case class Violations(…):
  def at(path: PropertyPath[?, ?]): Vector[Violation] // at every index and key

violations.at(PropertyPath[Order](_.lines.each.quantity))   // lines[0].quantity, lines[3].quantity, …
```

* **Steps.** A property is `Member` with the member's own name, whatever name a `PropertyNameProvider` gives the node of `path`. An index is `Element`, a map value's key `Value`, a map key `Key`, so `quotas<key>[DE]` is `quotas{key}` and `quotas[DE]` is `quotas{value}`. An `Option`, and a scalar holder of the Property Framework, add no step, as `.get` adds none in a selector (Prop. 23.3): `home.street` is `_.home.get.street`. A custom violation's nodes (5.5) map the same way, a `property(name)` to `Member(name)`.
* **The root** is the validated object's class as Reflection describes it (`ClassDescriptor.tpe`, the class applied to its own type parameters), after the `Unwrapper`; for `validateValue[T]`, the `TypeToken[T]` of the call. A path written as `PropertyPath[T](…)` for a class without type parameters is equal to it.
* **Instance-free, as Property defines it.** A canonical path has no positions (Prop. 23.2, point 5); a violation's positions stay in `path`. Two violations of `lines[0].quantity` and `lines[3].quantity` have one canonical path.
* **Not part of equality.** `Violation` is a case class of 1.0, and a new field would break its constructor, `copy` and pattern; so the canonical path is held beside the fields, outside `equals`, and `copy` returns a violation without it. `withPropertyPath` gives it again: `Violations.render` (8.6) and live validation (9.3), which moves the violations of a cascaded object under its prefix, keep it so.
* **Cost.** One array of steps and one path per reported violation, built when the violation is; nothing per evaluation. Each path node under construction holds its step, a shared object for an index, a key or a value, and a member's step made once per class plan. On Scala.js the forms bundle grows by 2,028 B gzipped (14,308 B after `fullLinkJS`), the path classes of `scala-ee-property-path` included **[V]** (E-V51).

### 7.3 JSON form and exceptions

The JSON form of a violation **[D]**:

```json
{ "path": ["fields", 2, "key"], "message": "Feld ungültig oder doppelt", "template": "{com.anjunar.stack.validation.gallery-fields}",
  "constraint": "com.anjunar.scalaee.validation.constraints.Satisfies", "parameters": {} }
```

* It is produced by the JSON mapper, not by the core, which knows no JSON.
* Parameters whose values are not JSON scalars are rendered as strings.
* The invalid value is omitted by default, since it may be a password.

Exceptions (BV 10), without Jakarta's names where they do not fit **[D]**:

| Exception | Meaning |
|---|---|
| `ConstraintViolationException(violations)` | Thrown by `orThrow()` |
| `ConstraintDefinitionException` | A constraint class is malformed (4.1) |
| `ConstraintDeclarationException` | A constraint is declared where it cannot apply (4.2, 5.2) |
| `GroupDefinitionException` | A cyclic sequence |
| `ValidationException` | The base, and an undescribed cascade target (6.3) |

The build check turns all but the first into build errors (13.6).

---

## 8. Messages

### 8.1 Templates without EL

A message template is a string with two kinds of placeholder **[D]** (ADR-V07):

* **`{key}`**, resolved in the message catalogs: `{scalaee.validation.Size.message}`, `{com.anjunar.stack.validation.time-zone}`;
* **`{name}`**, resolved to a constraint attribute or a validator parameter: `{min}`, `{max}`, `{propertyLabel}`.

`\{`, `\}` and `\\` escape. `$` has no meaning.

**No Expression Language [D].** Hibernate Validator interpolates `${…}` with Jakarta EL and warns that a template containing user input can then execute code (HV 12.9). It disables EL in custom violations by default for that reason **(doc)**. Further reasons:

* EL has no Scala.js or native-image story here.
* anjunar already runs without EL (`ParameterMessageInterpolator`) **[V]** (E-V14, (src)).
* The cases EL served (`${validatedValue}`, a formatted number, a conditional plural) are covered by validator parameters and by the catalog's text.

### 8.2 Interpolation

The algorithm follows BV 6.3.1.1 with EL removed **[D]**:

1. **Catalog keys.** Every `{key}` found in the user's catalogs is replaced, repeatedly, until no replacement happens or a depth of 10 is reached; the depth guards against cycles. Then the built-in catalog is consulted once.
2. **Parameters.** Each remaining `{name}` is looked up in this order:
   1. the parameters the validator added (6.6);
   2. the constraint's attributes;
   3. the standard parameters `property`, `propertyLabel` and `propertyValue` of cross-property built-ins (8.5).

   An unknown name stays as it is. A parameter whose value is a `MessageFragment(template)` **[D]** (phase V3) is interpolated in place: steps 1 and 2 over its template, in the message's locale, never inside itself, 10 deep at most. `-time` writes a duration's bound so, as `{days} {scalaee.validation.time.days} …`, and its units are translated with the message, where Hibernate needs EL **[V]** (E-V42). A fragment is built by a validator, never from a validated value.
3. **Escapes** are resolved last.

Interpolation is a pure function of template, parameters, locale and catalogs. `Violations.render` runs it again for another locale.

**Caching is allowed [D].** A factory's catalogs are immutable once it is built, so an implementation may cache each locale's fallback chain and each (locale, template) resolution of step 1, bounded in size; parameters are substituted per violation. AP0 does so: before, the lookup and the chain took half of the time of an invalid booking **[V]** (E-V22).

### 8.3 Catalogs on every platform

```scala
trait MessageCatalog:
  def message(key: String, locale: LocaleTag): Option[String]
```

**The facts that decide the design [V]:**

* On Scala.js, `java.util.ResourceBundle` does not link, nor do `Locale`, `MessageFormat` and the locale-sensitive `java.text` formats (E-V12).
* A native image needs its resources registered (Refl. 13.2).
* anjunar keeps its messages in `ValidationMessages_de.properties` and `_en.properties` **(src)**.
* The forms of `scalajs-ui` keep a separate German catalog in Scala **(src)**.

**The design [D]** (ADR-V07, Q-V7):

* **Generated catalogs.** The sbt plugin reads `ValidationMessages*.properties` (UTF-8) from a module's resources and generates a Scala object per bundle: `object ValidationMessages extends MessageCatalog`, holding one map per locale. It is compiled for every platform. A module shared between server and browser therefore gives both the same messages, and a native image needs no resource configuration.
* **Explicit registration.** The catalog is registered with the factory: `ValidatorFactory.builder.messages(app.ValidationMessages)`. Nothing is found by name at run time.
* **A JVM convenience.** `PropertiesCatalog.load(classLoader, "ValidationMessages")` reads the same files at run time through `getResourceAsStream` and `java.util.Properties`, without `ResourceBundle`. It is for JVM projects that do not use the plugin.
* **The built-in catalog** carries the default messages of the built-in constraints. They are ported from Hibernate Validator's translations (2.1) **[D]**, with German and English reviewed in phase V1.
* **Missing keys.** A key that is missing for the default locale is reported by the build check (V207, a warning). At run time it stays in the message as `{key}`, visibly.

**As built in phase V2 [V]** (E-V37, E-V40):

* **The generator** is one source file, compiled into the plugin and into this repository's metabuild, so the built-in catalog and an application's come from the same code. It reads `validationMessagesDirectories` (the module's resource directories by default), the first directory winning per file name, and writes `validationMessagesPackage.ValidationMessages` (the package derived from `organization` and `name` unless set). The object carries `@unreflected`, so Reflection leaves it out with an info (R122).
* **A resource names the object**, `META-INF/com/anjunar/scalaee/validation/catalog`. The build check reads it to find the catalogs of a module and of its dependencies for V207; nothing reads it at run time.
* **`PropertiesCatalog`** answers for the locales that have a file and falls back along the locale's parents to the root bundle, as the generated object does. In the scripted test `catalog` both give the same messages for `de`, `en` and `fr`, and an application's message replaces a built-in one.

### 8.4 Locales

* **`LocaleTag`** is an opaque type over a BCP 47 string (`"de-CH"`), because `java.util.Locale` does not link on Scala.js **[V]** (E-V12) **[D]**.
* **Bounds** **[V]** (1.0.1 and 1.1, E-V53). A request may name any text as its locale. The caches of 8.2 hold at most 256 locales and then start anew, and a tag of more than 100 characters has no parents, so it falls back to the default locale.
* **Fallback.** A message is looked up for `de-CH`, then `de`, then the factory's default locale, then the root (`ValidationMessages.properties`). This is `ResourceBundle`'s chain, without its system-locale step, which would make results depend on the machine **[D]**.
* **Choosing the locale.** The locale of a call comes from:
  1. an explicit argument (`validator.withLocale(tag)`); else
  2. the factory's `LocaleResolver` SPI, which the CDI module backs with a request-scoped bean (9.4). That is how anjunar picks the request's language today **(src)**; else
  3. the default.

### 8.5 Messages of cross-property constraints

The built-ins of 5.2 add three parameters **[D]**:

* `{property}`, the name of the other property;
* `{propertyLabel}`, its label from the catalog key `<fully qualified class>.<property>`, falling back to the name;
* `{propertyValue}`, its formatted value.

```properties
# ValidationMessages.properties (built-in defaults)
scalaee.validation.GreaterThan.message=must be greater than {propertyLabel}
scalaee.validation.RequiredWhen.message=is required when {propertyLabel} is {propertyValue}
# ValidationMessages_de.properties (application)
com.anjunar.stack.schedule.ScheduleEvent.startsAt=Beginn
scalaee.validation.GreaterThan.message=muss nach {propertyLabel} liegen
```

A rule object adds its own parameters through the context: `context.parameter("limit", 8000)`. Its message is `@Satisfies(rule, message = "{…}")` or the template of a custom violation.

**Formatting [D].** The core formats values without `java.text`, because `java.text` does not link on Scala.js **[V]** (E-V12):

* integers by their decimal form;
  an `Int` prints its digits on every platform: on Scala.js an `Int` is a number that `Float` and `Double` match too, so the default formatter tests it first (Scala EE UI's XR-UI8, 2026-12-07). The one place where the platforms differ is the reverse: a whole `Float` in `Int`'s range that is not an exact `Float` decimal prints its digits on Scala.js and its shortest `Float` decimal on the JVM (`2147483520f`: "2147483520" against "2147483500");
* decimals with `.`;
* collections joined by `", "`.

A `ValueFormatter` SPI lets an application format by locale, for example German decimal commas. The default formatter writes `java.time` values in ISO form by their `toString`, on every platform, so `-time` brings no formatter of its own (11.1, 12.4). This is the one documented difference between platforms in messages (G4): a JVM application may plug in `java.text`, a browser `Intl` through Scala.js.

### 8.6 Messages on the client

* **Re-rendering on the client.** A `Violation` keeps its template and parameters (7.1). A browser that received a violation from the server can therefore re-render it in the user's locale with the shared catalog (8.3), instead of showing the server's text.
* **Forms** show the browser's own messages for constraints they evaluate themselves, and the server's for those only the server knows, both in the same language and wording (10.5).

---

## 9. Integration

### 9.1 Dependency directions

```text
                              scala-library
                                   ▲
          scala-ee-reflection-api ◀┴──────────────────────────────┐
                 ▲                                                 │
                 │                                                 │
         scala-ee-validation (core) ◀── -time, -extras             │
          ▲    ▲         ▲      ▲                                  │
          │    │         │      └── scala-ee-validation-check ── sbt-scala-ee-validation ──▶ sbt-scala-ee-reflection
          │    │         │
          │    │   scala-ee-validation-property ──▶ scala-ee-property-resolution ──▶ scala-ee-property
          │    │                 ▲
          │    │          scalajs-ui forms
          │    │
          │  scala-ee-validation-cdi ──▶ scala-ee-cdi-api
          │
     JSON mapper, ORM (future)
```

The rules **[D]** (ADR-V08):

* **The core depends on `scala-ee-reflection-api` only,** for described classes, annotations and property access. The binding to `scala-ee-reflection-runtime` comes from Reflection's plugin, as for every user of Reflection (Refl. ADR-020).
* **Integrations depend on the core.**
  * The core never depends on an integration, nor on the Property Framework, CDI, the JSON mapper or the ORM.
  * The core defines SPIs that integrations implement: `ValueAccess`, `LocaleResolver`, `TraversalPolicy`, `Unwrapper`, `PropertyNameProvider`, `ConstraintValidatorFactory`.
* **Consumers depend on validation, never the reverse.**
  * The JSON mapper and the ORM read validation's metadata (`constraintsOf[T]`, 12.3) and call its validator.
  * Validation knows neither JSON nor persistence, so the JSON Schema mapping lives in the mapper (9.5).
* **This places validation where the Property Framework expects it:** among the consumers of `scala-ee-property-resolution`, through `-property` (Prop. 3.2).
* **No cycle.** The graph is a strict layering, checked by each module's declared dependencies. The core's sources are also scanned for the packages `com.anjunar.scalaee.property`, `com.anjunar.scalaee.cdi` and `java.lang.reflect` (17.2).
* **One exception, since 1.1 (Q-V21):** the core depends on `scala-ee-property-path`, Property's artifact of canonical paths, which itself needs `scala-ee-reflection-api` only (Prop. Q-P56); the scan exempts its package `com.anjunar.scalaee.property.path`. The rest of the Property Framework, its holders and its resolution engine, stays out of the core.

### 9.2 Scala EE Reflection

**What validation uses.** All of it is public API, verified in E-V1 to E-V7 **[V]**:

* `Reflection.ofInstance` and `ClassDescriptor.properties`, for the properties;
* `AnnotatedElement.annotations`, for effective annotations with their sites and inheritance;
* `annotation[A]` and `Annotation.instance`, for typed instances;
* `metaAnnotations`, for composition;
* `MemberProperty.get`, to read a value;
* `isReadable`, to reject unreadable properties;
* `property(name)`, to resolve names;
* the constructor dispatch of `@reflect` constraint classes, for `@OverridesAttribute` and class validators (Refl. 10.1).

AP0's engine uses these, and besides them only the class registry (`Reflection.registry.forClass`), `Reflection.of[T]` for `validateValue`, and Reflection's invocability check **(src)**; it ran the same on all four targets **[V]** (E-V17).

**Requirements on Reflection.**

| Id | Requirement | Why | Today | Proposed |
|---|---|---|---|---|
| RR-V1 | In `reflectionScope := Annotated`, a class is a root also when one of its members, or a constructor parameter, carries an annotation whose class carries `@reflect` | A class with only property constraints is not described in that scope, so it cannot be validated **[V]** (E-V10). A class extending a `@reflect` trait is not described either (E-V10). | Roots are classes that carry `@reflect`, or an annotation whose class carries `@reflect`, on the class itself or inherited from a base class; annotations on members do not count (Refl. 9.1). Why a class extending a `@reflect` trait is not a root is for Reflection to explain. `reflectionInclude` admits a class but does not make it a root, so an include list cannot stand in **[V]** (E-V36). Reflection's draft revision 14 makes the classes that inherit `@reflect` from a base class or trait roots; member annotations stay out. | **Requested** in phase V2, with the include list's result and a test in Reflection's terms (`docs/v2/rr-v1.md`). Until it lands, the build check reports each such class as V201 (13.3, Q-V19). **Met** in Reflection 1.1.0 |
| RR-V2 | `Type.Annotated` for annotated type arguments, with a renderer, so that `List[String @NotBlank]` neither makes the constructor not invocable (R101) nor the property not updatable (R110) | Jakarta's container element syntax **[V]** (E-V4) | Revision 9: not produced before Reflection's phase 4 (Refl. 6.3). **The model is met on revision 13:** an annotated type argument is `Type.Annotated`, on the JVM and on Node.js, with structural `AnnotationData` that names only the arguments written, not the defaults **[V]** (E-V29). **The renderer is not:** the generator still reports R101 and R110, now as *"outside the renderable subset"* (E-V29) | Ask Reflection to render `T @A` as `T` in generated signatures, so that R101 and R110 go away. A typed instance can then be built from `AnnotationData` with the defaults of the annotation class's constructor dispatch, as for `@OverridesAttribute` (4.3); phase V6 decides (17.1). `@Each` until then (ADR-V06) |
| RR-V3 | Annotations on the constructor parameters of annotation classes, through `ClassDescriptor.constructors` | `@OverridesAttribute` (4.3) | **Met** on the snapshot AP0 used and on revision 13, on all four targets **[V]** (E-V20, A-V3, E-V28) | None; the conformance suite keeps the check (17.2) |
| RR-V4 | `properties` in declaration order, inherited members after or before the class's own by a documented rule | Deterministic evaluation and fail-fast (6.5) | A fixed rule observed on all four targets: a case class in constructor order, body members in declaration order, own properties before inherited ones **[V]** (E-V20, A-V2), unchanged on revision 13 (E-V28). Reflection does not document it: revision 13 promises declaration order only for the generator's output (Refl. rev. 13, 12.3) | Document this rule in Reflection |
| RR-V5 | Static conformance of a declared `Type` to a validator's value class | Static validator selection over generic types (4.2, V104) | Phase 4 (Refl. 6.8). Revision 13 says that phase 4 built the algebra, which `typed[W]` does not use yet (Refl. rev. 13, 16.6) **(doc)**; not verified by AP0 | Until then, the build check selects by class name and the run time by `isInstance` |
| RR-V6 | Published artifacts record the git revision they were built from, in the manifest or in `PluginInfo` | AP0 could not tell which revision its snapshot `0.1.0-SNAPSHOT` came from; its publish time predates the revision this draft builds on **[V]** (E-V26) | Not recorded, on revision 13 either: the manifests and the plugin's `PluginInfo` carry only `0.1.0-SNAPSHOT` **[V]** (E-V27) | Ask Reflection; until then, record the publish time and the checksums of the artifacts with every run (R-V12, E-V27) |
| RR-V7 | On Scala.js, a described class's metadata is linked only where the program reaches the class (per-class reach), not through a module index that reaches every described class | The size budget of Q-V15: with it, a form that uses two built-ins links two built-ins' metadata and validators, +71,874 B gzipped instead of +97,721 B **[V]** (E-V34) | Every described class of a module is linked: the generated module index constructs each class's metadata by number (10.3) **[V]** (E-V24, E-V34) | Ask Reflection, as decided with Q-V16 on 2026-12-04. ADR-V04 needs no change: the validators follow their constraint class's metadata |
| RR-V8 | A class's first `runtimeClass`, `properties` and effective `annotations`, cold on the JVM, cost a small part of A-V8's 5 ms per class | A-V8: `Booking`'s cold metadata takes medians of 8.7 to 11.0 ms. After V1 rebuilt its own cold path, 91 % of the build's execution samples are in Reflection: the first load of a descriptor's state, `SpecCodec.decodeClass`, the assembly of inherited members and of effective annotations. A quarter of the samples is Reflection linking its own lambda call sites **[V]** (E-V35) | Each class a validator reads is decoded on first use; the core cannot avoid reading the classes a class cascades to and the constraint classes it uses **(src)** | Ask Reflection, as decided with Q-V18 on 2026-12-04. V1's own cold path, rebuilt without closures, took about a quarter off `Booking`'s cold build and off the first class's (E-V35) |

**Reflection's answer (2026-12-05) (doc).** Reflection 1.0.0 is released, frozen with ABI 4 (tag `v1.0.0`, `12364f9`; not yet on Maven Central); Validation builds on its 1.0.0-SNAPSHOT since draft 0.12, with its code unchanged (E-V45). None of RR-V1 to RR-V8 needs an API or ABI break, and none is rejected. Reflection's session proposes to its owner: RR-V4 (the order documented and pinned by a test) and RR-V6 (the revision in the manifest) for 1.0.1; RR-V1, RR-V2 and RR-V8 for 1.1.0; a design spike for RR-V7, only within ABI 4. RR-V5 exists in 1.0: `Property.typed[W]`, `Type.conformsTo` and `<:<` (Refl. `docs/guide/api-1.0.md`). For a cold start Reflection documents JDK 25's AOT cache, which covers the linking of lambda call sites, and asks for `Booking`'s numbers on 1.0 with and without it. The column "Today" describes revision 13. On 1.0 the scripted tests report `V201` (RR-V1) and `R101` and `R110` (RR-V2) as there; `Booking`'s cold build takes as long as there and `GroupTerms`' 1.2 to 1.7 ms longer, and with the AOT cache `Booking`'s takes 6.7 to 7.0 ms (RR-V8; E-V45, E-V47; `docs/siblings/2026-12-05.md`, section 1).

**The run-time dependency on Scala.js is fixed.** The snapshot AP0 used added `scala-ee-reflection-runtime` as `% Runtime`, which the Scala.js linker does not link: a program using only Reflection failed at start with *"No … ReflectionProvider found"* **[V]** (E-V26). Reflection's `bf85d4b` ("Scala.js core, milestone 2") puts the runtime on the compile class path on Scala.js and Scala Native, and revision 10 documents it (Refl. rev. 13, 12.2; decision P3 of its Scala.js core) **(doc)**. The re-run verified it on revision 13: the runtime is on a Scala.js project's compile class path, and AP0's workaround changes nothing there **[V]** (E-V27). No requirement remains.

**Cost.** Validation adds no generated code of its own. It needs the classes it validates to be described, which costs 12.0 KB of native executable per class on Reflection's synthetic module and 26.3 KB on its realistic one (Refl. ADR-018), and about 4.5 to 4.6 KB of raw Scala.js output (Refl. 13.7; the Scala.js core report) **(doc)**. That cost is paid by every framework in the family that reads the same classes, not by validation alone. Validation's own cost, its core and built-ins, AP0 measured (10.2, 10.3).

### 9.3 The Property Framework

`scala-ee-validation-property` connects the two frameworks **[D]** (ADR-V08, Q-V12).

**Logical values.** It installs a `ValueAccess` that reads a property through the Property Framework's logical model, so that constraints see values, not holders:

* the model is resolved with `PropertyResolver` (Prop. 12.4);
* `LogicalProperty.annotations` carries the member's effective annotations (Prop. 12.9);
* `LogicalProperty.get` reads the value: a constraint on `val name: Property[String]` sees the `String`;
* a `ListOf` property is validated as a list, and `@Size` and `@Each` see its elements.

The Property Framework decided this division of labour **[D]** (Prop. 12.9).

**Live validation.** For forms:

```scala
import com.anjunar.scalaee.validation.property.LiveValidation

final class BookingForm:
  val start: Property[LocalDate] = Property(LocalDate.now)
  @GreaterThan("start", orEqual = true) val end: Property[LocalDate] = Property(LocalDate.now)
  @NotBlank @Size(max = 80) val title: Property[String] = Property("")

val form = BookingForm()
val live = LiveValidation(form, validator)                 // FailFast.FirstPerProperty by default (6.5)
live.violations(_.end)       // ReadOnlyListProperty[Violation]: this field's violations
live.messages(_.title)       // ReadOnlyListProperty[String]: what a control shows
live.isValid                 // ReadOnlyProperty[Boolean]
form.start.set(LocalDate.of(2027, 1, 10))  // re-runs the constraints of start and @GreaterThan on end, nothing else
live.close()                 // ends every subscription
```

How it works **[D]**:

* **Subscriptions.** `LiveValidation` subscribes `onChange` on each logical property's instance (Prop. 10.1).
* **What a change re-runs.** It calls `validateAffected` with the changed names (5.9), and replaces the violations of the affected properties only.
* **What a change publishes.** Only the fields it can change: at the target the changed property and those with a cross-property constraint that reads it, below a cascade the property the object hangs under. `isValid` is kept by a walk that allocates nothing, and the list of every violation only from the first call of `violations` on, so a form that shows its fields' violations pays per change for one property and not for the form (Scala EE UI's XR-UI8: in a form of 50 fields a keystroke spent 79 % in publishing every field; 2026-12-07). `FailFast.FirstViolation` still publishes every field, since one violation of all decides them.
* **Batches.** No listener runs inside a batch; when it ends, each changed observable is delivered on its own (Prop. 11.2). `LiveValidation` therefore re-validates once per changed property. After the last delivery the result equals one combined run, because each run replaces results per path and constraint (5.9).
* **Elements.** It attaches to the elements of `@Valid` collection properties as they are added, and detaches from removed ones.
* **What stays in the forms.** Dirty gating (show a field's messages only once it was edited) and server messages remain a control's concern (10.5).

**What it does not do.**

* **Plain members are not observed.** A `var` that is not a property holder fires no event. A form re-validates it only by an explicit `live.revalidate()`.
* **Changes inside a dependency's value** are not observed, as stated in 5.9.

That live validation stays glitch-free under the Property Framework's queued delivery is assumed **[A]** (A-V7), and phase V4 verifies it.

**Property's answer (2026-12-05) (doc).** The resolution engine exists since Property's phase 3. Property moved to Reflection 1.0.0-SNAPSHOT the same day and published `scala-ee-property`, `scala-ee-property-path` and `scala-ee-property-resolution` 0.1.0-SNAPSHOT for the JVM and Scala.js to the local Ivy repository; Scala Native is linked and run there, not published. Its precisions correct this section's sketch when V4 starts:

* `get` exists on plain and scalar properties only; a collection's holder comes from `instance(target)`, and its `snapshot` is read;
* `onChange` is on the holder, not on `LogicalProperty`;
* only a `val`, `lazy val`, `var` or Java field gives a stable holder (Prop. 12.3, 12.4), so `LiveValidation` must detect and report the others, and a `var` whose holder the application replaces;
* every source of a batch is stored before the first listener runs, and a listener's write is queued, not nested (Prop. 8.2 to 8.4, 11.2 to 11.4).

Property suggests cross-property rules as `computed` values, evaluated at most once per drain with the corrected state; V4 weighs that against A-V7 (`docs/siblings/2026-12-05.md`, section 2).

**As V4 built it (2026-12-05) [D].** With Property's precisions applied, and the cross-property rules kept as the core evaluates them: re-running them per changed property already gives one combined run's result after a batch, which the suite verifies.

* **Values.** `PropertyValueAccess` reads a scalar holder's value, a list's `snapshot`, a set's `snapshot` (a `Vector` in insertion order, so that element paths are stable) and a map's `snapshot`, and a plain member as `ValueAccess.Default` does. It reads the holder from the member itself, so that an absent holder is `null`, not an error. `LiveValidation` refuses a validator whose factory has another `ValueAccess`.
* **Subscriptions.** `onInvalidate` on each stable holder of a property that has constraints or that a cross-property constraint reads, on the target and on every object `@Valid` reaches. `unobserved` lists the plain `var`s and the unstable holders among them.
* **What a change re-runs.** `validateAffected` with the changed name on the object that holds it. The changed property's result is replaced whole; of each dependent property, only the constraints that read the changed one. A cascading property's change detaches its children and attaches to what it reaches now, with fresh paths.
* **Fail-fast.** The results are kept without fail-fast, and the mode is applied when they are published, as the engine applies it in one walk: the first violation per path, or the first of all. Partial results kept with fail-fast would go stale.
* **The order** is that of 6.5 per object: simple constraints, cross-property ones, then cascades.
* **Group sequences** are passed per change, so a field stops at its own first failing group; this is the one result that can differ from one `validate` call.
* **To the core** V4 adds one thing: `ValidatorImpl` exposes its engine to the package, for the metadata, the traversal policy and the unwrapper.

**Holders in the build check and in rules (2026-12-08, A-V2) [D].** The stack audit (its F-AS7) found that a class of holders, as an ORM entity declares them, failed its build: the build check compared `@NotBlank` on a `Property[String]`, `@Size` on a `ListProperty[String]` and `@Valid` on a `ListProperty[Address]` with the holder classes (V104, V201), and V106 compared a `@Satisfies` rule on `LocalDate` with the holder class, at build time and at run time. A rule's `dependency(_.start)` on a `Property[LocalDate]` was typed as the holder while the rule was handed the value. Fixed in 1.0.0, before its publication, at the owner's word:

* **The build check** reads a member declared with one of Property's holder types as `PropertyValueAccess` reads it, when the module has `scala-ee-validation-property` on its class path: a `Property[T]` or `ReadOnlyProperty[T]` as `T`, a list or set property as a `Vector` of its elements, a map property as a `VectorMap`. It recognises the holders as Property's resolution engine does, by the declared type from its closed table (Prop. 12.3).
* **V106** compares a rule's value type with what the factory's `ValueAccess` reads the property as: `ValueAccess.valueClass`, by default the member's class. `PropertyValueAccess` answers with the holder's value class where it can name it without loading classes by name (primitives, `String`, the Java boxes, described classes; `Vector` and `VectorMap` for collections), else `None`, and each value's class is checked when the rule runs (V106 then too). The build check answers with the class it loads.
* **A rule's dependencies** are typed as the rule is handed them: `dependency` is a transparent inline macro that reads a holder type as `PropertyValueAccess` does, so `dependency(_.start)` on a `Property[LocalDate]` is a `Dependency[Booking, LocalDate]`. A rule on holders is validated through `PropertyValueAccess`; through `ValueAccess.Default` V106 reports the holder.
* **Verified** by V4's suite (the rules on holders, live and in one call, V106 on a holder's value and without `PropertyValueAccess`, on the JVM and Node.js) and the plugin's scripted test `holders` (the audit's class passes the check, its program finds the expected violations, a mismatched rule is V106 at build time).

### 9.4 Scala EE CDI

`scala-ee-validation-cdi` follows BV 11.3 with CDI's own means **[D]** (XR-V2):

* **Injectable beans.** A portable extension (CDI 10.1) adds synthetic beans:
  * `ValidatorFactory`, `@ApplicationScoped`, built from the beans below;
  * `Validator`, `@ApplicationScoped`, immutable and thread-safe (6.8).

  Both are qualified `@Default` (BV 11.3.1). In CDI, two `@Default` beans of one type would make injection ambiguous. So the extension observes `ProcessBean` and adds a synthetic bean only when the application declares no bean of that type itself, for example an `@ApplicationScoped` producer like anjunar's (2.4).
* **Managed validators.** A class named in `validatedByClass` that is a bean is obtained from CDI as a `@Dependent` instance through `Instance`, injected and with its `@PostConstruct` run. It is kept for the factory's lifetime and destroyed with it (BV 11.3.2) **[D]**. Jakarta does not cache managed validators (BV 3.5); here they are cached because they must be stateless anyway (4.2). A validator must not use an `EntityManager`, as BV 11.3.2 already says.
* **Factory SPIs as beans.** A bean implementing `LocaleResolver`, `TraversalPolicy`, `Unwrapper` or `MessageCatalog` is picked up by the factory; a `ClockProvider` is set on the builder, since `-cdi` does not depend on `-time`: anjunar's request-scoped locale (8.4) becomes a `@RequestScoped LocaleResolver` bean.
* **No interceptor.** There is no method validation (3.4), so the interceptor of BV 11.3.3 at priority 4800 does not exist **[D]**.
* **Build time.** The extension contributes nothing to Reflection's build-time proxy shapes: validation creates no proxies. The validator classes are described like any bean.

**CDI's answer (2026-12-05) (doc).** All of the above exists in CDI 1.0.0-SNAPSHOT (phase C2 done, C6 built), under two conditions. First, a normal-scoped synthetic bean needs a client proxy, which Reflection generates at build time only: `-cdi` registers the proxy shapes of `ValidatorFactory` and `Validator` (`cdiProxyShapes` or `reflectionProxyShapes`), contrary to the bullet "Build time", which V5 corrects; `@Singleton` would need none. Second, the artifacts in `~/.ivy2/local` are an intermediate state of CDI's phase C6 without its test kit; CDI recommends publishing again from its `master`. Extensions are found as `registry.subtypesOf[Extension]`, not through `ServiceLoader`. They run in `cdiValidate`, which creates no instance, so managed validators are obtained lazily at run time. A `@RequestScoped` bean needs an active request context when called. The test kit starts a container per test without bootstrap code but does not inject the test's fields (`docs/siblings/2026-12-05.md`, section 3).

**As V5 built it (2026-12-05) [D].**

* **The extension** is `ValidationExtension`, a class with `@reflect`. It observes `ProcessBean` for an application's own `@Default` bean of either type, and adds the synthetic beans in `AfterBeanDiscovery` with `produceWith`, so that nothing is created in `cdiValidate`. The factory is closed by `destroyWith`.
* **Proxies.** The two beans stay `@ApplicationScoped`. Reflection can generate a proxy only for a described trait, so `Validator` and `ValidatorFactory` carry `@reflect` in the core, and `-cdi` registers their shapes with `reflectionProxyShapes`. This corrects "Build time" above, as CDI's answer said.
* **The SPIs as beans**: `LocaleResolver`, `TraversalPolicy`, `Unwrapper`, `PropertyNameProvider`, `ValueFormatter` and `ConstraintValidatorFactory` when one bean resolves, every `MessageCatalog`; since 1.1 also `ValueAccess` (below). What has no bean type of its own, such as `-time`'s `ClockProvider`, is set by a `ValidatorFactoryCustomizer` bean, which receives the builder last.
* **Live validation with CDI (1.1, A-V3 of the Anjunar stack plan) [V]** (V5's suite, checks `live/*`, JVM and Node.js). An application whose models hold Property's holders declares `PropertyValueAccess.default` as a `ValueAccess` bean (`@Produces def access: ValueAccess = PropertyValueAccess.default` in a `@Singleton` object), with no customizer. It must not be normal-scoped: its client proxy is not a `PropertyValueAccess`, which `LiveValidation` needs, and `-cdi` registers no proxy shape for it. `LiveValidation(form, validator)` takes the injected `Validator`, a client proxy: it asks the validator for `withFailFast(FailFast.Off)`, which the proxy forwards, and works on the validator that answers. In 1.0 it rejected a client proxy, so a server needed a factory of its own (the stack audit, 6.4).
* **Managed validators** (`ManagedValidators`): an `object` as it is; a bean through `getReference`, destroyed on release if `@Dependent`; another described class as a non-contextual instance through `Unmanaged`, with `@PreDestroy` on release.
* **Beans the application writes** follow CDI's proxy rules: a normal-scoped bean that is injected exposes `def`s, not `val`s or `var`s (CDI decision D3); a `@RequestScoped LocaleResolver` is proxied as its class.
* **User catalogs come first over the whole locale chain** (8.2): a catalog bean that answers for the default locale also answers for every locale it has no entry for, before the built-in catalog. The suite records it.

### 9.5 The JSON mapper

The JSON mapper depends on the core, never the reverse **[D]** (XR-V3).

**JSON Schema export.** The mapper reads `factory.constraintsOf[T]` (12.1, 12.3) instead of Jakarta's annotations, and keeps its mapping, which it owns (2.5). Proposed additions:

| Constraint | JSON Schema | Today in the mapper |
|---|---|---|
| `@Size`, `@Length` | `minLength`/`maxLength`, `minItems`/`maxItems`, `minProperties`/`maxProperties` | `@Size` mapped |
| `@NotNull`, `@NotBlank`, `@NotEmpty` | `required`; `minLength: 1` | mapped (not `@NotEmpty`) |
| `@Min`, `@Max`, `@DecimalMin`, `@DecimalMax`, `@Range`, `@Positive`, … | `minimum`, `maximum`, `exclusiveMinimum`, `exclusiveMaximum` | partly |
| `@Pattern` | `pattern` (JavaScript syntax: the expression must be portable, V111) | mapped |
| `@Email`, `@URL`, `@UUID` | `format: "email"`, `"uri"`, `"uuid"` | `@Email` not mapped |
| `@Each(...)`, `@EachKey(...)`, `@EachValue(...)` | `items`, `propertyNames`, `additionalProperties` with the element's schema | — |
| `@AssertTrue` | `const: true` | mapped |
| `@RequiredWhen`, `@NullWhen`, `@BothOrNeither` | `if`/`then` (`dependentRequired` for `@BothOrNeither`); the `if` requires the dependency to be present, so that an absent dependency meets no condition, as in 5.2 | — **[E]** |
| Other cross-property constraints, rule objects, temporal constraints | Not representable; documented in the schema's `description` if at all | — |

**Deserialisation.** The mapper's two phases stay as they are (Prop. 13.3), with one change: phase 1 validates the result rather than single values.

```text
phase 1 (no mutation): decode the JSON into a change tree (Change.Set, Change.Merge per property, 6.1)
                       violations := validator.validateChanges(target, changes, scope = Affected)   (6.1)
phase 2 (only if violations is empty): Property.batch { write the changes }
```

**Why this changes.** `validateValue` per property, as the mapper calls it today, can never evaluate a cross-property constraint: it has no owner. `validateChanges` evaluates every constraint the change affects, against the object as it would be after the write, through the snapshot overlay **[D]**. E-V16 shows the overlay for one rule. AP0's X4 verified it for the routine: moving `ScheduleEvent.startsAt` after `endsAt` is rejected with the violation on `endsAt`, and `startsAt` keeps its old value **[V]** (E-V21).

**Scope.** `Affected` keeps the mapper's present behaviour: unchanged invalid data that is already stored does not block an unrelated update. `All` is available for a mapper policy that wants it **[D]**.

**As the mapper built it (its J4, 2026-12-08; XR-J1, 15.5).** The mapper validates each object a document writes into or creates, by a call of its own, with a factory that does not cascade (`traversal` with a policy that never cascades), and keeps of each call's violations those on that object; it does not decode a change tree for one `validateChanges` on the root (mapper 10.1 to 10.3, its E-J7). The phases above describe the plan that preceded it. Both use the public API only; nothing of validation changed for it.

**Paths.** The mapper supplies a `PropertyNameProvider` with JSON names, so that paths name what the client sent (7.2).

### 9.6 The ORM

Scala EE ORM exists since 2026-12-08 (its architecture 8.3, its E-O20 and E-O29, read on its `master` at `2785633`): it validates in `save`, before any SQL, over exactly the aggregate, through its module `scala-ee-orm-validation` (`OrmValidation.validator`), with a `TraversalPolicy` that follows no `Ref` and skips what is not loaded, so validating loads nothing; a violation leaves no statement sent. That is the hook planned below, with its own choices of when; nothing of validation changed for it. Its WP8 takes the canonical paths of 7.2 (Q-V21) for its errors. The plan as validation wrote it, before the ORM existed, followed Jakarta Persistence's integration (BV 11.4, JPA 3.6) **[D]** (XR-V4):

* **When.** Before persisting and before updating, it validates the entity with the groups configured per event: `Default` by default; none before removing.
  * A violation aborts the flush with `ConstraintViolationException`.
  * Validation happens in a pre-flush hook, never in a listener of the Property Framework: dirty values are validated once per flush, not once per write.
* **Traversal.** It supplies a `TraversalPolicy` that stops at associations that are not loaded (6.7, HV 9.2.2): validating must not load the database.
* **Proxies.** It supplies an `Unwrapper` for its proxies, if it has any (6.7).
* **Validation does not load data.** A constraint that needs the database ("the e-mail is unique") is not a constraint here but a check in the application or in the ORM, as BV 11.3.2 also warns.

---

## 10. Platforms

### 10.1 JVM

The core runs on Java 17 or later, as Reflection does **[D]**. On the JVM the probe's walk runs over Reflection's generated dispatchers, without `java.lang.reflect` **[V]** (E-V7).

### 10.2 Native image

* **The probe built and ran as a native image** with `--exact-reachability-metadata` and no configuration file. It printed the JVM's lines except the platform line **[V]** (E-V8, E-V9):
  * the metadata, the typed instances, the rule object and the validation walk all worked;
  * the image was 15.34 MiB and took 19.7 s to build, for a probe that includes its whole printing code.
* **AP0's conformance suite did the same** **[V]** (E-V17, E-V18): 78 checks and the X2 lines, identical to the JVM's, in an image of 17.27 MiB built in 44.5 s without any configuration file; again on revision 13 (E-V28).
* **So did V1's** **[V]** (E-V32): 147 checks and 353 lines, identical to the JVM's, in an image of 18.71 MiB built without any configuration file.
* **Size.** Validating a small form with `@NotBlank` and `@Min` through the default factory added 1.40 MiB (+9.8 %) to an image that only describes it: 0.75 MiB of code and 0.62 MiB of image heap **[V]** (E-V24). On revision 13 it added 0.74 MiB (+5.0 %), because the image that only describes grew by 0.54 MiB with Reflection's new artifacts (E-V30). V1's core adds 1.07 MiB (+7.2 %): 0.86 MiB of code and 0.18 MiB of image heap (E-V34).
* **`--no-fallback` is not needed.** GraalVM 25.3 prints that the option is deprecated and has no effect (E-V18). The commands in this repository's evidence that pass it (E-V8) keep it as they were run; new commands leave it out **[D]**.
* **Messages need no resource configuration**, because catalogs are generated Scala (8.3).
* **`HijrahDate` needs a GraalVM that initialises `HijrahChronology` at build time** **[V]** (E-V52). Oracle GraalVM 25.0.4, which `graalvm/setup-graalvm` installs for `java-version: '25'`, initialises it at run time, where `java.home` is null: the first `HijrahDate` fails in `HijrahChronology`'s static initialiser (`Path.of(StaticProperty.javaHome(), ...)`, an `ExceptionInInitializerError` caused by a `NullPointerException`). The first CI runs (2026-12-08) stopped there, in the suite's V3 time cases, on Linux and Windows. GraalVM initialises the class at build time and registers its calendar data since its commit `fcd4a66` (2025-09-09), so in every innovation release from 25.1 on, 25.3.4.1 here included, whose native suite passes; on its 25.0 branch since `c3a3d21` (2026-09-01), after 25.0.4. This library touches no chronology before the application does, so the limit is the application's: an application that uses `HijrahDate` in a native image needs such a GraalVM. CI builds with Oracle GraalVM 25.3 since draft 0.22 **[D]**.
* **Metadata is built at run time, at the first validation of a class.** Building it during image generation would follow Reflection's experimental build-time initialisation (Refl. 13.4). It is left for a measured need **[E]**.

### 10.3 Scala.js: validation in the browser

The probe linked with `fastLinkJS` and ran on Node.js with the same results as the JVM **[V]** (E-V8). AP0's suite gave output identical to the JVM's after both `fastLinkJS` and `fullLinkJS`, including its patterns, umlauts, the `de-CH` locale chain and the comparison of `BigDecimal`, `Int` and `Long`; only the description in a `PatternSyntaxException` differs between the platforms, so the suite compares exception classes and diagnostic codes, not messages **[V]** (E-V17). What differs is the Java library that Scala.js provides **[V]** (E-V11, E-V12, E-V13):

| Java API | On Scala.js | Consequence |
|---|---|---|
| `java.util.regex` | Available. ES2018 features (look-behind, `\p{…}`, `(?U)`) throw `PatternSyntaxException` with the default ECMAScript target; possessive quantifiers, named groups, class intersection and `\Q…\E` work. | V111 (below) |
| `java.util.ResourceBundle`, `java.util.Locale`, `java.text.MessageFormat`, `java.text.DecimalFormat` | Do not link | Catalogs, `LocaleTag` and the formatter of 8 |
| `java.time` | Does not link without scala-java-time | Temporal constraints in `-time` (below) |
| `java.time` with scala-java-time 2.6.0 | No `JapaneseDate`; `HijrahDate`, `MinguoDate` and `ThaiBuddhistDate` without `compareTo(ChronoLocalDate)`, a link error; a named zone only with scala-java-time-tzdb | `-time` compares chronologies by epoch day, has `JapaneseDate` on the JVM and native only, and falls back to the default zone's offset without tzdb (below) **[V]** (E-V41, E-V44) |
| `java.text.Normalizer` | Does not link | `@Normalized` on the JVM and native only (4.4) **[V]** (E-V41) |
| `Class.isAssignableFrom` between traits | Works as on the JVM | Group inheritance (4.5) |
| `Double.toString`, `Float.toString` | JavaScript's forms: `5e-324` for the JDK's `4.9E-324`, and a `Float` printed as the double it is (`0.10000000149011612`) | The core computes the JDK's shortest decimal itself (4.4); the suite compares it with the JDK's on 1,538 values **[V]** (E-V33) |
| `Float` and `Double` | Both are JavaScript numbers: a `Double` that a `Float` represents exactly is also an instance of `Float` | Where the two differ, a double such as `0.10000000149011612` is read and printed as the float `0.1`: for `@Digits` and in messages, not for the bounds, which read every float as the double it widens to **(src)** |
| `String.codePoints`, `java.util.stream` | Do not link | The core counts code points itself |

**Regular expressions [D]** (Q-V13).

* **Translation and the check.** Scala.js translates `java.util.regex` into JavaScript `RegExp` and rejects what it cannot express under the configured ECMAScript version. The build check therefore compiles every `@Pattern` and `@Email(regexp)` on the JVM (V110), and checks it for features that need ES2018 (V111). V111 is an error in a module cross-built for Scala.js whose `ESVersion` is below 2018, and a hint otherwise.
* **V111's rules, as built in phase V2 [V]** (E-V39). Read from Scala.js 1.23.0's pattern compiler and tested against it: ES2018 for the flag `MULTILINE` or `(?m)`, `UNICODE_CHARACTER_CLASS` or `(?U)`, look-behind, `\b` and `\B` under `UNICODE_CASE`, and `\p{…}` other than the POSIX classes; ES2015 for `UNICODE_CASE` or `(?u)`; never for `CANON_EQ`, `\X`, `\b{g}`, `\N{…}`, `\G` but at the start, Unicode blocks, and embedded flags but one group at the start. An oracle of 73 patterns, compiled by Scala.js on Node.js linked for ES5.1, ES2015 and ES2018, agrees with the rules in all 219 cases. A pattern that Scala.js never compiles is a V111 error in a module with a Scala.js row, and a hint without one. The version comes from the module's Scala.js rows: the projects that share a source directory with the JVM row, as `projectMatrix` and `crossProject` rows do (`validationEsVersion`, 13.2).
* **The recommended target.** Setting `scalaJSLinkerConfig ~= (_.withESFeatures(_.withESVersion(ESVersion.ES2018)))` removes the restriction; every current browser supports ES2018.
* **anjunar's patterns.** None of the 86 distinct expressions needs it **[V]** (E-V14).
* **Matching differences** within the common syntax (Unicode classes, line terminators) are possible and documented. The conformance suite runs its pattern cases on both platforms (17.2).

**Temporal constraints [D]** (Q-V8). Scala.js resolves calls statically, and every built-in validator is reachable from the metadata of its described constraint class. A core with `@Past` would therefore force scala-java-time into every browser bundle, about 1 MB with its time-zone database **(doc)**. `-time` keeps the core free of `java.time`. Projects that validate dates add `-time`; on Scala.js it brings scala-java-time, as the forms of `scalajs-ui` already do (2.6). It does not bring scala-java-time-tzdb, without which scala-java-time knows no named zone but UTC: the default clock, `Clock.systemDefaultZone()`, throws `ZoneRulesException` in any other zone **[V]** (E-V44). On Scala.js `-time`'s default clock therefore takes the default zone's current offset from `js.Date` when the zone is unknown, which gives the same date and time now **[D]** (phase V3). An application that adds tzdb gets the named zone. AP0 confirmed the mechanism on the core itself: a program that uses no pattern still links `java.util.regex`, because every built-in constraint class is described, the core's metadata module registers them all, and each names its validators in `validatedBy` **[V]** (E-V24).

**Size [A]** (A-V6). The core, its built-in constraints and a catalog must fit a forms application. AP0 gives the first value **[V]** (E-V24). One small form, described by Reflection, then also validated with `@NotBlank` and `@Min(1)` through the default factory:

| | Reflection only | Reflection and validation | Growth |
|---|---|---|---|
| `fullLinkJS` | 1,130,912 B | 1,746,885 B | +615,973 B (+54 %) |
| The same, `gzip -9` | 170,479 B | 253,705 B | +83,226 B (+49 %) |

On revision 13 the growth is the same, +616,199 B and +83,173 B gzipped, within the budget of Q-V15; the program that uses only Reflection grew by 49,264 B, which is Reflection's cost, not validation's **[V]** (E-V30).

Of the growth in `fastLinkJS`, the core's own classes are 42 %, more of `scala.collection` 22 %, the core's generated Reflection metadata 10 %, `java.util.regex` 8 %, more of Reflection's runtime 7 % and `java.math` with `java.text` 6 %. AP0's core was not written for size. A-V6 stays open: phase V1 measures again against the budget the owner set on Q-V15, at most +83 KB gzipped, and reduces the reach of the built-ins first (17.1). A per-class reach of described classes on Scala.js would be a request to Reflection, and validators resolved through a registry instead of `validatedBy` a change of ADR-V04; V1 measures before it proposes either. For comparison, Reflection costs 4.5 to 4.6 KB raw per described class (Refl. 13.7) **(doc)**.

**In phase V1 [V]** (E-V34). The same two programs, on V1's core:

| | Reflection only | Reflection and validation | Growth |
|---|---|---|---|
| `fullLinkJS` | 1,181,999 B | 1,932,528 B | +750,529 B (+63 %) |
| The same, `gzip -9` | 176,658 B | 274,379 B | **+97,721 B (+55 %)** |

* **Over the budget.** The growth exceeds the budget of Q-V15 by 14,495 B gzipped. V1's core does more than AP0's: sections 4 to 8 whole, among them `@URL`, `@Email` with its own IDNA, the reading of numbers by their shortest decimal (4.4) and a German and English catalog.
* **What V1 took out.** Before any reduction the growth was +110,799 B. V1 made these changes within the accepted decisions, together −13,078 B:
  * the catalogs are generated as sorted arrays, not maps;
  * the core's internal case classes became plain classes;
  * a number's reading is a plain class, not an `Either`;
  * the core walks containers with its own iterators;
  * on Scala.js, the JDK's shortest decimal is computed without `BigDecimal`'s rounding and division;
  * the dependents index (5.9) is an immutable map, not a `LinkedHashMap`;
  * a declaration's attributes are a small ordered map, not a `ListMap`;
  * the metadata's cold path is built without closures (13.4), which also took 2,380 B off the bundle.

  What remains is the core's own code (52 % of the growth in `fastLinkJS`), the generated metadata of the built-in constraint classes (14 %), more of `scala.collection` (8 %), `java.math` (7 %), `java.util.regex` (7 %) and more of Reflection's runtime (6 %). Every built-in validator is still linked, with what it uses: `java.math` and `java.util.regex` too.
* **Reach, measured.** V1 measured the reach on two variants of the built-ins' declarations, made for the measurement and then reverted, with the same form using `@NotBlank` and `@Min`:

  | Variant | Growth, `gzip -9` |
  |---|---|
  | Every built-in linked, as decided | +97,721 B |
  | A: only the validators of `@NotBlank` and `@Min` named in `validatedBy` | +81,764 B |
  | A and B: only `@NotBlank` and `@Min` described at all | +71,874 B |

  Variant A and B is what a per-class reach of described classes in Reflection would give without any change to ADR-V04: a constraint class's metadata, and with its `@Constraint` instance the validators it names, would be linked only where a program reaches the class. The request is RR-V7 (9.2). Until it lands, V1 stands accepted with the measured growth, and the budget of Q-V15 stays (Q-V16, 15.3). Variant A alone is not available without Reflection: an annotation class's described constructor instantiates the class in every program, so validators that the class named itself would be linked as well.

### 10.4 Scala Native

* **Published without a promise,** as Reflection is (Refl. 13.7) **[D]**.
* **Regular expressions.** Scala Native's `java.util.regex` is a port of RE2, without back-references or look-around **(doc)**. `@Pattern` semantics therefore differ there; the build check's V111 gains a Native variant when Native is supported **[A]**.

### 10.5 What the validators of `scalajs-ui` become

Today's validators (2.6) are replaced by the framework, not wrapped **[D]**:

1. **One set of constraints.** A form's model is a class in a module shared by server and browser, with Scala EE Validation constraints. This removes:
   * the forms' own annotations (`ui.forms.validators`);
   * `ValidatorFactory.createValidator` with its dispatch on class-name strings;
   * the dependency on the older macro reflection.

   anjunar's hand-kept `@(X @field)` copies disappear with them.
2. **Controls show live validation.** `Control.validators` and `Control.errors` are fed by `LiveValidation.messages` of the bound logical property (9.3). The dirty gating and `renderingErrors` stay in the control.
3. **Server errors use the same paths.** `Formular.setErrorResponses` consumes the server's violations in their JSON form (7.3): `path` as segments, plus template and parameters. It distributes them along the path as today, and can re-render them in the browser's locale with the shared catalog (8.6).
4. **One catalog.** `ValidationI18n.german` becomes part of the generated catalog.
5. **Client-only checks stay in the forms.** An asynchronous availability check, for example, is a control hook and not a constraint (3.2).
6. **The TypeScript validators** of the npm package (`validators.ts`) are outside the Scala build. They could be generated from the JSON Schema export (9.5), which is out of scope here.

---

## 11. Module architecture

### 11.1 Modules

| Module | Platforms | Depends on | Contains |
|---|---|---|---|
| `scala-ee-validation` | JVM, Scala.js; used in native images; Scala Native without a promise | `scala-ee-reflection-api` | The constraint annotations of 4.4 (core), 5.2 and 6.4; `@Constraint`, `@Valid`, `@GroupSequence`, `@ReportAsSingleViolation`, `@OverridesAttribute`; `Default`; `PropertyRule`; the engine; the metadata API; the result model; interpolation and `MessageCatalog`; the built-in catalog; the SPIs |
| `scala-ee-validation-time` | as the core; on Scala.js with scala-java-time | core | `@Past`, `@PastOrPresent`, `@Future`, `@FutureOrPresent`, `@DurationMin`, `@DurationMax`; `ClockProvider`; its catalog `TimeMessages`. `@GreaterThan` and `@LessThan` between `java.time` values need nothing from it: the core compares two `Comparable` values of one class, and the default `ValueFormatter` writes them in ISO form **[V]** (E-V42) **[D]** (phase V3) |
| `scala-ee-validation-extras` | as the core; `@Normalized` JVM and native only | core | The check-digit constraints of 4.4 and `@Normalized`; its catalog `ExtrasMessages` |
| `scala-ee-validation-property` | JVM, Scala.js | core, `scala-ee-property-resolution` | `ValueAccess` for logical properties; `LiveValidation` |
| `scala-ee-validation-cdi` | JVM, Scala.js; used in native images | core, `scala-ee-cdi-api` | The portable extension, the synthetic beans, the CDI `ConstraintValidatorFactory`, the pick-up of SPI beans |
| `scala-ee-validation-check` | JVM, build time only | core, `scala-ee-reflection-runtime` | The build check's command-line entry point (13.1) |
| `sbt-scala-ee-validation` | sbt 2.1 metabuild | `sbt-scala-ee-reflection` | An `AutoPlugin` that requires Reflection's plugin, adds the core, generates the catalogs and runs `validationCheck` |
| `scala-ee-validation-tests` | JVM, native image, Node.js | all | The conformance suite (17.2) |

**One artifact for API and engine [D]** (Q-V12). Reflection and CDI separate an API from a runtime that their plugin binds (Refl. ADR-020, CDI 12.1). Validation's engine is plain Scala over Reflection's API, with no generated code of its own and nothing to bind. Splitting it would add a module without a seam.

### 11.2 Packages

| Package | Contents |
|---|---|
| `com.anjunar.scalaee.validation` | `Validator`, `ValidatorFactory`, `Violation`, `Violations`, `Skipped`, `Evaluated`, `Change`, `ChangeScope`, `ExtensionKey`, `Path`, `PathNode`, `PropertyRule`, `Dependency`, `Snapshot`, `Default`, `Constraint`, `Valid`, `GroupSequence`, `ReportAsSingleViolation`, `OverridesAttribute`, `FailFast`, `CrossPropertyMode`, `LocaleTag`, the exceptions |
| `com.anjunar.scalaee.validation.constraints` | The built-in constraints, including `Each`, `EachKey`, `EachValue`, `Satisfies` and the cross-property built-ins |
| `com.anjunar.scalaee.validation.metadata` | `ConstraintDescriptor`, `PropertyConstraints`, `ClassConstraints` (12.3) |
| `com.anjunar.scalaee.validation.spi` | `ConstraintValidator`, `ConstraintContext`, `ViolationBuilder`, `MessageCatalog`, `LocaleResolver`, `ValueFormatter`, `ValueAccess`, `TraversalPolicy`, `Unwrapper`, `PropertyNameProvider`, `ConstraintValidatorFactory` |
| `com.anjunar.scalaee.validation.internal` | The engine and the built-in validators; not API |

Package root `com.anjunar.scalaee.validation`, organisation `com.anjunar`, artifacts `scala-ee-validation-*`, plugin `sbt-scala-ee-validation`, following Reflection's decision for the family (Refl. Q-1) **[D]** (Q-V1).

---

## 12. Public API

### 12.1 The validator

```scala
package com.anjunar.scalaee.validation

trait ValidatorFactory extends AutoCloseable:
  def validator: Validator
  def preload(classes: ClassDescriptor[?]*): Unit
  def constraintsOf[T](using TypeToken[T]): ClassConstraints[T]

object ValidatorFactory:
  def default: ValidatorFactory                         // built-in catalog, FailFast.Off, SkipOnDependencyViolation
  def builder: Builder
  final class Builder:
    def messages(catalogs: MessageCatalog*): Builder
    def defaultLocale(locale: LocaleTag): Builder
    def localeResolver(resolver: LocaleResolver): Builder
    def failFast(mode: FailFast): Builder
    def crossProperty(mode: CrossPropertyMode): Builder
    def validator[A <: StaticAnnotation](v: ConstraintValidator[A, ?]): Builder   // explicit registration (4.2)
    def validatorFactory(f: ConstraintValidatorFactory): Builder                  // instantiates validatedByClass
    def valueAccess(a: ValueAccess): Builder
    def traversal(p: TraversalPolicy): Builder
    def unwrapper(u: Unwrapper): Builder
    def names(p: PropertyNameProvider): Builder
    def formatter(f: ValueFormatter): Builder
    def extension[E](key: ExtensionKey[E], value: E): Builder                     // e.g. -time's ClockProvider
    def build(): ValidatorFactory

trait Validator:
  def validate[T](value: T, groups: Class[?]*): Violations
  def validateProperty[T](value: T, property: String, groups: Class[?]*): Violations
  inline def validateProperty[T](value: T, inline property: T => Any, groups: Class[?]*): Violations =
    validateProperty(value, PropertyRef.name[T, Any](property), groups*)            // name checked by the macro (5.4)
  def validateValue[T](property: String, candidate: Any, groups: Class[?]*)(using TypeToken[T]): Violations
  inline def validateValue[T](inline property: T => Any, candidate: Any, groups: Class[?]*)(using TypeToken[T]): Violations =
    validateValue[T](PropertyRef.name[T, Any](property), candidate, groups*)
  def validateChanges[T](value: T, changes: Map[String, Change], scope: ChangeScope, groups: Class[?]*): Violations
  def validateAffected[T](value: T, changed: Set[String], groups: Class[?]*): Violations
  def validated[T](value: T, groups: Class[?]*): Either[Violations, T]
  def withLocale(locale: LocaleTag): Validator
  def withFailFast(mode: FailFast): Validator

enum FailFast:          case Off, FirstViolation, FirstPerProperty
enum CrossPropertyMode: case SkipOnDependencyViolation, Always
enum ChangeScope:       case Affected, All
```

`TypeToken` and `ClassDescriptor` are Reflection's (Refl. 7) **[D]**.

### 12.2 An example from end to end

```scala
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*

trait Publication extends Default

final case class Address(@NotBlank street: String, @Size(min = 5, max = 5) zip: String)

object EndWithinSeason extends PropertyRule[Booking, LocalDate]:
  private val season = dependency(_.season)
  def isValid(end: LocalDate, in: Snapshot[Booking], context: ConstraintContext) =
    val s = in(season)
    s == null || { context.parameter("seasonEnd", s.end); !end.isAfter(s.end) }

final case class Booking(
    @NotBlank @Size(max = 80) name: String,
    @Email email: String,
    @NotNull start: LocalDate,
    @NotNull @GreaterThan("start") @Satisfies(EndWithinSeason, message = "{app.booking.end-in-season}") end: LocalDate,
    season: Season,
    @Valid addresses: List[Address],
    @Each(Array(new NotBlank(), new Size(max = 30))) tags: List[String],
    @NotBlank(groups = Array(classOf[Publication])) teaser: String
)

val factory   = ValidatorFactory.builder.messages(app.ValidationMessages).defaultLocale(LocaleTag("de")).build()
val validator = factory.validator

validator.validate(booking).all.map(v => v.path.render -> v.message)
// Vector("name" -> "darf nicht leer sein", "end" -> "muss nach Beginn liegen", "addresses[1].zip" -> "Größe muss zwischen 5 und 5 sein")
validator.validateProperty(booking, _.end)                      // the constraints of end, including the cross-property ones
validator.validateChanges(booking, Map("start" -> Change.Set(LocalDate.of(2027, 3, 1))), ChangeScope.Affected)
validator.validated(booking, classOf[Publication]).fold(errors => badRequest(errors), save)
```

The messages in the comment are illustrations of the German default catalog **[A]**; the catalog is reviewed in phase V1.

### 12.3 Metadata

```scala
package com.anjunar.scalaee.validation.metadata

final class ClassConstraints[T](val descriptor: ClassDescriptor[T], val properties: Vector[PropertyConstraints[T]]):
  def property(name: String): Option[PropertyConstraints[T]]
  def dependents(name: String): Vector[ConstraintDescriptor]          // the dependents index (5.9)

final class PropertyConstraints[T](
    val name: String,
    val member: MemberProperty[T, ?],
    val constraints: Vector[ConstraintDescriptor],       // simple and cross-property, in evaluation order
    val elements: Vector[ConstraintDescriptor],          // @Each
    val keys: Vector[ConstraintDescriptor],              // @EachKey
    val values: Vector[ConstraintDescriptor],            // @EachValue
    val cascades: Boolean)                               // @Valid

final class ConstraintDescriptor(
    val annotation: StaticAnnotation,                    // the typed instance: Size, GreaterThan, Satisfies, …
    val annotationType: SymbolId,
    val attributes: Map[String, Any],                    // message, groups and the constraint's own
    val groups: Vector[Class[?]],
    val composing: Vector[ConstraintDescriptor],
    val reportAsSingleViolation: Boolean,
    val crossProperty: Boolean,                          // evaluated in level 2 (5.6): a cross-property built-in or a rule
    val dependencies: Vector[String],                    // empty for a simple constraint and a rule without dependencies (5.3)
    val validators: Vector[ConstraintValidator[?, ?]],
    val prepared: Vector[Any])                           // per validator: what PreparingValidator.prepare returned (4.2)
```

* **The consumer API.** The JSON mapper reads `constraintsOf[T]` to derive JSON Schema; the build check reads it to explain a class **[D]**.
* **Read-only.** There is no programmatic constraint mapping (HV 12.4) in 1.0 **[D]**. Constraints live on the classes they constrain; a class outside the application's control gets constraints through a subclass or a wrapper.

### 12.4 SPIs

| SPI | Role | Default | Provided by |
|---|---|---|---|
| `ConstraintValidator[A, V]` | Checks a constraint (4.2) | Built-ins | Applications |
| `ConstraintValidatorFactory` | Instantiates `validatedByClass` | Reflection's constructor dispatch | `-cdi` |
| `MessageCatalog` | Messages per key and locale (8.3) | Built-in catalog | Generated by the plugin |
| `LocaleResolver` | The locale of a call (8.4) | The default locale | `-cdi`, applications |
| `ValueFormatter` | Formats message parameters (8.5) | Locale-independent; `java.time` values in ISO form by `toString` | Applications |
| `ValueAccess` | Reads a property's value (6.2) | `MemberProperty.get` | `-property` |
| `TraversalPolicy` | Reachability and cascading (6.7) | Everything | ORM |
| `Unwrapper` | Proxy to instance (6.7) | Identity | CDI, ORM |
| `PropertyNameProvider` | External names in paths; `name(owner, property)` (7.2) | The property name (`PropertyNameProvider.Identity`) | JSON mapper |
| `ClockProvider` (in `-time`) | The clock of temporal constraints, an extension (6.6) | System clock (on Scala.js without tzdb, in the zone's offset, 10.3) | `-time`; set with `builder.extension(ClockProvider.Key, …)`, the tolerance with `ClockProvider.ToleranceKey` |

Every SPI is passed to the factory explicitly, or picked up as a CDI bean by `-cdi` (9.4). None is found by `ServiceLoader` **[D]**.

**Added in phase V3 [D]** (E-V42): `ExtensionKey.withDefault` (6.6) and `MessageFragment` (8.2).

**Added in phase V2 [V]** (E-V37): `ConstraintValidator.acceptsDeclared(declared: Class[?]): Boolean`, whether a property declared with a class can hold values the validator checks. The build check asks it for V104, before any value exists. The default asks whether the declared class and `valueClass` are related (one assignable to the other, primitives boxed); the built-ins that override `accepts` override it too. A custom validator whose `accepts` is the default needs nothing.

---

## 13. Build integration and diagnostics

### 13.1 The build check

`validationCheck` validates the *declarations* of a module at build time, as CDI's `cdiValidate` validates a deployment (CDI 3.4), in a forked JVM over the module's class path **[D]** (ADR-V09). For every described class with constraints, it:

1. builds the metadata with the run-time code, so the check and the run time cannot disagree;
2. applies the static checks that the run time skips: declared types, portability, catalogs.

It writes the diagnostics of 13.6 with source positions, taken from Reflection's annotation sources, and fails the build on errors. It runs by default before `test` and `package` **[D]**.

**As built in phase V2 [V]** (E-V37, E-V38). The program is `scala-ee-validation-check`, JVM only:

* It builds every described class's metadata with the core's `MetadataBuilder` in three steps, `classLevel`, `propertyNode` and `finish`, so that a problem of one property does not hide those of the next. Each exception of the core becomes the diagnostic its code names.
* Then the static checks of 13.6. Positions come from Reflection's `SourcePositions` (its phase 6a), as `file:line:column` relative to the build; a class that Reflection does not describe takes its position from the TASTy scan of 13.3.
* It prints one line per diagnostic, then the summary V301, writes them to `target/validation-check/<module id>.txt`, and exits with 1 on errors.
* **The time.** For 101 classes with 901 constraints the check takes 0.43 to 0.50 s from its `main` to its summary, and 0.55 to 0.64 s with the JVM's start. The plugin skips the fork when the command and the class path's files are unchanged, so an unchanged module costs nothing. A failing check is not remembered and runs again.

### 13.2 The sbt plugin

`sbt-scala-ee-validation` requires `sbt-scala-ee-reflection` and:

* adds `scala-ee-validation` to `libraryDependencies`;
* generates the catalogs from `ValidationMessages*.properties` (8.3) as a source generator;
* wires `validationCheck`;
* passes the module's Scala.js `ESVersion`, if any, to V111 **[D]**.

**As built in phase V2 [V]** (E-V37, E-V39):

* **Settings.** `validationVersion` (the plugin's own), `validationManagedDependencies`, `validationMessagesDirectories`, `validationMessagesPackage`, `validationMessagesObject`, `validationDefaultLocale` (for V207), `validationEsVersion`, `validationCheckAuto`, `validationCheckJavaOptions`, `validationCheckReport`. The check is resolved in a hidden configuration, `validation-tool`, as `scala-ee-validation-check_3` whatever the project's platform.
* **The class path** of the check is the module's classes, its internal dependencies of `Compile` and its external dependencies of `Runtime`. Not `Runtime / dependencyClasspath`: with sbt 2's default `exportJars := true` that holds the module's own `packageBin`, which runs the check, a cycle on which sbt waits for ever instead of reporting it.
* **The wiring.** `Test / test` and `Compile / packageBin` depend on the check while `validationCheckAuto` is set, so `package`, `publishLocal` and, with `exportJars`, `run` run it too.
* **The ECMAScript version.** A module is checked on its JVM row; on a Scala.js row `validationCheck` is skipped with a line in the log. `validationEsVersion` reads the lowest version of the Scala.js rows that share a source directory with the JVM row, from their `scalaJSLinkerConfig`, by key name and reflection, because the plugin does not depend on Scala.js's plugin. A module that exists only for Scala.js is not checked.

### 13.3 Discovery scope

Validated classes must be described. In the default `reflectionScope := All` they are. In `Annotated` they are not, until RR-V1 is met **[V]** (E-V10). Until then, the plugin either:

* adds a `reflectionInclude` for the classes that carry constraints, as found by the build check over TASTy; or
* asks the user to mark them with `@reflect`.

The owner decided for RR-V1 in Reflection, and for the first alternative, the include list, until RR-V1 lands (Q-V2).

**The include list cannot work [V]** (E-V36). `reflectionInclude` admits a class into the selection but does not make it a root: with `reflectionScope := Annotated` and the class named in `reflectionInclude`, a class with only property constraints is still not described. And a list found in the compiled classes cannot feed a setting, which sbt evaluates before any task. **Built instead, in phase V2 [V]** (E-V37): in the `Annotated` scope the check reads the module's TASTy with the TASTy Inspector that Reflection resolves (`reflectionToolClasspath`), finds every class that carries a validation annotation on a constructor parameter, field or method and has no descriptor, and reports it as V201, an error, with the remedy: `@reflect` on the class, or `reflectionScope := ReflectionScope.All`. The owner accepted this replacement on 2026-12-04 (Q-V19) **[D]**; it stays until RR-V1 lands, which is requested (9.2). When it lands, V201 remains for classes that `reflectionExclude` or `@unreflected` keep out.

**RR-V1 landed in Reflection 1.1.0**, which Validation 1.1 is built on **[V]** (the scripted test `diagnostics`, module `v201a`): in the `Annotated` scope a class with constraints on its members only is a root and described. V201 remains for a class that `@unreflected`, `reflectionExclude` or a visibility below public keeps out, and its message says so.

### 13.4 Compile time and run time

The generator's time for the probe's 16 constraint classes was 1.65 s cold, and 0.70 s for 12 domain classes **[V]** (E-V15). Validation adds no generator work, only the check. Its cost is the forked JVM's start plus the metadata build per class.

**The metadata build, measured by AP0 [V]** (E-V23). The figures are the three runs of `x5-cold.txt`: each class first in a fresh JVM, then all classes in one JVM. In a fresh JVM, Reflection's registry starts in 54 to 60 ms and the factory in 6.3 to 7.5 ms. The first class's metadata then takes 70 to 92 ms in all runs but one (144 ms), whichever class it is: a one-time start of the core, most likely class loading and initialisation, not yet profiled. Every further class takes 3.8 to 5.3 ms, and up to 5.5 ms in a later run (`GroupTerms`); the suite's richest class, `Booking`, with composition, groups, containers and a rule, takes 11 to 14 ms. Reflection's own share is 1 to 2 ms for the first class and 0.01 to 0.03 ms after that. From a fresh JVM to the first class's metadata, AP0 takes about 140 to 150 ms and Hibernate Validator about 150 to 170 ms. Warm, with a new factory per build, a class takes 0.02 to 0.16 ms, Hibernate's 0.53 to 1.59 ms. The budget is A-V8 (15.2); V1 profiles the start and `Booking`'s composition path (17.1).

**The metadata build in phase V1 [V]** (E-V35). Measured as in AP0, in two runs of three fresh JVMs:

* **Start.** From a fresh JVM to the first class's metadata, the core takes 113 to 146 ms, against Hibernate Validator's 129 to 179 ms. It is faster in each JVM.
* **Further classes.** The medians are 2.6 to 4.1 ms, and `RequirementDraft`'s 5.7 ms in one run. `Booking` takes medians of 8.7 and 11.0 ms. Hibernate takes 4.7 to 11.4 ms per further class.
* **Warm.** 0.02 to 0.04 ms per class; Hibernate's take 0.45 to 1.16 ms.

**Profiles.** JFR samples over 40 fresh JVMs found about a fifth of the samples of the start and of `Booking` in linking the core's own lambda call sites. The JVM spins a hidden class for each lambda or by-name argument the first time it is reached. V1 therefore builds metadata with loops and matches instead of closures **[D]**. In nine paired JVMs, this took the start to the first class from 135 to 118 ms, and `Booking` from 11.4 to 8.8 ms.

**What remains of `Booking`'s build is Reflection's first decode** of the classes it reads: 91 % of its samples (RR-V8, Q-V18).

### 13.5 Compile-time checks without a plugin

* **The selector macros** (`dependency`, `validateProperty(_, _.p)`) check names and types in the compiler, with or without the plugin **[V]** (E-V3, E-V16).
* **Hibernate's annotation processor** (HV 13) checked declarations in javac. Here the build check does that work, because a Scala compiler plugin would duplicate Reflection's TASTy reading **[D]**.

### 13.6 Diagnostics

| Code | Severity | Condition |
|---|---|---|
| V101 | error | A constraint class is malformed: no `@Constraint`, no `@reflect`, no `message` or `groups`, not a `StaticAnnotation` |
| V102 | error | A constraint on a class other than a constraint class: class-level constraints are not supported (3.2); composition (4.3) is not affected |
| V103 | error | A constraint on a method with parameters or on a parameter: method validation is not supported (3.2) |
| V104 | error | No validator of the constraint accepts the property's declared type |
| V105 | error | A cross-property constraint names a property the class does not have |
| V106 | error | A cross-property constraint's types do not fit: the named property's type, or a rule's owner or value type |
| V107 | error | A cyclic group sequence, or a sequence member that is not a group |
| V108 | error | A composed constraint that contains itself |
| V109 | error | An invalid attribute value: `min > max`, a malformed decimal, a negative `@Digits` |
| V110 | error | A pattern that does not compile |
| V111 | error or hint | A pattern that needs ES2018 in a module whose Scala.js target is below ES2018 (hint where there is no such target) |
| V112 | error | An annotated type argument (`List[String @NotBlank]`) while Reflection does not model it (RR-V2); the message suggests `@Each` |
| V113 | error | `@OverridesAttribute` names an attribute or a constraint that does not exist |
| V114 | error | A constraint on a property that is not readable (Refl. 7.3) |
| V201 | error | A class with constraints, or the declared type of a `@Valid` property, is not described (13.3) |
| V202 | warning | `@Valid` on a property whose type cannot cascade (`String`, numbers, enums) |
| V203 | info | A constraint on a `def`: it is validated, unlike with Hibernate Validator (Q-V4) |
| V204 | warning | Constraints of the same type twice on one property with the same groups |
| V205 | warning | A cross-property constraint that depends on its own property |
| V206 | warning | Both container element syntaxes on one property (6.4) |
| V207 | warning | A message key without a message for the default locale |
| V301 | info | Summary: classes, constraints, cross-property constraints, dependencies |

**As built in phase V2 [V]** (E-V37). Every code has a scripted test that produces it at a source position, in `sbt-scala-ee-validation/src/sbt-test/validation/diagnostics`: one module per code, and `good`, which reports only V301. Five run-time messages of the core gained codes for the check: V101 for a constraint class that mixes value and cross-property validators and for three ways an `@OverridesAttribute` cannot be applied, V106 for a cross-property constraint inside a container element constraint. V301 also gives the counts per severity and the check's time.

**Where each is raised [V]** (E-V32). The core raises V101, V102, V105, V106, V108 to V110, V113, V114 and V201 when it builds a class's metadata, V107 when a group sequence is first used, and V104 when a value reaches a constraint none of whose validators accepts it. Each is raised as the exception of 7.3, with the code first in its message, and the conformance suite triggers each of them. V103, V111, V112 and the V2xx codes need the static view of the build check (13.1), which phase V2 adds. Until then the core does not see a constraint on a method with parameters, because Reflection does not model such a method as a property **(src)**.

---

## 14. Decision records

Each record states the decision, the alternatives and why they lost, and its status. ADR-V02 restates the owner's own decision. On 2026-12-04 the owner accepted the recommendations of 15.3, and with them the records that a question decides: ADR-V06 (but for its rule for maps), ADR-V08, ADR-V10 and ADR-V13 whole, and ADR-V01, ADR-V05 and ADR-V07 in the part their question covers. The same day the owner accepted the five records no question covered, ADR-V03, ADR-V04, ADR-V09, ADR-V11 and ADR-V12, as they stand in draft 0.2 (*"Ja, alle annehmen"*), and then the remaining parts of ADR-V01, ADR-V05, ADR-V06 and ADR-V07 (*"Ja, ganz annehmen"*). Every record is accepted, and so is every [D] outside them (*"Ich nehme auch die übrigen [D]-Festlegungen an"*).

**ADR-V01 — Jakarta's concepts, an API of our own, Hibernate Validator as the design basis only.** *Accepted* on 2026-12-04: the reuse of Hibernate's algorithms, test vectors and translations with Q-V9, the rest on the owner's decision on the remaining parts.

* **Decision.** The concepts and names of Jakarta Validation 3.1 and Hibernate Validator 9 are kept (2.1). No artifact of either, nor of Jakarta EL, is a dependency of any module. Hibernate's algorithms, test vectors and message translations are ported with attribution (Q-V9).
* **Rejected:**
  * Hibernate Validator as the engine. It needs Java annotation types, `java.lang.reflect`, EL, and Quarkus for native images; none of that runs on Scala.js (2.1).
  * A JVM-only bridge to Hibernate Validator. It would give different behaviour per platform (G4).
  * The Jakarta API over our engine. API compatibility is not a goal (brief), and the API is shaped by method validation and Java annotations.

**ADR-V02 — Property constraints only.** *The owner's decision (brief), recorded.*

* **Decision.**
  * No class-level constraints and no method validation.
  * Cross-property constraints take the place of class-level ones.
  * A constraint on a class or a method is a build error (V102, V103).
* **Evidence.** All of anjunar's class-level constraints report on properties (E-V14), and each of their checks maps to a property-level form with the same path (3.5, by reading). For three classes, 9 of the 40 call sites and the indexed reports of `GroupTerms`, AP0 gave Hibernate's paths and message keys for all 68 violations of 61 fixtures (E-V19).
* **Loss.** Object-level messages (3.3).
* **Revisit if** a check turns up that no property-level form can report with the same path, as K1 would have counted it (16.4). AP0's K1 did not fire (E-V19).

**ADR-V03 — Two forms of cross-property constraint, reported on the constrained property.** *Accepted* on 2026-12-04 (the owner's decision on the remaining records).

* **Decision.**
  * Form 1: built-ins that name the other property as a literal, checked at build and at metadata time (5.2).
  * Form 2: rule objects with typed dependencies, read through a snapshot that offers nothing else (5.3, 5.4).
  * Violations go to the constrained property's path, or below it (5.5).
* **Rejected:**
  * Selector functions in annotations. They are outside Reflection's argument subset (E-V5).
  * Reporting on a sibling. It would allow a class-level constraint in disguise, and forms would show a message on a field whose constraints all passed.
  * Rules that see the whole object. Their dependencies could not be known, and re-validation would have to re-run everything.

**ADR-V04 — Constraint and validator model.** *Accepted* on 2026-12-04 (the owner's decision on the remaining records).

* **Decision.**
  * A constraint is a `@reflect @Constraint` annotation class with `message` and `groups` (4.1).
  * Validators are named in `@Constraint`, as stable objects or as classes, or registered on the factory. They are never discovered (4.2).
  * A validator is chosen by the value's class and gets the typed annotation per call, without `initialize`.
  * Absent values are decided by `isValidAbsent`.
* **Rejected:**
  * `ServiceLoader` or scanning. That is discovery, which the brief excludes.
  * Annotation classes that carry their own check. That would mix data and code and allow only one value type per constraint (`@Size` has four).
  * Jakarta's `initialize`. It needs mutable validator instances per constraint.

**ADR-V05 — Two-level evaluation; skipping on failed dependencies.** *Accepted* on 2026-12-04: the default, skipping, with Q-V6, the rest on the owner's decision on the remaining parts.

* **Decision.**
  * Simple constraints first, cross-property constraints second, cascades third (5.6).
  * A cross-property constraint is skipped while a dependency has a simple violation.
  * Constraint results never feed constraints, so there are no evaluation cycles.
* **Rejected:**
  * A dependency graph between constraints, ordered topologically. It needs cycle handling, and buys nothing the two levels do not give.
  * Jakarta's "no order". It makes fail-fast nondeterministic (HV 12.2).

**ADR-V06 — Container element constraints as `@Each`, `@EachKey`, `@EachValue`.** *Accepted* on 2026-12-04: with Q-V3, and the rule for maps that draft 0.2 added on the owner's decision on the remaining parts.

* **Decision.** Nested annotation instantiations on the property (6.4), working today on every platform (E-V6, E-V7, E-V20). `@Each` on a map applies to its values (6.4). Type-argument annotations join them when Reflection meets RR-V2.
* **Rejected:** waiting for Reflection's phase 4. On the revision this draft builds on, the syntax breaks constructor invocation and property updates (E-V4); revision 13 models the annotations but still breaks both (E-V29, RR-V2).

**ADR-V07 — Messages without EL, catalogs generated for every platform.** *Accepted* on 2026-12-04: the generated catalogs with Q-V7, the rest on the owner's decision on the remaining parts.

* **Decision.**
  * Templates with `{key}` and `{parameter}` (8.1, 8.2).
  * `ValidationMessages*.properties` generated into Scala catalogs at build time (8.3).
  * `LocaleTag` instead of `java.util.Locale` (8.4).
  * Locale-independent formatting by default (8.5).
* **Rejected:**
  * Jakarta EL. It is an injection risk (HV 12.9) and has no Scala.js story.
  * `ResourceBundle` (E-V12).
  * Catalogs written only in Scala. That is a new format, and the owner's applications have `.properties` files.

**ADR-V08 — Layered modules; the core knows only Reflection.** *Accepted* on 2026-12-04 (Q-V12).

* **Decision.**
  * The core depends on `scala-ee-reflection-api` only.
  * Integrations (`-property`, `-cdi`) and consumers (JSON mapper, ORM) depend on the core.
  * The core defines SPIs for what they supply (9.1, 11.1).
* **Rejected:** a core that depends on `scala-ee-property-resolution`. Every user of plain classes would pay for it, and the core's schedule would hang on the Property Framework's phases.
* **Amended for 1.1** by Q-V21 (2026-12-08, E-V50): the core may also depend on `scala-ee-property-path`, which needs Reflection's api only, so that violations and rules name properties by canonical paths (7.2, 5.4). The rejection above stands.

**ADR-V09 — A build check over the real metadata.** *Accepted* on 2026-12-04 (the owner's decision on the remaining records).

* **Decision.** `validationCheck` builds the run-time metadata in a forked JVM and adds static checks, with diagnostics V101 to V301 (13.1, 13.6), as CDI does for deployments.
* **Rejected:** a Scala compiler plugin. It would duplicate Reflection's TASTy reading, and could disagree with the run time.

**ADR-V10 — Constraints on parameterless `def`s are validated.** *Accepted* on 2026-12-04 (Q-V4).

* **Decision.** Whatever Reflection describes as a property is validated, `def`s included (Refl. 7.3).
* **Consequence.** anjunar's 58 constrained `def`s, which Hibernate Validator ignores, would be validated. V203 says so (2.4).
* **Rejected:** Hibernate's rule of getters only. That is a JavaBeans convention, not Scala's.

**ADR-V11 — An ordered result with structured paths and kept templates.** *Accepted* on 2026-12-04 (the owner's decision on the remaining records).

* **Decision.** `Violations` is an ordered `Vector`. A `Path` is a sequence of property, index, key and map-key nodes. Each violation keeps its template and parameters (7.1, 7.2). Beside the violations, the result lists the skipped constraints and, for partial calls, the evaluated ones (7.1).
* **Rejected:**
  * Jakarta's `Set` and node model. The order is lost, and the node kinds exist only for method validation.
  * A rendered message only. Clients could not re-render it.

**ADR-V12 — Deterministic order; three fail-fast modes.** *Accepted* on 2026-12-04 (the owner's decision on the remaining records).

* **Decision.** The order of 6.5, with the modes `Off`, `FirstViolation` and `FirstPerProperty`.
* **Rejected:** Hibernate's nondeterministic fail-fast (HV 12.2).

**ADR-V13 — Temporal constraints in a module of their own.** *Accepted* on 2026-12-04 (Q-V8).

* **Decision.** `-time` holds every constraint that needs `java.time` (10.3).
* **Rejected:** a core that depends on scala-java-time on Scala.js. That costs every browser bundle, whether it validates dates or not.

---

## 15. Risks, assumptions and open questions

### 15.1 Risks

| Id | Risk | Likelihood, impact | Mitigation |
|---|---|---|---|
| R-V1 | Reflection's phase 4 comes late, and `@Each` stays the only container syntax for long | Medium (draft 0.1: high; revision 13 models `Type.Annotated`, but R101 and R110 remain, E-V29), low | `@Each` works on every platform (E-V6, E-V20); V112 points to it; both forms remain valid later (6.4); RR-V2 asks Reflection for the renderer (9.2) |
| R-V2 | RR-V1 is not accepted, so `Annotated` scopes need a marker on every validated class, or scope `All` | Medium, medium | The plugin's include list (13.3, Q-V2) cannot work (E-V36). Phase V2's build check fails the build with V201 for each such class, naming the remedy (Q-V19, accepted), so nothing reaches the run time undescribed; RR-V1 requested (9.2) |
| R-V3 | Property names as literals in form 1 drift after a rename | Medium, low | V105 at build time and the metadata build at run time (5.2); IDE refactorings do not see the literal, the build does |
| R-V4 | Regular expressions match differently on the JVM, Scala.js and Scala Native beyond what V111 detects | Medium, medium | V110 and V111; a conformance suite of pattern cases on every platform (17.2); ES2018 recommended (10.3) |
| R-V5 | Messages are formatted differently per platform (numbers, dates) | High, low | Locale-independent default formatting; the `ValueFormatter` SPI (8.5) |
| R-V6 | A change inside a dependency's value does not re-validate, so a form shows a stale message | Medium, low | Documented (5.9, 9.3); the application re-runs the rule from a listener (`live.revalidate(_.p)`); nested dependencies later **[E]** |
| R-V7 | The engine is slower than Hibernate Validator on the JVM | Low (draft 0.1: unknown), medium | AP0 ran at 0.72 to 1.08× Hibernate at steady state after one optimisation round, 2.85 to 6.85× before it (E-V22); a factory starts no slower than Hibernate's (E-V23). V1 ran at 0.65 to 1.20× and starts faster than Hibernate (E-V35); the benchmark and the budgets of A-V8 stay (17.1); metadata is prepared once per class (6.8) |
| R-V8 | Migrating anjunar costs more than expected: 23 class validators, 58 newly validated `def`s, Java annotations, the JSON mapper's switch | Medium, medium | 3.5 maps every check; V203 marks the `def`s; the owner chose to validate them (Q-V4); migration in phase V5 |
| R-V9 | The integrations depend on projects that are not built: the Property Framework's resolution engine, the JSON mapper's changes, the ORM | High, medium | The core depends on none of them (ADR-V08); the integration phases are gated on their prerequisites (section 17) |
| R-V10 | A rule object registers its dependencies during initialisation, which an initialisation cycle or a `dependency` declared in a `def` could break | Low, medium | Registration during initialisation only; a sealed rule throws on a late `dependency(...)` (5.4); the build check lists each rule's dependencies (V301) (A-V5) |
| R-V11 | The core and a catalog are too large for a forms bundle | Medium (draft 0.1: low), medium | AP0: +616 KB raw and +83 KB gzipped for one small form, with every built-in linked (E-V24), the same on revision 13 (E-V30). The budget of Q-V15, at most +83 KB gzipped; V1 grew it by +97,721 B gzipped, every built-in still linked; per-class reach in Reflection would give +71,874 B (10.3, E-V34, RR-V7, Q-V16); V2 and V3 added 168 B and 708 B, to +98,597 B (E-V40, E-V44); Reflection 1.0 adds 431 B, to +99,028 B (E-V46); `-time` and `-extras` stay optional |
| R-V12 | AP0's results come from a Reflection snapshot whose revision is not recorded and that predates the revision this draft builds on; Reflection has since changed its proxies, its type model and its generator (revisions 10 to 13) | Low, medium (draft 0.3: medium, medium) | **Closed for revision 13:** AP0's re-run against `0edbb13`, the revision V1 builds on, gave the same results (16.5, E-V27 to E-V31). AP0 uses Reflection only through descriptors, annotations and constructor dispatch (9.2). While RR-V6 is open, every run records the publish time and checksums of the Reflection artifacts it used; if V1 moves to a later revision, AP0 is re-run against it |

### 15.2 Assumptions

| Id | Assumption | Verified in |
|---|---|---|
| A-V1 | An array of stable objects as an annotation argument (`validatedBy = Array(SizeOfString, SizeOfIterable)`) yields typed instances that are those objects, as a single object does (E-V2) | **Verified** by AP0 on all four targets **[V]** (E-V20) |
| A-V2 | Reflection reports a class's properties in declaration order, inherited members by a fixed rule (RR-V4) | **Verified** by AP0 on all four targets, by a rule Reflection does not yet document (5.6) **[V]** (E-V20); RR-V4 stays open |
| A-V3 | Reflection reports annotations on the constructor parameters of annotation classes (RR-V3) | **Verified** by AP0 on all four targets **[V]** (E-V20) |
| A-V4 | Nested container element constraints (`@Each(Array(new Each(...)))`) arrive as nested typed instances | **Verified** by AP0 on all four targets **[V]** (E-V20) |
| A-V5 | Rule objects' dependencies registered at initialisation are complete when the metadata is built, in a native image and after `fullLinkJS` (E-V16 covered the JVM and `fastLinkJS`); sealing catches late registrations | **Verified** by AP0 on all four targets **[V]** (E-V20) |
| A-V6 | The core with the built-in catalog adds an acceptable size to a `fullLinkJS` bundle | Phase V1, against the budget of Q-V15: at most +83 KB gzipped. AP0's value: +616 KB raw, +83 KB gzipped (E-V24); the same on revision 13, +83,173 B gzipped (E-V30). **Not met by V1** **[V]** (E-V34): +750,529 B raw and +97,721 B gzipped, 14,495 B over, with every built-in linked; with per-class reach (RR-V7), +71,874 B. V1 is accepted with it, and the budget stays; measured again in the phase in which RR-V7 lands (Q-V16). After V3: +98,597 B gzipped, 15,371 B over (E-V44); on Reflection 1.0, +99,028 B, 15,802 B over (E-V46) |
| A-V7 | Live validation over the Property Framework's queued delivery is glitch-free: a form never shows a violation that the current values do not cause | Phase V4 |
| A-V8 | The budgets, re-specified after AP0: validation within 2× Hibernate Validator at steady state; a factory's one-time start, from a fresh JVM to the first class's metadata, no slower than Hibernate Validator's factory and first class; ≤ 5 ms for each further class, cold, as the median of three fresh JVMs | **Partly verified** by AP0 **[V]** (E-V22, E-V23): steady state 0.72 to 1.08×; start about 140 to 150 ms against Hibernate's 150 to 170 ms; further classes 3.8 to 5.5 ms, with `RequirementDraft` over by its median in `x5-cold.txt` (5.26 ms) and `Booking` at 11 to 14 ms. Phase V1 for the further classes. Draft 0.1's "≤ 5 ms per class, cold" counted the one-time start against the first class. The re-run on revision 13 gives the same within the noise, under more load: steady state 0.73 to 1.24×; start 140 to 145 ms against Hibernate's 145 to 152 ms; further classes' medians 3.9 to 4.8 ms, `RequirementDraft` within; `Booking` 9.9 ms (E-V31). **Phase V1, partly met** **[V]** (E-V35): steady state 0.65 to 1.20×, met; start 113 to 146 ms against Hibernate's 129 to 179 ms, met in every JVM; further classes' medians 2.6 to 4.1 ms, met, but `RequirementDraft` 5.7 ms in one of two runs (3.4 ms in the other, 4.1 ms over nine paired JVMs) and `Booking` 8.7 and 11.0 ms, **not met**. `Booking`'s remaining cost is Reflection's first decode (RR-V8). V1 is accepted with it, and the 5 ms stay; measured again when RR-V8 lands (Q-V18). On Reflection 1.0 **[V]** (E-V47): `Booking` 9.9 to 11.1 ms, as on revision 13; `GroupTerms` 5.5 to 6.0 ms, over; with JDK 25's AOT cache `Booking` 6.7 to 7.0 ms, every other further class under 3 ms, and the start to the first class 78 to 86 ms |

### 15.3 Questions for the owner

Each has a recommendation, on which the body was built. On 2026-12-04 the owner accepted every recommendation of this table at once: *"Ich nehme alle Empfehlungen in 15.3 an"* ("I accept all recommendations in 15.3"). Q-V16 to Q-V18, added by draft 0.5 from phase V1, were accepted the same day, again as recommended: *"Alle annehmen"* ("accept all"). Q-V19, added by draft 0.7 from phase V2, was accepted the same day, as recommended: *"Ja, annehmen"* ("yes, accept"). Q-V20, added by draft 0.9 from phase V3, was accepted on 2026-12-05, as recommended: *"Q-V20 annehmen"* ("accept Q-V20"). Q-V21, Property's Q-P54 received on 2026-12-05 and added by draft 0.18, was decided on 2026-12-08, as recommended: *"Alles wie empfohlen"* ("everything as recommended", E-V50). The decision records that a question decides are accepted with it; the owner then accepted every other record too (section 14). A new question for the owner gets the next number and stays open, marked **[Q-Vn]** in the text, until the owner decides it.

| Id | Question | Recommendation | Decision |
|---|---|---|---|
| Q-V1 | Names: package `com.anjunar.scalaee.validation`, artifacts `scala-ee-validation-*`, plugin `sbt-scala-ee-validation`? | Accept: it follows the family (Refl. Q-1) | As recommended, 2026-12-04 **[D]** |
| Q-V2 | How are classes with only property constraints described in `reflectionScope := Annotated`: by RR-V1 in Reflection, by an include list from the plugin, or by a `@reflect` marker on each class? | RR-V1: the scope stays root-driven, nothing to remember; the include list until it lands | As recommended, 2026-12-04 **[D]**; the include list, which cannot work, replaced on Q-V19 |
| Q-V3 | Container element constraints: `@Each(...)` now and type-argument annotations once Reflection supports them, or only one of the two? | Both: `@Each` now, `List[String @NotBlank]` added later; neither removed | As recommended, 2026-12-04 **[D]** |
| Q-V4 | Are constraints on parameterless `def`s validated? Hibernate ignores them; anjunar has 58, which feed the JSON Schema export of response models | Validate them (ADR-V10), with V203 as a migration aid; the 58 sit on response models that are never validated, so nothing changes in practice | As recommended, 2026-12-04 **[D]** |
| Q-V5 | `Option` semantics: is `@NotBlank name: Option[String]` with `None` valid (Scala reading: "if present, not blank") or invalid (Jakarta's reading of `Optional`: empty is null, and null fails `@NotBlank`)? | Scala reading: `None` passes every constraint except `@NotNull`, which then means `Some`; the type already says optional | As recommended, 2026-12-04 **[D]** |
| Q-V6 | Default for cross-property constraints whose dependency failed: skip (fewer follow-up errors) or always evaluate (Jakarta)? | Skip by default, listed in `Violations.skipped`; `Always` as an option | As recommended, 2026-12-04 **[D]** |
| Q-V7 | Messages: generate Scala catalogs from `ValidationMessages*.properties` at build time for every platform? | Yes: one source for server and browser, no resources in native images | As recommended, 2026-12-04 **[D]** |
| Q-V8 | Temporal constraints in a separate `-time` module, or in the core with scala-java-time on Scala.js? | Separate module: browser bundles without dates stay small | As recommended, 2026-12-04 **[D]** |
| Q-V9 | Reuse of Hibernate Validator: port its check-digit, e-mail and URL algorithms, its test vectors and its message translations (Apache 2.0, with attribution)? | Yes; nothing of it linked | As recommended, 2026-12-04 **[D]** |
| Q-V10 | Drop `payload` in 1.0? | Yes; unused in anjunar, severity is a group; it can be added without breaking anything | As recommended, 2026-12-04 **[D]** |
| Q-V11 | Leave out of 1.0: redefining `Default` per class, `@GroupSequenceProvider`, `@ConvertGroup`, boolean composition (`@ConstraintComposition`), programmatic constraint mappings? | Leave them out; none is used in anjunar; `@ConvertGroup` and composition can be added later without breaking anything | As recommended, 2026-12-04 **[D]** |
| Q-V12 | Modules: one core artifact with API and engine, and a separate `-property` module, rather than an API/runtime split and a core that depends on the Property Framework? | As proposed (ADR-V08) | As recommended, 2026-12-04 **[D]** |
| Q-V13 | Regular expressions on Scala.js: recommend the ES2018 target, and make V111 an error only for modules below it? | Yes; no anjunar pattern needs ES2018 today | As recommended, 2026-12-04 **[D]** |
| Q-V14 | Annotation names: Jakarta's capitalised names and attribute names (`@NotNull`, `@Valid`, `regexp`) for an import-only migration, or Scala-style lower-case names like Reflection's `@reflect`? | Jakarta's names: migration by imports, and the family's CDI also keeps the Jakarta names | As recommended, 2026-12-04 **[D]** |
| Q-V15 | Size budget on Scala.js (A-V6): how much may the core with the built-in catalog add to a forms application's `fullLinkJS` bundle? AP0 measured +616 KB raw and +83 KB gzipped for one small form, with every built-in linked (10.3) | At most AP0's value, +83 KB gzipped, as an acceptance criterion of V1; V1 reduces the built-ins' reach first and reports the new value, so that the budget can be tightened then | As recommended, 2026-12-04 **[D]** |
| Q-V16 | V1's `fullLinkJS` growth is +97,721 B gzipped, 14,495 B over the budget of Q-V15, with every built-in linked. Within the accepted decisions V1 cannot reduce the built-ins' reach; per-class reach in Reflection (RR-V7) would give +71,874 B (10.3). How does V1's acceptance treat the excess? | Accept V1 with the measured growth, ask Reflection for RR-V7, keep the budget of Q-V15 and measure it again in the phase in which RR-V7 lands. Alternatives: raise the budget to the measured value; leave parts of sections 4 to 8 out of the Scala.js row; change ADR-V04 so that applications register validators instead of constraint classes naming them (not recommended: it moves work to every application) | As recommended, 2026-12-04 **[D]** |
| Q-V17 | The built-ins deviate from Hibernate Validator 9.1.4 on 19 of 668 inputs, each on purpose (4.4): exact bounds, NaN without a sign, `BigDecimal` read exactly, -0.0 as zero, no digits for NaN and the infinities, `@UniqueElements` by `==`. Accept them? | Accept them as 4.4 lists them: each reads the value exactly as Scala sees it, and each is a line of a golden file, so that any change shows (17.2). Alternative: follow Hibernate in each, so that a migration from Hibernate changes no verdict | As recommended, 2026-12-04 **[D]** |
| Q-V18 | `Booking`'s cold metadata takes medians of 8.7 and 11.0 ms, over A-V8's 5 ms per class; 91 % of its build's samples are in Reflection's first decode of the classes it reads (13.4). How does V1's acceptance treat it? | Accept V1 with `Booking`'s measured time, ask Reflection for RR-V8, keep A-V8's 5 ms and measure it again when RR-V8 lands. Alternatives: a larger budget for classes that read many classes for the first time; validation metadata built at build time, which would change 10.2 | As recommended, 2026-12-04 **[D]** |
| Q-V19 | The include list that was to describe classes with only property constraints in `Annotated` scopes until RR-V1 lands cannot work: `reflectionInclude` admits a class but does not make it a root, and a setting cannot depend on compiled classes (13.3, E-V36). What replaces it until RR-V1 lands? | The build check finds such classes in the module's TASTy and fails the build with V201, naming the remedy: `@reflect` on the class, or `reflectionScope := All` (built in V2, E-V37). Alternatives: the plugin sets `reflectionScope := All` for the modules that enable it, which takes Reflection's scope out of the build author's hands; or V201 as a warning there, which leaves the error to the run time | As recommended, 2026-12-04 **[D]** |
| Q-V20 | The core's IDNA, which `@Email` uses on every platform (4.4), leaves out what needs Unicode's tables: table B.2's case folding beyond lower case, NFKC, the check against Unicode 3.2's unassigned code points, and table D.2 beyond the Latin letters. It agrees with `java.net.IDN.toASCII` on 45 of 56 domains. Of the eleven others, nine convert on both sides to another ASCII form, and two the JDK rejects, so `@Email` accepts `user@a\u0378b.com`, which Hibernate rejects (E-V43). Accept these deviations as documented; carry the tables (the JDK's are 20.7 KB of nameprep profile and 56 KB of normalisation data), on every platform; or use `java.net.IDN` on the JVM and in native images and the partial version on Scala.js only? | Accept them as documented: the platforms agree and the size stays. Hibernate decides otherwise only for domains with unassigned code points or with right-to-left text mixed with a non-Latin left-to-right script, and the suite lists each difference (V3 §7). The tables would cost a multiple of what remains of Q-V15's budget; `java.net.IDN` on the JVM only would make the server and the browser disagree, against 4.4's [D] | As recommended, 2026-12-05 **[D]** |
| Q-V21 | Property's Q-P54 (`docs/siblings/2026-12-05.md`, section 2): should validation name the dependencies of cross-property constraints by Property's `PropertyPath` and build the `Path` of a violation (7.2) as a canonical path with the instance's indices and keys? In the core that means admitting `scala-ee-property-path`, which depends on Reflection's api only, under ADR-V08 and exempting its package from the scan | Not in 1.0: it changes the path model and the dependency rule, after the API of 1.0 is fixed and checked (17.1). Adopt it in 1.1, as an addition without a break, beside the selector macro and the 1.0 `Path` | As recommended, 2026-12-08 **[D]** (E-V50); built for 1.1 in draft 0.21 (7.2, 5.4, E-V51) |

### 15.4 Requirements on the sibling projects

* **Reflection:** RR-V1 to RR-V8 (9.2); RR-V3 is met, RR-V2 in part: the model on revision 13, not the renderer (E-V29). New in draft 0.5, from phase V1: RR-V7, per-class reach on Scala.js (Q-V16), and RR-V8, a cheaper first decode of a class on the JVM (Q-V18). Phase V2 requested RR-V1 with a written request (`docs/v2/rr-v1.md`).
* **XR-V1 Property Framework.** Nothing beyond its decided 12.9. Constraints declared on case-class constructor parameters that hold properties reach the properties the engine validates, through `validate` and live validation alike, on the JVM and on Node.js **[V]** (E-V48, V4's suite, 2026-12-08; AP0 had not used the Property Framework). Nothing is asked of Property. Property's request Q-P54, canonical paths for dependencies and violation paths, is decided as Q-V21: not in 1.0, in 1.1 as an addition without a break (E-V50).
* **XR-V2 CDI.** Synthetic beans from a portable extension (9.4). An `Unwrapper` that returns a client proxy's target (6.7, CDI 7.2). Normal scopes, and therefore this module, need CDI's phase C2 (CDI 18.1).
* **XR-V3 JSON mapper.**
  * Read `constraintsOf[T]` for JSON Schema.
  * Validate with `validateChanges` in phase 1.
  * Supply a `PropertyNameProvider` (9.5).
* **XR-V4 ORM.** A pre-flush validation hook, a `TraversalPolicy` for unloaded associations, and an `Unwrapper` for its proxies (9.6).

### 15.5 Requests of the family's other members

What the family's other members ask of validation, recorded here from their documents (A-V5 of the Anjunar stack plan, 2026-12-08), each with its state. A request is the requester's text; validation decides whether and when.

| Id | From | Request | State |
|---|---|---|---|
| XR-J1 | JSON mapper (its 10.3, 16.2) | (1) Optional: a validator that does not cascade, derived from an existing factory beside `withLocale` and `withFailFast`, so that both share one catalog and its settings. (2) The wording of 9.5: the mapper validates each object a document writes into, not one change tree | (1) **Not needed** (the mapper's Q-J10, 2026-12-08): its J4 validates per object with a factory built with `traversal` and a policy that never cascades, public API of 1.0 (its E-J7). (2) Done in 9.5, "As the mapper built it" |
| XR-UI4 | Scala EE UI (its 15.5) | Scala Native rows of validation, if UI's Q-UI8 (the family on Scala Native, for iOS) is answered with its option (b) | **Waits on Q-UI8**, which UI decides after its iOS proof of concept. The build has no Scala Native row yet; 10.4 plans the core's without a support promise, as Reflection's, and `-property` and `-cdi` would follow Property's and CDI's rows |
| XR-UI7 | Scala EE UI (its 15.5) | Optional: a public interpolation of a message template with its parameters for a locale, beside `Violations.render`, for a server's violation that arrives as a template | **Open, for 1.1**. Until then UI renders such a violation through a `Violation` made for it, without a constraint (UI's `FormSupport.render`), which works with 1.0 |

---

## 16. Proof of concept AP0

### 16.1 Goal

AP0 proves, on all three platforms, the decisions that would be expensive to reverse:

* the constraint and validator model over Reflection (ADR-V04);
* the two forms of cross-property constraints and their two-level evaluation (ADR-V03, ADR-V05);
* that property-level constraints replace anjunar's class-level ones (ADR-V02);
* generated catalogs on Scala.js (ADR-V07);
* the engine's speed against Hibernate Validator.

It is a prototype in this repository, under `ap0/`, not the product. Its code may be reused only after review.

Sections 16.1 to 16.4 are the plan as draft 0.1 set it and AP0 ran it; 16.5 is the result. X5's metadata budget has since been re-specified in A-V8 (15.2).

### 16.2 Scope

* **Engine.** Only what the tests need:
  * `@NotNull`, `@NotBlank`, `@Size`, `@Pattern`, `@Min`, `@Email`, `@Valid` over objects, `Option` and `List`, `@Each`;
  * groups with inheritance, and one sequence;
  * `@GreaterThan`, `@RequiredWhen`, `@BothOrNeither`;
  * `@Satisfies` with typed dependencies and the snapshot;
  * `@ReportAsSingleViolation` and one `@OverridesAttribute`;
  * the result model;
  * interpolation with a catalog generated by a minimal sbt task;
  * `validate`, `validateProperty`, `validateChanges` and `validateAffected`;
  * the three fail-fast modes.
* **Fixtures.**
  * The probe's `Booking` and `Tagged`, and a cyclic object graph for the cycle rule (6.7).
  * Copies, as plain Scala classes in AP0's test sources, of three anjunar classes with their class-level validators re-expressed (3.5): `ScheduleEvent` (order, zone, unique keys), `GroupTerms` (order and indexed reports) and `RequirementDraft` (rules over many properties). anjunar itself stays untouched.
* **Assumptions checked:** A-V1 to A-V5.
* **Measurements:**
  * metadata build per class, cold and warm;
  * `validate` of a `Booking` with three addresses, at steady state on the JVM, against Hibernate Validator 9.1 on an equivalent Java-annotated model. Hibernate is a dependency of the benchmark module only, an exception to ADR-V01 that ends with AP0;
  * the growth of the native image and of the `fullLinkJS` output;
  * all as in the Reflection and CDI reports.

### 16.3 Exit criteria

| Id | Criterion |
|---|---|
| X1 | The AP0 suite gives the same violations (path, constraint, message) on the JVM, as a native image built with `--exact-reachability-metadata` and no configuration file, and on Node.js after `fullLinkJS`, apart from the platform differences listed in 10.3 |
| X2 | The three anjunar classes give, for a fixture set that passes and fails every one of their checks, the same paths and message keys as their Hibernate validators do in anjunar today |
| X3 | A-V1 to A-V5 are verified, or each is replaced by a documented alternative |
| X4 | `validateChanges` rejects a change that breaks a cross-property constraint before anything is written (the JSON mapper's case, 9.5); `validateAffected` re-runs exactly the dependents of a change (5.9) |
| X5 | Validation within 2× Hibernate Validator at steady state on the JVM; metadata build ≤ 5 ms per class, cold, on the JVM (A-V8) |
| X6 | A report `docs/ap0/report.md` with the numbers, the deviations from this document, and proposals for the next draft |

### 16.4 Kill criteria

| Id | Criterion | Consequence |
|---|---|---|
| K1 | More than two of anjunar's 40 checks through `ConstraintChecks.field`, or any of its indexed reports, cannot be expressed as property-level constraints with the same path | Stop. The owner reconsiders ADR-V02: for example, class-level constraints that must report on a property |
| K2 | Validation needs `java.lang.reflect`, reachability metadata or generated bytecode on any platform | Stop. The gap is closed in Reflection first |
| K3 | The platforms differ beyond 10.3 in a way that cannot be fixed in AP0 | Stop before phase V1; the cause decides between a fix in Reflection and a change of G4 |
| K4 | After one round of optimisation, validation is more than 5× slower than Hibernate Validator at steady state on the JVM | Redesign the evaluation before phase V1, for example validators prepared per class at build time |

### 16.5 Result

AP0 ran on 2026-12-04. Its report is `docs/ap0/report.md`, its outputs, with commands and versions, are in `docs/ap0/evidence/` (E-V17 to E-V26). **No kill criterion fired.**

| Id | Result |
|---|---|
| X1 | **Met.** The suite's 282 result lines are identical on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`, and in a native image built without any configuration file (E-V17, E-V18) |
| X2 | **Met.** With `CrossPropertyMode.Always`, 61 fixtures give 68 violations, identical to Hibernate's in path and message key. In the default mode two are skipped by design (Q-V6) (E-V19) |
| X3 | **Met.** A-V1 to A-V5 hold on all four targets; A-V2 by a rule Reflection does not yet document (E-V20) |
| X4 | **Met** (E-V21) |
| X5 | **Steady state met:** 0.72 to 1.08× Hibernate after one optimisation round, 2.85 to 6.85× before it (E-V22). **Metadata partly met:** further classes take 3.8 to 5.5 ms; the first class of a JVM takes 70 to 92 ms (once 144 ms), a one-time start of the core; `Booking` takes 11 to 14 ms (E-V23). A-V8 re-specifies the budget around the one-time start |
| X6 | **Met:** the report |
| K1 | **Not triggered.** Nine of the 40 call sites and the indexed reports of `GroupTerms` were re-expressed, all with Hibernate's paths and keys (E-V19, 3.5) |
| K2 | **Not triggered.** No `java.lang.reflect` in the core, no configuration for the native image, no generated bytecode (E-V17, E-V18) |
| K3 | **Not triggered.** The outputs do not differ (E-V17) |
| K4 | **Not triggered.** The slowest case is 1.08× (E-V22) |

**Re-run against Reflection revision 13.** The same day, AP0 was re-run against Reflection's `master` `0edbb13`, built and published for the purpose, as V1's prerequisite asks (17.1, R-V12). Its report is `docs/ap0/rerun.md`; its outputs, with commands and versions, are in `docs/ap0/evidence/rerun/` (E-V27 to E-V31). AP0 compiled unchanged. X1 to X4 and `@NotBlank` gave outputs identical to the first run's on all four targets. Under more load, steady state was 0.73 to 1.24× Hibernate, the cold metadata the same within the noise, and the Scala.js growth +83,173 B gzipped, within the budget of Q-V15. E-V4, repeated, shows type-argument annotations modelled as `Type.Annotated`, with R101 and R110 still reported (RR-V2). The artifacts still record no revision (RR-V6), and Reflection still does not document the order of properties (RR-V4).

**Where AP0 left the plan.**

* **More engine.** It also has `@Null`, `@AssertTrue`, `@AssertFalse`, `@NotEmpty`, `@Max`, `@LessThan`, `@NullWhen`, `@EachKey` and `@EachValue`, `validateValue` and `validated`, the SPIs of 12.4 except `ConstraintValidatorFactory` and `-time`'s `ClockProvider`, and `constraintsOf` (report §2).
* **A Scala model for Hibernate.** X5's Hibernate model is a Scala class, not a Java class. Hibernate reads its fields, and the annotations are the same (report §10.8).
* **A paired harness.** The machine had other load. AP0 compared paired, alternating rounds and reports the median of the per-pair ratios, which stays stable where absolute times varied by up to 9× (report §6.1). It is not JMH.
* **An extra target.** Node.js ran both `fastLinkJS` and `fullLinkJS`, hence four targets.

**What this draft took from it.** The deviations of report §10 are specified here: `evaluated` in the result (7.1), `@Each` on maps (6.4), absent dependencies (5.2), a merge into an `Option` (6.1), the walk without a set of evaluated pairs (6.2), interpolation caches (8.2), the signature of `PropertyNameProvider` (7.2) and IDN for `@Email` (4.4). The proposals of report §12 are applied too: rules without dependencies as a named form (3.5, 5.3), the budget of A-V8, the size budget (Q-V15), the revision stamp (RR-V6), the re-run before V1 (R-V12, 17.1) and no `--no-fallback` (10.2).

**The exception of 16.2 is extended to V1 [D].** V1 repeats X5 against Hibernate Validator (17.1), so the benchmark module keeps it as a dependency until V1 is accepted. No published module depends on it (ADR-V01). X2's expected lines are kept as a golden file, so its comparison needs no Hibernate (17.2).

---

## 17. Roadmap and acceptance criteria

### 17.1 Phases

| Phase | Content | Prerequisites | Acceptance |
|---|---|---|---|
| V0 — AP0 | Section 16. **Done** on 2026-12-04 (16.5) | Reflection `master` (draft 0.9 rev 9); run against the snapshot of 2026-12-03 (R-V12), re-run against revision 13, `0edbb13`, with the same results (16.5) | X1 to X6 met, X5's metadata budget partly; no kill criterion met (16.5). The owner's decisions on 15.3 taken on 2026-12-04 |
| V1 — Core | Sections 4 to 8 in `scala-ee-validation`, except `-time` and `-extras`; JVM, native image, Scala.js; the built-in catalog (German and English reviewed). **Done** on 2026-12-04 (`docs/v1/report.md`), accepted by the owner with the two values of Q-V16 and Q-V18 | V0; AP0 re-run against the Reflection revision V1 builds on, with the same results, and E-V4 repeated for RR-V2 (R-V12, 9.2): **met** on 2026-12-04 for revision 13 (E-V27 to E-V31) | The conformance suite (17.2) green on all three platforms; the AP0 fixtures pass, X2's against Hibernate's golden lines; the budgets of A-V8 met, measured as in AP0, with the start and `Booking`'s composition path profiled; `fullLinkJS` growth within the budget of Q-V15 (A-V6); no `java.lang.reflect` in the sources (scan). **Result:** met but for two, both depending on Reflection: the suite, X2, steady state, the start, the profiles, the scan and the catalog are met (E-V32, E-V33, E-V35); `Booking`'s cold metadata (8.7 to 11.0 ms) is over A-V8's 5 ms (RR-V8, Q-V18), and the growth (+97,721 B gzipped) is over the budget (RR-V7, Q-V16). The owner accepted V1 with both; the budgets stay, and both are measured again in the phase in which RR-V7 or RR-V8 lands |
| V2 — Build | `sbt-scala-ee-validation`, generated catalogs, `validationCheck` with V101 to V301; RR-V1 requested from Reflection; until it lands, the plugin's include list (13.3, Q-V2). **Done** on 2026-12-04 (`docs/v2/report.md`), but for the include list, which cannot work and is replaced by V201 over the module's TASTy (13.3; decided on Q-V19); RR-V1 requested (`docs/v2/rr-v1.md`) | V1 | Every diagnostic has a negative scripted-sbt test; the check's time for a 100-class module recorded; a cross-built module passes V111 with ES2018 and fails it below. **Met** (E-V37 to E-V39) |
| V3 — Time and extras | `-time`, `-extras` with ported test vectors; `@Email` and `@URL` completed with Hibernate's (4.4, Q-V9). **Done** on 2026-12-05 (`docs/v3/report.md`). The owner accepted its proposals the same day: Q-V20 (the IDNA as built) and the [D]s of draft 0.9 | V1 | The ported Hibernate test vectors pass on all three platforms (`@Normalized` on the JVM and native only). **Met:** 903 inputs with a Hibernate test's verdict pass on all three, and 22 more on the JVM and native; every one of 1,116 verdicts equals Hibernate's own (E-V41, E-V42) |
| V4 — Property and forms | `-property` with `LiveValidation`; adapters in `scalajs-ui`'s forms (10.5), done in that repository. **Built** on 2026-12-05: `-property` for the JVM and Scala.js, its suite `scala-ee-validation-property-tests` (9.3); the adapters wait for that repository | V1; the Property Framework's resolution engine (Prop. phases): it exists since Property's phase 3, and on 2026-12-05 Property published 0.1.0-SNAPSHOT for the JVM and Scala.js, built on Reflection 1.0.0-SNAPSHOT (`docs/siblings/2026-12-05.md`): met; Validation on Reflection 1.0, met (E-V45) | A form on Node.js and in a browser re-validates exactly the dependents of a change (A-V7); server violations distributed by path; one shared catalog. **Met for `-property`:** the suite's 54 checks pass on the JVM and on Node.js: a change re-runs the changed property's constraints and the cross-property ones depending on it, nothing else (counted); after every delivery of 400 random changes, single and batched, the live violations equal one `validate` call. The browser, the server violations and the catalog belong to the adapters |
| V5 — CDI and JSON | `-cdi`; the JSON mapper's switch to `constraintsOf`, `validateChanges` and `PropertyNameProvider` (in its repository). **Built** on 2026-12-05: `-cdi` for the JVM and Scala.js, its suite `scala-ee-validation-cdi-tests` (9.4); the JSON mapper's switch waits for that repository | V2; CDI phase C2 (normal scopes and client proxies, CDI 18.1): done, CDI is at phase C6 on 2026-12-05; its artifacts are to be published again from its `master` (`docs/siblings/2026-12-05.md`); Validation on Reflection 1.0, met (E-V45) | Injection of `Validator` and of managed validators in CDI's test kit; a REST-style flow in which a JSON merge that breaks a cross-property constraint writes nothing and returns paths with JSON names. **Met for `-cdi`:** 20 checks in CDI's test kit on the JVM and on Node.js: `Validator` and `ValidatorFactory` injected, also into a bean; managed validators injected, constructed once, destroyed with the factory, as beans and as non-contextual instances; a catalog, a `@RequestScoped` locale and a customizer as beans; an application's own factory producer without ambiguity. The REST-style flow belongs to the JSON mapper |
| V6 — ORM and type syntax | The ORM's hook and traversal policy: built by the ORM in its own repository (its 8.3, E-O29; 9.6), nothing of validation needed; `List[String @NotBlank]` once Reflection meets RR-V2 | The ORM; RR-V2 (Reflection's phase 4, 9.2) | Pre-flush validation without lazy loading; both container syntaxes give identical metadata |

**1.0** holds V1 to V4 **[D]**: the owner's decisions of 2026-12-05, first V1 to V3, which replaced "1.0 follows V5", then V4 with them, built the same day. **1.0** also holds V5 (`-cdi`), by the owner's decision of 2026-12-05 after it was built. V6 does not block either. The release steps are `docs/release.md`. From 1.0.0 on, every 1.x release stays binary and TASTy compatible with the published ones (semantic versioning), checked by MiMa and TASTy-MiMa against `project/compatibility-baselines.txt` (`scripts/verify-compatibility.sh`, a CI job); what is API, and that the artifacts of one release go together, is `docs/compatibility.md`, as in the family's other members (2026-12-08, E-V49). **1.1** adopts Property's canonical paths, `PropertyPath`, for dependencies and the `Path` of a violation, as an addition without a break; then the core admits `scala-ee-property-path` under ADR-V08 (Q-V21, decided 2026-12-08, E-V50). Built in draft 0.21 (7.2, 5.4, E-V51): `Violation.propertyPath`, `Violations.at(path)`, `dependency(path)`, live validation included. 1.0 stays as it is.

### 17.2 Conformance and tests

* **The conformance suite** (`scala-ee-validation-tests`) runs on the JVM, as a native image and on Node.js. It contains:
  * every built-in constraint with its edge cases, from BV 8 and from Hibernate's test vectors (Q-V9);
  * composition, groups, sequences and cascading with cycles;
  * every cross-property built-in, and rules with typed dependencies, the skipping rule and `validateAffected`;
  * message interpolation with nested keys, escapes and the locale chain;
  * pattern cases across the features of 10.3.
* **AP0 is the seed.** After review, AP0's suite (`ap0/suite`, 78 checks) and its X2 fixtures (`ap0/fixtures`) become the first part of the conformance suite, with Hibernate's 68 X2 lines as a golden file (E-V19) and the nine `@NotBlank` edge cases (E-V25).
* **As built in V1 [V]** (E-V32, E-V33). The suite has 147 checks and 353 result lines, identical on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image. Beyond AP0's checks, it holds three golden files that the benchmark module writes from Hibernate Validator 9.1.4 and the JDK, and that are reproducible byte for byte:
  * X2's 68 lines;
  * Hibernate's verdicts on 668 inputs to the built-ins, nineteen of them deviations on purpose (4.4);
  * the JDK's shortest decimals of 1,538 values.

  An exception check covers each diagnostic the core raises (13.6). The negative tests of the V1xx codes that need the build check, and of the V2xx codes, follow in phase V2. The forbidden-API scan below is the task `forbiddenApiScan`: 0 hits in 20 sources and 352 class files.
* **As built in V3 [V]** (E-V41 to E-V43). The suite has 175 checks and 408 lines, identical on all three platforms but for the platform line and one line that counts the JVM's own cases. V2's lines are unchanged but for the summary. It adds two golden files, reproducible byte for byte:
  * Hibernate's verdicts on V3's 1,116 inputs and 14 of its English messages;
  * `java.net.IDN.toASCII` over 56 domains.

  Its checks compare every verdict with Hibernate's test and with Hibernate itself, and the IDNA with the JDK, with the documented differences (4.4). They also cover sixteen V109 declarations, the default clock, and `@GreaterThan` and `@LessThan` between `java.time` values. The scan finds 0 hits in 21 sources and 356 class files.
* **Negative tests** cover every diagnostic of 13.6 and every exception of 7.3.
* **A forbidden-API scan** of the core rejects `java.lang.reflect`, `java.util.ResourceBundle`, `java.util.Locale`, `java.text`, `java.time` and the packages of the Property Framework and CDI (9.1).

### 17.3 Migrating anjunar

Migration is the owner's decision and happens in anjunar's repository, after V5. In outline:

1. **Imports.** The built-in constraints' imports change; groups extend `com.anjunar.scalaee.validation.Default`.
2. **Class-level constraints.** The 23 Java constraints and their validators become property constraints, form-1 built-ins or rule objects, as classified in 3.5. The checks that read only their own property come first: plain property constraints and rules without dependencies, seven of AP0's twelve re-expressions (3.5). They need no dependency and cannot be skipped. The cross-property checks follow.
3. **`@Valid` on containers stays as written** (6.3), although Hibernate 9.1 deprecates it (HV000271).
4. **Messages.** The `ValidationMessages` files stay; the plugin generates their catalogs.
5. **Plumbing.** `BeanValidation.validate` and `RequestMessageInterpolator` are replaced by the CDI module, a `LocaleResolver` bean and the JSON mapper's name provider.
6. **Frontends.** They take the shared constraints and catalog (10.5).

V203 lists the 58 `def`s whose constraints start being validated (Q-V4).

---

## Appendix A — Evidence

E-V1 to E-V16 were run on 2026-12-03 for draft 0.1. Commands, versions and the raw output are in `docs/evidence/README.md`; the spikes are in `spikes/`. E-V17 to E-V26 are the runs of AP0 on 2026-12-04, against the Reflection snapshot of E-V26. Their files are in `docs/ap0/evidence/`, whose README gives the commands and versions; the code is in `ap0/`; the report (`docs/ap0/report.md`) discusses them. "The suite files" are `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt` and `suite-native.txt`. E-V27 to E-V31 are AP0's re-run the same day against Reflection revision 13. Their files, the suite files of the same names included, are in `docs/ap0/evidence/rerun/`, whose README gives the commands and versions; the re-run's report (`docs/ap0/rerun.md`, "rerun §n") discusses them. E-V32 to E-V35 are the runs of phase V1 the same day, on the final code of V1 and the same Reflection artifacts. Their files are in `docs/v1/evidence/`, whose README gives the commands and versions; the code is in the modules of `build.sbt`; V1's report (`docs/v1/report.md`, "V1 §n") discusses them. E-V36 to E-V40 are the runs of phase V2 the same day, on the final code of V2 and the same Reflection artifacts. Their files are in `docs/v2/evidence/`, whose README gives the commands and versions; the code is in the modules of `build.sbt` and the plugin's scripted tests; V2's report (`docs/v2/report.md`, "V2 §n") discusses them.

| Id | Statement | Source |
|---|---|---|
| E-V1 | Reflection gives every property's effective constraint annotations: site, source, inheritance from a trait member, explicit and default values, typed instance | `raw-sbt-run.txt` (`describe`) |
| E-V2 | Composed constraints through meta-annotations with typed instances; a stable object as an argument yields that object | `raw-sbt-run.txt` (`typed:`) |
| E-V3 | A selector macro turns `_.start` into `"start"` and rejects anything else at compile time | `raw-sbt-run.txt` (`selector:`) |
| E-V4 | Type-argument annotations are `Unsupported` today, with R101 and R110 | `raw-sbt-run.txt` (diagnostics, `tpe structure`) |
| E-V5 | A function argument gives R102, `Unevaluated` and no typed instance | `raw-sbt-run.txt` (`Lambda`) |
| E-V6 | `@Each` and `@EachKey` as nested annotation instantiations work | `raw-sbt-run.txt` (`Tagged`) |
| E-V7 | A validation walk over the public API finds the expected 11 violations | `raw-sbt-run.txt` (`violation:`) |
| E-V8 | Same output on the JVM, as a native image and on Node.js, apart from the platform and pattern lines | `platform-diff.txt` |
| E-V9 | Native image without configuration: 15.34 MiB, 19.7 s | `raw-native-build.txt` |
| E-V10 | `Annotated` scope: classes with only property constraints, and classes extending a `@reflect` trait, are not described | `raw-sbt-run.txt` (R122, `scoped:`) |
| E-V11 | Scala.js regular expressions: ES2018 features rejected with the default target; others as on the JVM | `platform-diff.txt` |
| E-V12 | `ResourceBundle`, `Locale`, `MessageFormat`, `java.time` do not link on Scala.js | `raw-platform-js.txt` |
| E-V13 | `isAssignableFrom` between traits works on Scala.js | `raw-platform-js.txt` |
| E-V14 | anjunar's use of Jakarta Validation, the targets and reporting of its 23 class-level constraints, its patterns | `anjunar-usage.txt` |
| E-V15 | Generator time for the probe | `raw-sbt-run.txt` |
| E-V16 | Typed dependencies and the snapshot overlay; four mistakes rejected at compile time; JVM and Node.js | `raw-typed-dependencies.txt` |
| E-V17 | AP0's conformance suite, 78 checks and 282 result lines, is identical on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`, and as a native image. It covers composition, containers (`@Each` on `List`, `Array` and `Option`, nested `@Each`, `@EachKey` and `@EachValue` on a map, `@Valid` over `List` and `Option`), a cyclic graph, `Option`, the cross-property built-ins AP0 has (`@GreaterThan`, `@LessThan`, `@RequiredWhen`, `@NullWhen`, `@BothOrNeither`; not `@EqualTo` or `@NotEqualTo`) and rules, groups and sequences, messages and locale chains, fail-fast, the partial calls, the SPIs and the diagnostics. A search of the core finds no `java.lang.reflect`, `ServiceLoader`, `ResourceBundle`, `java.util.Locale`, `java.text` or `java.time` | The suite files; report §3; the search: report §3.3 |
| E-V18 | The suite builds as a native image with `--exact-reachability-metadata` and no configuration file, 17.27 MiB in 44.5 s; GraalVM 25.3 deprecates `--no-fallback` and ignores it | `suite-native-build.txt`; report §3.2, §3.3 |
| E-V19 | X2: anjunar's `ScheduleEvent`, `GroupTerms` and `RequirementDraft`, re-expressed in twelve property and cross-property constraints, give the 68 violations of Hibernate Validator 9.1.4 running anjunar's validators, for 61 fixtures, with the same paths and message keys, in `CrossPropertyMode.Always`; the default mode skips two by design. Seven re-expressions read only their own property. Hibernate warns HV000271 four times for `@Valid` on a `List` | `x2-hibernate-vs-ap0.txt`, `x2-lines-hibernate.txt`, `x2-run.txt`; report §4 |
| E-V20 | A-V1 to A-V5 hold on all four targets: `validatedBy` arrays yield the objects; the property order rule (case class: constructor order; body: declaration order; own before inherited); `@OverridesAttribute` on an annotation's constructor parameter; nested `@Each` instances; 14 dependencies complete and sealed, a late registration rejected | The suite files (`a-v1-*` to `a-v5-*`, `overrides-attribute*`, `rule-sealed`); report §5 |
| E-V21 | X4: `validateChanges` rejects a change of `ScheduleEvent.startsAt` past `endsAt` before writing; `validateAffected` for `RequirementDraft.title` evaluates exactly its two constraints and the two rules that depend on it, listed in `evaluated` | The suite files (`x4-*`); report §5 |
| E-V22 | Steady state on the JVM: 0.72 to 1.08× Hibernate in two paired runs after one optimisation round, 2.85 to 6.85× before it (sequential). The profile before the round: interpolation 49.6 % of an invalid booking; the set of evaluated pairs, `contains` and `add`, 23.3 % of a valid one | `x5-steady-paired-1.txt`, `x5-steady-paired-2.txt`, `x5-before-optimisation.txt`, `x5-after-optimisation.txt`, `x5-steady-sequential.txt`, `x5-profile-before-optimisation.txt`, `engine-before-optimisation.scala.txt`; report §6.2, §6.3 |
| E-V23 | Metadata build, cold, in the three runs of `x5-cold.txt`: registry 54 to 60 ms, factory 6.3 to 7.5 ms; first class of a JVM 70 to 92 ms (once 144 ms); further classes 3.8 to 5.3 ms, `Booking` 12.1 to 13.6 ms; Hibernate: factory 107 to 117 ms, first class 39 to 53 ms, further classes 5.4 to 16.5 ms. With `Booking` last (`x5-cold-booking-last.txt`, the one undisturbed run): `Booking` 11.3 ms, `GroupTerms` 5.5 ms. Warm: 0.02 to 0.16 ms per class, Hibernate 0.53 to 1.59 ms. The cold lines of `x5-after-optimisation.txt` are an earlier run (first classes 114 to 132 ms) and are not used | `x5-cold.txt`, `x5-cold-booking-last.txt`; warm lines in `x5-before-optimisation.txt`, `x5-after-optimisation.txt`, `x5-steady-sequential.txt`; report §6.4 |
| E-V24 | Size of one small form, validated against only described: `fullLinkJS` +615,973 B (+54 %), gzipped +83,226 B (+49 %); native image +1,466,368 B (+9.8 %); every built-in linked on Scala.js, with `java.util.regex` and `java.math` | `size.txt`, `size-sbt.txt`, `size-native-base-build.txt`, `size-native-core-build.txt`; report §8 |
| E-V25 | `@NotBlank`: Hibernate 9.1.4's `NotBlankValidator` and AP0's agree on nine edge cases | `notblank-hibernate.txt`; report §7 |
| E-V26 | The Reflection artifacts AP0 used: 0.1.0-SNAPSHOT from the local Ivy repository, published on 2026-12-03 between 03:09 and 03:11, with no revision recorded. With them, a Scala.js program that uses only Reflection fails at start, because the runtime is `% Runtime` | `size-js-runtime-scope.txt`; `docs/ap0/evidence/README.md` (versions); report §11.1, §11.3 |
| E-V27 | The re-run's Reflection artifacts: `master` `0edbb13` (revision 13), built and published to the local Ivy repository on 2026-12-04 between 17:19:59 and 17:24:27, with their checksums and, again, no revision recorded. AP0 compiles against them unchanged, and the runtime is on a Scala.js project's compile class path | `reflection-publish.txt`, `reflection-artifacts.txt`, `compile.txt`, `sbt-x1-x2-notblank.txt`; rerun §2 |
| E-V28 | X1 to X4 and `@NotBlank` on revision 13: the suite's output, X2's lines and the `@NotBlank` cases identical to the first run's, on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and in a native image without configuration | The suite files, `native-suite-build.txt`, `x2-lines-hibernate.txt`, `x2-hibernate-vs-ap0.txt`, `notblank-hibernate.txt`; rerun §3 |
| E-V29 | E-V4 and E-V10 repeated on revision 13: an annotated type argument is `Type.Annotated` with structural `AnnotationData`, on the JVM and on Node.js; R101 and R110 are still reported (*"outside the renderable subset"*); the `Annotated` scope is unchanged | `probe-sbt-run.txt`; rerun §6 |
| E-V30 | Size on revision 13: `fullLinkJS` +616,199 B (+52 %), gzipped +83,173 B (+47 %); native image +774,144 B (+5.0 %); the program that uses only Reflection grew by 49,264 B in `fullLinkJS` | `size.txt`, `sbt-fulllinkjs-size.txt`, `native-size-base-build.txt`, `native-size-core-build.txt`; rerun §5 |
| E-V31 | X5 on revision 13, under more load: steady state 0.73 to 1.24× Hibernate in two paired runs; cold metadata the same as the first run's within the noise (further classes' medians 3.9 to 4.8 ms, `Booking` 9.9 ms; start 140 to 145 ms against Hibernate's 145 to 152 ms); one cold run disturbed by load | `x5-all.txt`, `x5-steady-paired-2.txt`, `x5-cold-2.txt`, `sbt-x5.txt`, `sbt-x5-cold-2.txt`; rerun §4 |
| E-V32 | Phase V1's conformance suite, 147 checks and 353 result lines, is identical on the JVM, on Node.js after `fastLinkJS` and after `fullLinkJS`, and as a native image built with `--exact-reachability-metadata` and no configuration file (18.71 MiB). It includes AP0's checks, an exception check for each diagnostic the core raises (13.6), and X2: Hibernate's 68 lines, identical in `CrossPropertyMode.Always`, two skipped by default. The three golden files, written again from Hibernate and the JDK, are byte-identical. `forbiddenApiScan` finds no forbidden API in 20 sources and 352 class files. The Reflection artifacts have the checksums of E-V27 | `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt`, `suite-native.txt`, `native-suite-build.txt`, `sbt-final.txt`, `x2-run.txt`, `sbt-golden.txt`, `reflection-artifacts.txt`; V1 §3 |
| E-V33 | The built-ins against Hibernate Validator 9.1.4: 668 inputs, the same verdict but for nineteen, each listed in 4.4 and checked by the suite; the core's shortest decimal equals the JDK's on 1,538 values, on every platform | The suite files (`builtins-*`, `shortest-decimal`); the golden files in `scala-ee-validation-tests/src/main/golden/`; V1 §4 |
| E-V34 | Size on V1's core, for AP0's small form. `fullLinkJS` grows by +750,529 B (+63 %), and by +97,721 B (+55 %) gzipped. 52 % of the `fastLinkJS` growth is the core's own code and 14 % the built-ins' metadata. With only the two used built-ins' validators named, it grows by +81,764 B gzipped; with only the two described, by +71,874 B. The native image grows by +1,122,304 B (+7.2 %) | `size.txt`, `size-breakdown.txt`, `reach-experiments.txt`, `native-size-base-build.txt`, `native-size-core-build.txt`, `sbt-final.txt`; V1 §6 |
| E-V35 | X5 on V1's core. Steady state: 0.65 to 1.20× Hibernate in two runs. Start: 113 to 146 ms against Hibernate's 129 to 179 ms. Further classes' medians: 2.6 to 4.1 ms, `RequirementDraft` 5.7 ms in one run, `Booking` 8.7 and 11.0 ms. Warm: 0.02 to 0.04 ms against 0.45 to 1.16 ms. JFR over 40 fresh JVMs: before V1's cold-path rewrite, about a fifth of the samples were in linking the core's own call sites; after it, 91.4 % of `Booking`'s samples are in Reflection. Paired, nine JVMs each: the start to the first class went from 135 to 118 ms and `Booking` from 11.4 to 8.8 ms | `x5-all.txt`, `sbt-x5.txt`, `x5-cold-2.txt`, `sbt-x5-cold-2.txt`, `x5-cold-profile.txt`, `x5-cold-paired-1*.txt`, `x5-cold-paired-2*.txt`, `x5-before-cold-rewrite.txt`; V1 §5 |
| E-V36 | `reflectionInclude` does not make a class a root of the `Annotated` scope: over one source, `app.Plain` with only a property annotation whose class carries `@reflect` is not described under `Annotated`, nor under `Annotated` with `reflectionInclude` naming it (R122 lists it as outside the selection), and is described under `All` | `spike-annotated-include.txt` (`spikes/annotated-include/`); V2 §6 |
| E-V37 | Phase V2's five scripted tests pass against the published plugin, core and check: `diagnostics` (23 modules; each code V101 to V301 reported at a source position, V201 also in the `Annotated` scope from the TASTy scan), `catalog` (the generated catalog and `PropertiesCatalog` give the same messages for `de`, `en`, `fr`; a changed file is generated again), `wiring` (`test` and `package` fail on an error, run with `validationCheckAuto := false`, and the check is not run again when nothing changed), `es2018`, `hundred`. The first run found a task cycle through `exportJars` (13.2) | `scripted-all.txt`, `scripted-cycle-log.txt`, `scripted-cycle-jstack.txt`, `scripted-diagnostics-before-fixes.txt`; V2 §4 |
| E-V38 | The check over 101 classes with 901 constraints, 100 of them cross-property: 434, 434 and 502 ms from its `main` to its summary, 564, 554 and 642 ms with the forked JVM's start, in three fresh JVMs; then not run, up to date. The module's `compile` took 27 s, Reflection's generator 4.0 s of it | `scripted-all.txt` (`validation/hundred`); V2 §4.4 |
| E-V39 | V111: a `projectMatrix` module with a look-behind pattern passes the check on its JVM row when its Scala.js row links for ES2018, fails it with V111 at ES2015, and fails on Node.js at ES2015 with the core's V110. The check's rules agree with Scala.js 1.23.0 on 73 patterns, each compiled on Node.js linked for ES5.1, ES2015 and ES2018: 219 of 219 comparisons | `scripted-all.txt` (`validation/es2018`), `regex-gate.txt`, `regex-js-ES5_1.txt`, `regex-js-ES2015.txt`, `regex-js-ES2018.txt`, `regex-oracle.txt`; V2 §4.3, §5 |
| E-V40 | V2's core behaves as V1's: the conformance suite's 353 lines are byte-identical to V1's on the JVM and on Node.js after `fastLinkJS`; `forbiddenApiScan` finds nothing in 21 sources and 354 class files; `fullLinkJS` of V1's size program grows by +97,889 B gzipped, 168 B more than V1. The check over the suite's module reports its deliberate errors, V207 for keys of a catalog registered in code, and V111's hint. The Reflection artifacts have the checksums of E-V32 | `sbt-suite.txt`, `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `size.txt`, `sbt-size.txt`, `check-suite-module.txt`, `reflection-artifacts.txt`; V2 §3, §4.5 |
| E-V41 | Phase V3's suite: 175 checks and 408 lines, identical on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image without configuration, but for the platform line and the line `v3-platform`, which counts 34 inputs of `@Normalized` and `JapaneseDate` on the JVM and native and none on Scala.js. Without the lines V3 added, the output equals V2's. On Scala.js `-extras` has no `@Normalized`; scala-java-time 2.6.0 has no `JapaneseDate`, and its `HijrahDate`, `MinguoDate` and `ThaiBuddhistDate` lack `compareTo(ChronoLocalDate)`, a link error the first run found | `sbt-final.txt`, `suite-jvm.txt`, `suite-node-fastlinkjs.txt`, `suite-node-fulllinkjs.txt`, `suite-native.txt`, `native-suite-build.txt`; V3 §5 |
| E-V42 | The vectors of thirteen of Hibernate Validator 9.1.4's test classes against Hibernate: 1,116 inputs, 925 with a test's verdict, 23 judged only by Hibernate's own, 168 edge cases of this project; every verdict equals Hibernate's, none deviates. Hibernate's eight English duration messages and six check-digit messages are equal. Sixteen bad declarations are V109. Without a `ClockProvider` the system clock applies; `@GreaterThan` and `@LessThan` compare `java.time` values on every platform. The first runs found an error of V1's URL port, the port read from the last colon | The suite files (`v3-*`); `scala-ee-validation-tests/src/main/golden/v3-hibernate.txt`, written again byte-identically in `sbt-final.txt`; V3 §3, §4 |
| E-V43 | The core's IDNA against `java.net.IDN.toASCII` on 56 domains: 45 equal; eleven differ as documented (four by table B.2's folding, five by NFKC, two by table A.1, which the JDK rejects). V3 removed nine of V1's differences: prohibited characters, the bidirectional rule, empty labels, the trailing separator. The JDK's nameprep profile is 20,730 B and its NFKC data 56,032 B | The suite files (`idna-*`); `scala-ee-validation-tests/src/main/golden/idna-jdk.txt`; `jdk-idna-data.txt`; V3 §7 |
| E-V44 | scala-java-time 2.6.0 on Node.js without scala-java-time-tzdb under `TZ=Europe/Berlin`: `ZoneId.systemDefault()`, `Clock.systemDefaultZone()` and `LocalDate.now` by it throw `ZoneRulesException`; with tzdb, or under `TZ=UTC`, they work. `-time`'s Scala.js clock, compiled from its source without tzdb, gives `SystemClock[+01:00]` and today's date. V3's core: `fullLinkJS` of V1's size program grows by +98,597 B gzipped, 708 B more than V2; in `fastLinkJS` the core's own code grew by 6,510 B over V1; `forbiddenApiScan` finds nothing in 21 sources and 356 class files. The Reflection artifacts have the checksums of E-V32 | `spike-time-tzdb.txt` (`spikes/time-tzdb/`), `size.txt`, `size-breakdown.txt`, `sbt-final.txt`, `reflection-artifacts.txt`; V3 §5, §6 |
| E-V45 | Validation on Reflection 1.0.0-SNAPSHOT, its code unchanged: every module compiles from clean; the suite's 175 checks and 408 lines are byte-identical to V3's on the JVM, on Node.js after `fastLinkJS` and `fullLinkJS`, and as a native image without configuration (20.16 MiB); the five golden files are byte-identical; the plugin's five scripted tests pass with every diagnostic as often as in V2, `V201`, `R101` and `R110` included; `forbiddenApiScan` finds nothing in 21 sources and 356 class files | `sbt-clean-compile.txt`, `sbt-final.txt`, the suite files, `native-suite-build.txt`, `scripted-all.txt`, `reflection-artifacts.txt`; R1 §3 |
| E-V46 | Size on Reflection 1.0: `size/base` 178,230 B and `size/core` 277,258 B gzipped after `fullLinkJS`, a growth of +99,028 B, 431 B more than on revision 13 and 15,802 B over Q-V15's budget; Reflection 1.0 alone adds 1,572 B to `size/base`. In `fastLinkJS` the generated metadata is unchanged, and the part of Reflection that only validation reaches grows by 6,593 B | `size.txt`, `size-breakdown.txt`; R1 §4 |
| E-V47 | Cold metadata in fresh JVMs, two series of 9 and 15 rounds, each round on revision 13, on 1.0, and on 1.0 with JDK 25's AOT cache (medians): the start to the first class 143 to 150, 130 to 138 and 78 to 86 ms; `Booking` 10.0 to 10.1, 9.9 to 11.1 and 6.7 to 7.0 ms; `GroupTerms` 4.3, 5.5 to 6.0 and 2.8 to 2.9 ms; the JVM's whole run 375 to 398, 388 to 396 and 249 to 274 ms | `cold-triplets-1.txt`, `cold-triplets-2.txt` and their summaries; R1 §5 |
| E-V48 | XR-V1: on `SignupForm`, a case class whose constructor parameters hold properties and carry `@NotBlank`, `@Min(18)` and `@GreaterThan("age")`, `validate` finds the first two and reports the third as skipped while `age` violates `@Min`; live validation agrees with `validate` after each of three changes and re-runs the cross-property constraint when `age` changes. V4's suite, 64 checks, identical on the JVM and on Node.js | `docs/evidence/E-V48-xr-v1.txt` |
| E-V49 | The compatibility checks of 1.0: with the commit fcecbbf as baseline 1.0.0 (no tag yet, so the wiring, not a release), MiMa of the five libraries and the plugin and TASTy-MiMa of their JVM and Scala.js rows pass, 17 checks; with a baseline that has one public method more in the core, MiMa fails on the JVM and TASTy-MiMa on the JVM and on Scala.js, each naming the method | `docs/evidence/E-V49-compatibility.txt` |
| E-V50 | Q-V21, Property's Q-P54, decided by the owner as recommended: validation 1.0 stays as it is, 1.1 adopts `PropertyPath` as an addition without a break; the question as put to him and his answer, verbatim | `docs/evidence/E-V50-q-v21-decided.txt` |
| E-V51 | Canonical paths for 1.1 (Q-V21, A-V4): every violation carries its `PropertyPath`, through cascades, elements, map keys and values, an `Option`, a name provider, `validateValue` and `validateProperty`, `render` and live validation; `dependency(path)` typed as by the selector, a path of more than one member refused. The conformance suite's 193 checks (17 new) and the property suite's 82 (8 new) pass, their lines identical on the JVM and on Node.js; V5's 24 on both; `forbiddenApiScan` finds nothing in 21 sources and 380 class files; MiMa and TASTy-MiMa pass against 1.0.0 without a filter; the plugin's six scripted tests pass; the forms bundle grows by 2,028 B gzipped (A/B), to +113,291 B over `size/base` | `docs/evidence/E-V51-canonical-paths.txt` |
| E-V52 | The first CI runs after the release (48077802327, 48077801687, 48077800049; 2026-12-08): every native suite, on Linux and Windows, stopped at its first `HijrahDate` (`HijrahChronology.<clinit>`, `java.home` null) on Oracle GraalVM 25.0.4, which lacks GraalVM's build-time initialisation of `HijrahChronology` (`fcd4a66` on its master, `c3a3d21` on its 25.0 branch); the same suite built with Oracle GraalVM 25.3.4.1 passes; CI moved to `version: '25.3'` | `docs/evidence/E-V52-ci-graalvm-hijrah.txt` |
| E-V53 | The security review of 2026-12-12 (`IdeaProjects/SCALA-EE-SECURITY-REVIEW.md`, VA-1 and VA-2) and the fixes: `cost-email`, `cost-email-labels`, `cost-digits`, `cost-unique-elements` and `cost-locales` in the conformance suite, on the JVM, in a native image and on Node.js. One `@Email` check of 40,000 characters took 0.94 s before | `More.scala`; the review's probe VA-2 |

## Appendix B — Sources

* **Jakarta Validation 3.1**, specification (final, 2024-03-28), read in its PDF edition: sections 3 to 6, 8, 10 and 11, cited as "BV".
* **Hibernate Validator** reference guide, 9.0 (9.0.3.Final) and the 9.2.0.Final release notes, cited as "HV". Hibernate Validator 9.1.4.Final with Expressly 6.0.0, the version anjunar uses, ran in AP0's oracle and benchmark (E-V19, E-V22, E-V23, E-V25).
* **Scala EE Reflection**, `docs/ARCHITECTURE.md`, draft 0.9 revision 9, `master` `607d1e6`, and the published API sources of `scala-ee-reflection-api` 0.1.0-SNAPSHOT. For draft 0.2 also: revision 13 of that document, `master` `0edbb13` (2026-12-04), read for its change log of revisions 10 to 13 and for sections 8.1, 8.3, 12.2 and 16.6 (cited as "Refl. rev. 13"), and the commit `bf85d4b`. For draft 0.4 also: sections 8.1, 10.1 and 12.3 of revision 13, and, at `0edbb13`, Reflection's `build.sbt` and the plugin's `ScalaEeReflectionPlugin.scala` (the generated `PluginInfo`, the runtime dependency per platform).
* **AP0's report**, `docs/ap0/report.md` (2026-12-04), cited as "report §n".
* **AP0's re-run**, `docs/ap0/rerun.md` (2026-12-04), cited as "rerun §n".
* **Phase V1's report**, `docs/v1/report.md` (2026-12-04), cited as "V1 §n".
* **Phase V2's report**, `docs/v2/report.md` (2026-12-04), cited as "V2 §n".
* **Phase V3's report**, `docs/v3/report.md` (2026-12-05), cited as "V3 §n". For V3 also Hibernate Validator 9.1.4.Final's sources of the ported validators and their messages, and its unit tests under `engine/src/test/java/org/hibernate/validator/test/internal/constraintvalidators/` whose vectors the suite holds (V3 §2, `NOTICE.md`).
* **Validation on Reflection 1.0**, `docs/reflection-1.0/report.md` (2026-12-05), cited as "R1 §n".
* **The siblings' answers**, `docs/siblings/2026-12-05.md` (2026-12-05): Validation's briefs to Reflection, Property and CDI and their answers, which cite Reflection 1.0's `docs/ARCHITECTURE.md` (revision 15) and `docs/guide/api-1.0.md`, Property's draft 0.14 and CDI's draft 0.36.
* **Scala EE Property**, `docs/ARCHITECTURE.md`, draft 0.4 (decided 2026-12-03).
* **Scala EE CDI**, `docs/ARCHITECTURE.md`, draft 0.12.
* **anjunar-stack** `38b80ce8` (2026-12-03; first read at `d49d3a84`, with the same counts): the constraints, validators, `ConstraintChecks`, `BeanValidation`, `RequestMessageInterpolator` and message files (read only).
* **json-mapper**: `JsonMapper`, `DeserializationContext`, `JsonSchemaDerivation` (read only).
* **scalajs-ui**: `ui/forms/validators/`, `Control`, `Formular` (read only).
* The notes of sibling sessions on Scala.js support and generated proxies, read as data.

## Appendix C — Change log

| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-03 | First draft: constraint model, cross-property validation, routine, results, messages, integration, platforms, modules, API, build check, decisions ADR-V01 to ADR-V13, questions Q-V1 to Q-V14, AP0 and roadmap; evidence E-V1 to E-V16. Revised before release after an independent review: group passes versus sequences (6.2); the skip rule in partial calls (5.6); results replaced per path and constraint (5.9); change trees for `validateChanges` (6.1); the clock as an extension (6.6); CDI's phase C2 and unconditional `Unwrapper`; `PreparingValidator`; concrete `inline` bodies; markers downgraded where the evidence was a reading; corrected counts and citations |
| 0.2 | 2026-12-04 | AP0 folded in (16.5; evidence E-V17 to E-V26). **Header, reading guide, section 1:** status, date, the Reflection snapshot AP0 used; E-V17 to E-V26 in the [V] marker; AP0's result and the next step in the summary. **Verified:** A-V1 to A-V5 (4.1, 4.3, 5.4, 5.6, 6.4), RR-V3 met; X2 and K1 (3.3, 3.5, ADR-V02); X4 (5.9, 9.5); cycles (6.3, 6.7); `@NotBlank` against Hibernate (4.4); platforms (10.2, 10.3); metadata numbers (13.4). **Specified from report §10:** `Violations.evaluated` and `Evaluated` (7.1, 11.2); the signature of `PropertyNameProvider` (7.2, 12.4); IDN for `@Email` (4.4); `@Each` on a map (6.4, ADR-V06); absent dependencies of `@RequiredWhen` and `@NullWhen` (5.2, 9.5); the walk without a set of evaluated pairs outside sequences (6.2); interpolation caches (8.2); a `Change.Merge` into an `Option` (6.1). **From report §12:** rules without dependencies as a form (3.5, 5.3, 12.3's `crossProperty`); `isValidAbsent` in the example of 4.2; A-V8 re-specified; Q-V15 (size budget); RR-V6 (revision stamp); R-V12 and AP0's re-run before V1 (17.1); `--no-fallback` dropped (10.2); migration starting with own-property checks (17.3). **Also:** Hibernate's HV000271 and `@Valid` on containers (6.3); RR-V2 and RR-V5 with what Reflection's revision 13 states, not verified (9.2); the run-time scope on Scala.js, fixed in Reflection (9.2); R-V1, R-V7 and R-V11 re-rated; XR-V1 corrected: AP0 did not use the Property Framework; the benchmark's Hibernate exception extended to V1 (16.5); AP0's suite as the seed of the conformance suite (17.2); 2.2 and 6.4 say "on revision 9" where Reflection's state is meant; 16.1 notes the re-specified X5; 17.1's V0 row marked done and V1's prerequisites and acceptance revised; Appendix B adds Hibernate 9.1.4 as run, Reflection's revision 13 as read, and the report. An independent review of this revision's figures and citations against the evidence was applied before release |
| 0.3 | 2026-12-04 | The owner's decisions applied: every recommendation of 15.3 accepted (Q-V1 to Q-V15), recorded in a new column of 15.3. **Section 14:** ADR-V06 (but for its rule for maps), ADR-V08, ADR-V10 and ADR-V13 accepted; ADR-V01, ADR-V05 and ADR-V07 accepted in the part their question covers; then, on two further decisions of the owner that day, ADR-V03, ADR-V04, ADR-V09, ADR-V11 and ADR-V12 as they stand in draft 0.2, and the remaining parts of ADR-V01, ADR-V05, ADR-V06 (its rule for maps) and ADR-V07: every record accepted. Last, every other [D] of the document, those that draft 0.2 added included (the [D] marker in the reading guide, the status line, section 1, section 14). **Body:** names decided (header, Q-V1); `Option` semantics (4.2, Q-V5); no `payload` in 1.0 (4.1, Q-V10); the include list until RR-V1 lands (13.3, 17.1's V2, Q-V2); the size budget of at most +83 KB gzipped (1, 10.3, R-V11, A-V6, Q-V15); R-V8; the next step (1) and 17.1's V0 and V1 rows |
| 0.4 | 2026-12-04 | AP0's re-run against Reflection revision 13 folded in (16.5; evidence E-V27 to E-V31; `docs/ap0/rerun.md`); no decision changed. **Header, reading guide, section 1:** status, the Builds-on line, E-V27 to E-V31 in the [V] marker, the RR-V2 bullet, the re-run in AP0's result, the next step. **9.2:** RR-V2 met for the model, not for the renderer, with a narrower proposal; RR-V3 met on revision 13; RR-V4 still undocumented; RR-V6 still not recorded; the runtime on Scala.js verified. **10.2, 10.3:** the sizes on revision 13. **14:** ADR-V06's rejected alternative. **15:** R-V1, R-V11, R-V12 (closed for revision 13), A-V6, A-V8, 15.4. **16.5:** the re-run. **17.1:** V0 and V1's prerequisite, met. **Appendices:** E-V27 to E-V31; sources |
| 0.5 | 2026-12-04 | Phase V1's result folded in (17.1; evidence E-V32 to E-V35; `docs/v1/report.md`). Decisions up to draft 0.4 are unchanged; the additions are proposals until the owner decides them. **Header, reading guide, section 1:** status, the Builds-on line, E-V32 to E-V35 in the [V] marker, V1's result, what is decided and the next step. **4.4:** the built-ins against Hibernate Validator, with the nineteen deviations as a proposal (Q-V17) and the shortest decimal. **9.2:** RR-V7 (per-class reach on Scala.js) and RR-V8 (a cheaper first decode of a class). **10.2, 10.3:** V1's native image and size, the platform differences of `Double.toString`, `Float.toString` and `java.util.stream`, the reach measured. **13.4, 13.6:** V1's metadata figures and its closure-free cold path; where the core raises each diagnostic. **15:** R-V7, R-V11, A-V6 (not met), A-V8 (partly met), Q-V16 to Q-V18, 15.4. **17.1, 17.2:** V1 built, with its result; the suite as built. **Appendices:** E-V32 to E-V35; sources |
| 0.6 | 2026-12-04 | The owner's decisions on draft 0.5 applied: Q-V16 to Q-V18 accepted as recommended, recorded in 15.3. V1 is accepted with its measured size (+97,721 B gzipped) and `Booking`'s cold time (medians of 8.7 and 11.0 ms). RR-V7 and RR-V8 are requested from Reflection. The budgets of Q-V15 and A-V8 stay, measured again when Reflection delivers. The deviations of 4.4 are decided (Q-V17). **Header, section 1:** status, what is decided, the next step. **4.4, 9.2, 10.3, 15.2, 15.3, 17.1:** the decisions. On a further decision of the owner that day, the two other [D]s of draft 0.5 are accepted too: the shortest decimal (4.4) and the cold path without closures (13.4). Every decision of the draft is accepted |
| 0.7 | 2026-12-04 | Phase V2's result folded in (17.1; evidence E-V36 to E-V40; `docs/v2/report.md`). Decisions up to draft 0.6 are unchanged; Q-V19 is a proposal until the owner decides it. **Header, reading guide, section 1:** status, the Builds-on line, E-V36 to E-V40 in the [V] marker, V2's result and the next step. **8.3:** the generator, the resource that names a catalog, `PropertiesCatalog` as built. **9.2:** RR-V1 requested, with the include list's result and Reflection's draft revision 14. **10.3:** V111's rules and their oracle. **12.4:** `acceptsDeclared`. **13.1 to 13.3, 13.6:** the check, the plugin and the discovery scope as built; the include list replaced by V201 over TASTy. **15.1:** R-V2. **15.3:** Q-V19. **15.4:** RR-V1 requested. **17.1:** V2 done. **Appendix A:** E-V36 to E-V40 |
| 0.8 | 2026-12-04 | The owner's decision on draft 0.7 applied: Q-V19 accepted as recommended, recorded in 15.3. Until RR-V1 lands, V201 over the module's TASTy replaces the include list, as V2 built it. **Header, section 1:** status, the decision, the next step. **13.3:** the replacement decided. **15.1:** R-V2. **15.3:** Q-V19's decision, and Q-V2's include list noted as replaced. **17.1:** V2's row. Every decision of this draft is accepted |
| 0.9 | 2026-12-05 | Phase V3's result folded in (17.1; evidence E-V41 to E-V44; `docs/v3/report.md`). Decisions up to draft 0.8 are unchanged; Q-V20 and the [D]s marked "phase V3" are proposals until the owner decides them. **Header, reading guide, section 1:** status, date, the Builds-on line, E-V41 to E-V44 in the [V] marker, V3's result and the next step. **4.4:** `@Email`, the temporal constraints, `@URL` (`RegexpURLValidator` not ported), the check digits, `@Normalized` (the assumption verified), the durations; V3's vectors against Hibernate; the IDNA with its documented differences (Q-V20). **6.6:** a default for an extension key. **8.2:** `MessageFragment`. **10.3:** scala-java-time's gaps, `java.text.Normalizer`, the default clock without the time-zone database. **11.1:** `-time` without a formatter or `java.time` code for `@GreaterThan` and `@LessThan`; the modules' catalogs. **12.4:** `ValueFormatter`, `ClockProvider`, the SPI's additions. **15.1, 15.2:** R-V11 and A-V6 with V3's size. **15.3:** Q-V20. **17.1, 17.2:** V3 done; the suite as built. **Appendices:** E-V41 to E-V44; sources |
| 0.10 | 2026-12-05 | The owner's decision on draft 0.9 applied: Q-V20 accepted as recommended, recorded in 15.3. The core's IDNA stays as V3 built it, on every platform, with its eleven differences from the JDK documented. **Header, section 1:** status, the decision, the next step. **4.4:** the IDNA decided. **15.3:** Q-V20's decision. **17.1:** V3's row. Then, on a further decision of the owner that day, every [D] of draft 0.9 accepted: the four additions to the core (6.6, 8.2, 4.4, 12.4), `-time` without a formatter (11.1), its default clock on Scala.js without the time-zone database (10.3), `RegexpURLValidator` not ported and no `java.util.Date` or `Calendar` for the temporal constraints (4.4). **8.5:** made to agree with 11.1 and 12.4: the default formatter, not `-time`, writes dates in ISO form. Every decision of this draft is accepted |
| 0.11 | 2026-12-05 | The siblings' answers to Validation's briefs folded in (`docs/siblings/2026-12-05.md`); no decision changed. **Header, section 1:** status, the Builds-on line, the next step. **9.2:** Reflection's answer: 1.0.0 to build on, RR-V1 to RR-V8 additive for 1.x. **9.3:** Property's answer and its precisions of the API. **9.4:** CDI's answer: proxy shapes for the synthetic beans, a new publish. **17.1:** the prerequisites of V4 and V5. **Appendix B:** the record. Every decision of this draft is accepted |
| 0.12 | 2026-12-05 | Validation moved to Reflection 1.0.0-SNAPSHOT at the owner's word (evidence E-V45 to E-V47; `docs/reflection-1.0/report.md`); no decision changed. **Header, reading guide, section 1:** status, the Builds-on line, E-V45 to E-V47 in the [V] marker, the result on 1.0 and the next step. **9.2:** Reflection 1.0 as built on, and what the scripted tests and the cold runs show for RR-V1, RR-V2 and RR-V8. **15.1, 15.2:** R-V11, A-V6 and A-V8 with the values on 1.0. **17.1:** the prerequisite "Validation on Reflection 1.0" of V4 and V5 met. **Appendices:** E-V45 to E-V47; the report. Then, the same day, Property's publication: the header, section 1, 9.3 and V4's row in 17.1. Every decision of this draft is accepted |
| 0.13 | 2026-12-05 | Release preparation for 1.0: 1.0 holds V1 to V3, V4 and V5 follow in 1.x (17.1, the owner's decision); Reflection 1.0.0 instead of its snapshot; `version.sbt` at `1.0.0-SNAPSHOT`; POM metadata with MIT and Apache 2.0 (`LICENSE`, `LICENSE-APACHE-2.0`, `NOTICE.md`), sbt-pgp, `localStaging`, `publishAllLocal` and `publishAllSigned`, `scripts/publish-central.ps1`, `docs/release.md`, `CHANGELOG.md` |
| 0.14 | 2026-12-05 | Phase V4: `scala-ee-validation-property` (`PropertyValueAccess`, `LiveValidation`) and its suite `scala-ee-validation-property-tests` on the JVM and Node.js (9.3, 17.1); V4 is part of 1.0 by the owner's decision; `ValidatorImpl` exposes its engine to the package for the module |
| 0.15 | 2026-12-05 | Phase V5: `scala-ee-validation-cdi` (`ValidationExtension`, `ManagedValidators`, `ValidatorFactoryCustomizer`) and its suite `scala-ee-validation-cdi-tests` in CDI's test kit on the JVM and Node.js (9.4, 17.1); `@reflect` on `Validator` and `ValidatorFactory` for their client proxies |
| 0.16 | 2026-12-07 | Scala EE UI's XR-UI8, on the owner's word: **9.3** a change publishes only the fields it can change, `isValid` without gathering, `violations` kept from its first call; the suite checks every field against `validate` after each of its 400 random steps. **8.5** an `Int` prints its digits on every platform; the conformance suite checks it |
| 0.17 | 2026-12-08 | The compatibility checks of 1.0: **17.1** MiMa and TASTy-MiMa of the libraries (JVM rows both, Scala.js rows TASTy-MiMa) and the plugin against `project/compatibility-baselines.txt` (`scripts/verify-compatibility.sh`, `project/TastyMima.scala` as in Scala EE CDI), the internal packages and Reflection's generated code not API, the generated TASTy files kept in the described JARs, `PluginInfo` private with `String` versions; `docs/compatibility.md`; a CI workflow (`.github/workflows/ci.yml`), which passes once the family is on Maven Central; a positive and a negative run (E-V49). **15.4** XR-V1 verified by V4's suite (E-V48) |
| 0.18 | 2026-12-08 | Property's Q-P54, received on 2026-12-05, added as **Q-V21** (15.3) and decided by the owner as recommended (E-V50): validation 1.0 stays as it is; 1.1 adopts `PropertyPath` for dependencies and the `Path` of a violation, as an addition without a break, and then admits the path artifact under ADR-V08. **15.4** and **17.1** note it; nothing else changed |
| 0.19 | 2026-12-08 | **9.3** Holders in the build check and in rules (A-V2, the stack audit's F-AS7), in 1.0.0 at the owner's word: the check reads Property's holders as `PropertyValueAccess` does; `ValueAccess.valueClass` and V106 against it; `dependency` typed as the holder's value; V4's suite and the scripted test `holders`. The JARs of the core, `-time` and `-extras` carry the licence files (F-AS14) |
| 0.20 | 2026-12-08 | 1.1 begins on `master` with the Anjunar stack plan's A-V3, A-V5 and A-V6. **9.4** A `ValueAccess` bean reaches the factory (no customizer for `PropertyValueAccess.default`), and `LiveValidation` takes an injected `Validator`, CDI's client proxy, through `withFailFast`; V5's suite gains four checks (`live/*`, 24 on the JVM and Node.js), and depends on `-property`. **15.5** new: the family's requests to validation, XR-J1 (not needed), XR-UI4 (waits on UI's Q-UI8) and XR-UI7 (open, 1.1). **9.5** says how the mapper validates since its J4. **11.1** `-cdi` is built for the JVM and Scala.js, not as written "JVM, native image" |
| 0.21 | 2026-12-08 | Canonical paths, the Anjunar stack plan's A-V4 (Q-V21 as decided for 1.1, E-V51). **7.2** `Violation.propertyPath`, `withPropertyPath` and `Violations.at(path)`: the steps, the root, instance-free paths, outside equality, the cost. **5.4** `dependency(path)`. **9.1** the core's one exception to its dependency rule, `scala-ee-property-path`, and the scan's exemption of its package; **ADR-V08** amended. **15.3** Q-V21 built; **17.1** says so. **Appendix A** E-V51, with the size of the forms bundle measured again: +113,291 B gzipped, of which A-V4 is 2,028 B. **9.6** and V6 (17.1) say what the ORM built, which "does not exist yet" no longer fits (the stack audit's F-AS11) |
| 0.22 | 2026-12-08 | The first CI runs after the release read (E-V52). **10.2** `HijrahDate` needs a GraalVM that initialises `HijrahChronology` at build time; Oracle GraalVM 25.0.4 does not, and the native suite failed there. `.github/workflows/ci.yml` builds with Oracle GraalVM 25.3 (`version: '25.3'`) instead of the 25.0 line, and its header no longer says that the jobs fail at dependency resolution. **Appendix A** E-V52. |
| 0.23 | 2026-12-12 | The security review's VA-1 and VA-2 on the owner's word ("Bitte alles beheben"). Status. **4.4** What a value may cost. **8.4** The bounds of the caches and of a tag. E-V53 |
| 0.24 | 2026-12-12 | Reflection 1.1 (its RR-V1 met). **9.2** RR-V1. **13.3** V201 for what is kept out of the `Annotated` scope only |
