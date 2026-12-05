package com.anjunar.scalaee.validation

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.spi.AbstractValidator

import scala.annotation.StaticAnnotation

/** The meta-annotation that makes an annotation class a constraint and names its validators (ARCHITECTURE.md 4.1,
  * 4.2). The validators are stable objects; the first whose value class accepts a value checks it.
  */
@reflect final class Constraint(val validatedBy: Array[AbstractValidator] = Array()) extends StaticAnnotation

/** Cascades into the property's value: an object, the content of an `Option`, the elements of a collection or the
  * values of a map (6.3). Not a constraint.
  */
@reflect final class Valid() extends StaticAnnotation

/** On a composed constraint: report one violation with the composed constraint's message instead of one per failing
  * composing constraint (4.3).
  */
@reflect final class ReportAsSingleViolation() extends StaticAnnotation

/** On a constructor parameter of a composed constraint: the parameter's value replaces the attribute `name` of the
  * composing constraint of class `constraint` (4.3).
  */
@reflect final class OverridesAttribute(val constraint: Class[?], val name: String) extends StaticAnnotation

/** On a group trait: the trait is a sequence of the groups `value`, validated in order until one fails (4.5). */
@reflect final class GroupSequence(val value: Array[Class[?]]) extends StaticAnnotation

/** The group of every constraint that names none (4.5). */
trait Default
