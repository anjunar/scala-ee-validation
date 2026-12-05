package com.anjunar.scalaee.validation.check

/** The severities of 13.6; a hint is V111's where a module has no Scala.js target. */
enum Severity(val label: String):
  case Error   extends Severity("error")
  case Warning extends Severity("warning")
  case Info    extends Severity("info")
  case Hint    extends Severity("hint")

/** One diagnostic of 13.6 at a source position from Reflection's positions resource (`-` where there is none). */
final case class Diagnostic(code: String, severity: Severity, position: String, subject: String, message: String):
  /** `error V104 src/main/scala/app/Form.scala:5:7 app.Form.count: …`: one line, as the report and the plugin print it. */
  def line: String = s"${severity.label} $code $position $subject: ${message.linesIterator.map(_.trim).mkString(" ")}"
