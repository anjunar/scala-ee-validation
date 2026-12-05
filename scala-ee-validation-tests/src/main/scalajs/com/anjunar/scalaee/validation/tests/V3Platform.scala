package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.validation.Validator
import V3Corpus.Case

// Scala.js has neither java.text.Normalizer nor JapaneseDate (ARCHITECTURE.md 4.4, 10.3): no cases of its own. The
// JVM's V3Platform has @Normalized and JapaneseDate.

object V3Platform:
  val name = "js"

  val cases: Vector[Case] = Vector.empty

  def verdict(v: Validator, c: Case, input: Any): Boolean =
    throw new UnsupportedOperationException(s"${c.key}: not on Scala.js")
