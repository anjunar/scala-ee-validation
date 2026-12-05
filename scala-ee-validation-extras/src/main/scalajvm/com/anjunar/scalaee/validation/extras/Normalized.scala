package com.anjunar.scalaee.validation.extras

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.Constraint
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}

import java.text.Normalizer

import scala.annotation.StaticAnnotation

// JVM and native image only (ARCHITECTURE.md 4.4): Scala.js does not provide java.text.Normalizer, so this file is in
// the JVM's sources of -extras, and the constraint does not exist on Scala.js. Hibernate Validator 9.1.4's
// NormalizedValidator, ported (Apache 2.0; see NOTICE.md).

/** The value is in Unicode normalization form `form` (`java.text.Normalizer.isNormalized`). */
@reflect @Constraint(validatedBy = Array(NormalizedValidator))
final class Normalized(
    val form: Normalizer.Form = Normalizer.Form.NFC,
    val message: String = "{scalaee.validation.Normalized.message}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object NormalizedValidator extends ConstraintValidator[Normalized, CharSequence]:
  def isValid(value: CharSequence, c: Normalized, context: ConstraintContext): Boolean = Normalizer.isNormalized(value, c.form)
