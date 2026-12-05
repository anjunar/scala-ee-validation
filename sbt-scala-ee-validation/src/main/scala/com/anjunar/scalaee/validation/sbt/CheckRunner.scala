package com.anjunar.scalaee.validation.sbt

import _root_.sbt.*
import _root_.sbt.util.Logger

import java.io.{BufferedReader, InputStreamReader}
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.security.MessageDigest
import scala.jdk.CollectionConverters.*

/** Runs the build check's program in a forked JVM (13.1), unless nothing it reads changed since its last run without
  * errors.
  */
private[sbt] object CheckRunner:

  final val MainClass = "com.anjunar.scalaee.validation.check.Main"

  def run(
      label: String,
      javaHome: Option[File],
      javaOptions: Seq[String],
      classpath: Seq[File],
      args: Vector[String],
      report: File,
      workDir: File,
      log: Logger
  ): File =
    val javaBin     = javaHome.map(_ / "bin" / "java").getOrElse(file(sys.props("java.home")) / "bin" / "java")
    val command     = javaOptions ++ Seq("-cp", classpath.map(_.getAbsolutePath).mkString(java.io.File.pathSeparator), MainClass) ++ args
    val fingerprint = fingerprintOf(javaBin.getPath +: command, classpath)
    val stamp       = workDir / (report.getName + ".ok")
    if report.isFile && stamp.isFile && IO.read(stamp) == fingerprint then
      log.info(s"validationCheck[$label]: up to date, $report")
      report
    else
      IO.delete(stamp)
      // An argument file (`java @file`): a module's class path is longer than Windows allows on a command line.
      val argFile = workDir / (report.getName + ".args")
      IO.write(argFile, command.map(quote).mkString("\n"))
      val t0      = System.nanoTime()
      val process = new ProcessBuilder(javaBin.getPath, "@" + argFile.getAbsolutePath).redirectErrorStream(true).start()
      val reader  = new BufferedReader(new InputStreamReader(process.getInputStream, StandardCharsets.UTF_8))
      val lines   = Iterator.continually(reader.readLine()).takeWhile(_ != null).toVector
      val exit    = process.waitFor()
      val ms      = (System.nanoTime() - t0) / 1000000
      lines.foreach { l =>
        if l.startsWith("error ") || l.startsWith("crash ") then log.error(l)
        else if l.startsWith("warning ") then log.warn(l)
        else log.info(l)
      }
      val errors = lines.count(_.startsWith("error "))
      exit match
        case 0 =>
          IO.write(stamp, fingerprint)
          log.info(s"validationCheck[$label]: no errors, in $ms ms (forked JVM); $report")
          report
        case 1 =>
          // MessageOnlyException: sbt shows the message without a stack trace; the diagnostics are above.
          throw new MessageOnlyException(s"validationCheck[$label]: $errors errors (13.6), in $ms ms; $report")
        case other =>
          throw new MessageOnlyException(s"validationCheck[$label]: the check could not run (exit code $other); see the lines above")

  /** A quoted argument of a `java @file` argument file: backslashes and quotes escaped. */
  private def quote(s: String): String = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

  /** SHA-1 of the command and of every file on the class path, by name, size and modification time. */
  private def fingerprintOf(command: Seq[String], classpath: Seq[File]): String =
    val md = MessageDigest.getInstance("SHA-1")
    def add(s: String): Unit = md.update((s + "\n").getBytes(StandardCharsets.UTF_8))
    command.foreach(add)
    classpath.foreach { entry =>
      if entry.isDirectory then
        val stream = Files.walk(entry.toPath)
        try
          stream.iterator().asScala.filter(Files.isRegularFile(_)).map(p => entry.toPath.relativize(p).toString).toVector.sorted.foreach { rel =>
            val f = entry / rel
            add(s"$rel ${f.length} ${f.lastModified}")
          }
        finally stream.close()
      else add(s"${entry.getAbsolutePath} ${entry.length} ${entry.lastModified}")
    }
    md.digest().map(b => f"$b%02x").mkString
