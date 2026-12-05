package com.anjunar.scalaee.validation.check

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}

/** The build check's program (ARCHITECTURE.md 13.1), run by `validationCheck` in a forked JVM over the module's class
  * path, the check's own JARs and, in the `Annotated` scope, the TASTy Inspector:
  *
  * {{{
  *   Main --module <id> [--report <file>] [--es <year>] [--locale <tag>] [--annotated <class directory> --classpath <path>]
  * }}}
  *
  * It prints one line per diagnostic (`Diagnostic.line`), then the summary V301, writes them to the report, and exits
  * with 0 without errors, 1 with errors, and 2 when it could not check at all.
  */
object Main:

  def parse(args: Seq[String]): Options =
    def go(rest: List[String], o: Options): Options = rest match
      case "--module" :: v :: tail    => go(tail, o.copy(module = v))
      case "--report" :: v :: tail    => go(tail, o.copy(report = Some(Paths.get(v))))
      case "--es" :: v :: tail        => go(tail, o.copy(esVersion = Some(v.toInt)))
      case "--locale" :: v :: tail    => go(tail, o.copy(defaultLocale = v))
      case "--annotated" :: v :: tail => go(tail, o.copy(annotated = Some(Paths.get(v))))
      case "--classpath" :: v :: tail =>
        go(tail, o.copy(classpath = v.split(java.io.File.pathSeparator).toSeq.filter(_.nonEmpty).map(Paths.get(_))))
      case Nil   => o
      case other => throw new IllegalArgumentException("unknown arguments: " + other.mkString(" "))
    val o = go(args.toList, Options(module = ""))
    if o.module.isEmpty then throw new IllegalArgumentException("--module is required")
    o

  /** V301 and the counts, one line. */
  def summary(r: Result, millis: Long): Diagnostic =
    Diagnostic(
      "V301",
      Severity.Info,
      "-",
      "summary",
      s"${r.classes} classes described, ${r.constrained} with constraints; ${r.constraints} constraints, ${r.cross} cross-property, " +
        s"${r.dependencies} dependencies; ${r.count(Severity.Error)} errors, ${r.count(Severity.Warning)} warnings, " +
        s"${r.count(Severity.Info)} infos, ${r.count(Severity.Hint)} hints; $millis ms"
    )

  def main(args: Array[String]): Unit =
    val t0 = System.nanoTime()
    // UTF-8 whatever the platform's encoding: the plugin reads the lines as UTF-8 (on Windows, `…` arrived as `?`).
    System.setOut(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8))
    val code =
      try
        val options = parse(args.toSeq)
        val result  = new Checker(options, getClass.getClassLoader).run()
        val millis  = (System.nanoTime() - t0) / 1000000
        val lines   = (result.diagnostics :+ summary(result, millis)).map(_.line)
        lines.foreach(println)
        options.report.foreach { file =>
          Option(file.getParent).foreach(Files.createDirectories(_))
          Files.writeString(file, lines.mkString("", "\n", "\n"), StandardCharsets.UTF_8)
        }
        if result.count(Severity.Error) > 0 then 1 else 0
      catch
        case e: Throwable =>
          println(s"crash validationCheck could not check the module: $e")
          e.printStackTrace(System.out)
          2
    System.out.flush()
    System.exit(code)
