package com.anjunar.scalaee.validation.regex

import com.anjunar.scalaee.validation.check.RegexGate

/** For each case: whether java.util.regex compiles it, and the gate's verdict. */
object Gate:
  def main(args: Array[String]): Unit =
    for ((regexp, flags), i) <- Corpus.cases.zipWithIndex do
      val jvm =
        try { java.util.regex.Pattern.compile(regexp, flags); "ok" }
        catch case e: Exception => "fail"
      val verdict = RegexGate.verdict(regexp, flags) match
        case RegexGate.Verdict.Supported(es, because) => s"es$es ${because.mkString("; ")}"
        case RegexGate.Verdict.Unsupported(reason)    => s"never $reason"
      println(s"gate $i jvm=$jvm $verdict")
