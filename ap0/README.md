# AP0: proof of concept

The proof of concept of `docs/ARCHITECTURE.md`, section 16. Its results are in [`docs/ap0/report.md`](../docs/ap0/report.md), and the outputs behind them, with commands, are in [`docs/ap0/evidence/`](../docs/ap0/evidence/README.md).

This is a prototype, not the product (16.1). None of it is reused without review.

| Project | What it is |
|---|---|
| `coreJvm`, `coreJs` | The engine, the built-in constraints and the SPIs (`core/src`) |
| `suiteJvm`, `suiteJs` | The conformance suite (`ap0.suite.Suite`) and the three anjunar classes re-expressed (`Anjunar.scala`). Its main class also runs as a native image |
| `oracle` | anjunar's classes and class-level validators under Hibernate Validator 9.1.4.Final (`ap0.oracle.Oracle`) |
| `bench` | X2 (`ap0.bench.X2`), X5 (`Bench`, `Cold`, `Profile`) and `NotBlankCheck`. Hibernate is a dependency of `oracle` and `bench` only |
| `sizeBaseJvm`, `sizeBaseJs`, `sizeCoreJvm`, `sizeCoreJs` | The size measurement: a form described by Reflection, then also validated |

Shared sources: `fixtures/` (the X2 data, compiled into `suite` and `oracle`) and `size/{base,core}/src`. `project/CatalogGen.scala` generates the message catalogs from `suite/src/main/messages`. `tools/` holds two Python scripts for the evidence.

Requirements:
* sbt 2.1.2 and a JDK 25;
* Node.js, for the Scala.js projects;
* GraalVM's `native-image`, for the native images;
* `sbt-scala-ee-reflection` 0.1.0-SNAPSHOT in the local Ivy repository.

```sh
sbt suiteJvm/run suiteJs/run          # X1 on the JVM and Node.js
sbt "bench/runMain ap0.bench.X2"       # X2
sbt "bench/runMain ap0.bench.Bench"    # X5 (several minutes)
sbt writeClasspath                     # class paths for native-image, in target/native-cp*.txt
```
