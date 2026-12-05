package com.anjunar.scalaee.validation.regex

/** For each case: whether Scala.js's java.util.regex compiles it at the ECMAScript version this program links for. */
object Oracle:
  def main(args: Array[String]): Unit =
    for ((regexp, flags), i) <- Corpus.cases.zipWithIndex do
      val result =
        try { java.util.regex.Pattern.compile(regexp, flags); "ok" }
        catch case e: Throwable => s"fail ${e.getClass.getName}: ${String.valueOf(e.getMessage).linesIterator.nextOption().getOrElse("")}"
      println(s"js $i $result")
