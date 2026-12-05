# RR-V1 — request to Scala EE Reflection: member annotations make roots in the `Annotated` scope

| | |
|---|---|
| From | Scala EE Validation, phase V2 (`docs/v2/report.md`; ARCHITECTURE.md 9.2, Q-V2) |
| To | Scala EE Reflection, owner of `reflectionScope` (Reflection's ARCHITECTURE.md 9.1, ADR-018) |
| Date | 2026-12-04 |
| Measured against | Reflection r13 (`0edbb13`), the version Validation builds on; Reflection's draft r14 read as well |
| Status | Requested. Nothing in Reflection was changed by Validation. |

## The request

In `reflectionScope := ReflectionScope.Annotated`, make a class a root also when one of its members carries an annotation
whose class reaches `@reflect` (through the same chain of meta-annotations as a class-level annotation): a constructor
parameter, a `val` or `var`, a `def`, or a type argument of a member's type (`List[String @NotBlank]`). The class then
brings its signature closure as any other root does.

## Why

A class whose constraints are all on its properties is the common case of Bean Validation:

```scala
final case class Person(@NotBlank name: String, @Min(0) age: Int)
```

In the `Annotated` scope of r13 such a class is not described: the roots are classes that carry `@reflect`, or an
annotation whose class reaches it, on the class itself or inherited from a base class; annotations on members do not
count. Validation cannot validate a class that has no descriptor. The user sees no error at build time from
Reflection (R122 is an info), and at run time `validate` throws, because the class is unknown (E-V10).

## What Validation tried instead, and why it does not work

ARCHITECTURE.md 13.3 planned an include list until RR-V1 lands: the plugin would add the classes with property
constraints to `reflectionInclude` (Q-V2). Phase V2 measured that it cannot work (spike `spikes/annotated-include/`,
output in `docs/v2/evidence/`):

1. `reflectionInclude` **admits** classes; it does not make them roots. With `reflectionScope := Annotated` and
   `reflectionInclude := Seq("app.Plain", …)`, the class `Plain(@Check val name: String)` is still outside the selection
   (R122 lists it) and the registry does not describe it. Under `All` it is described.
2. A list computed by the plugin would have to come from the compiled classes, but `reflectionInclude` is a setting,
   and a setting cannot depend on a task's output in sbt.

The only ways for a user today are a `@reflect` (or a framework annotation that carries it) on each validated class,
or `reflectionScope := All`, Reflection's default.

## What Validation does until RR-V1 lands

The build check finds every class that has a constraint and no descriptor, by reading the module's TASTy with the
TASTy Inspector that Reflection already resolves, and reports it as V201, an error at the position of the class, with
the remedy: `@reflect` on the class, or `reflectionScope := ReflectionScope.All` (proposed to the owner as Q-V19).
Scripted test `validation/diagnostics`, project `v201a`. When RR-V1 lands, the same project passes without the
marker, and V201 stays for classes that remain outside the selection by `reflectionExclude` or `@unreflected`.

## Notes for Reflection

* Draft r14 adds, as roots, the classes that inherit `@reflect` from a base class or trait of any module. That answers
  the second half of E-V10 (a class extending a `@reflect` trait is not described); member annotations are still not
  roots in r14.
* Validation's constraint classes carry `@reflect`, so the chain from a member annotation to `@reflect` has one link.
* A test in Reflection's terms: the scripted test `scope-annotated` with a class that has only an annotated constructor
  parameter, expecting it described, and one with only an annotated `def`, likewise.
