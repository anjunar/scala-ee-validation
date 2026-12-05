package com.anjunar.scalaee.validation.internal.validators

import java.math.BigDecimal as JBigDecimal

/** The shortest decimal that rounds to a `Double` or a `Float`, as the JDK's `Double.toString` and `Float.toString`
  * choose it (JDK 19 and later): how Hibernate Validator reads floating point for `@Digits` and against a decimal bound
  * (ARCHITECTURE.md 4.4). On the JVM the JDK's own; Scala.js computes the same (8.5, 10.3).
  */
private[validation] object Shortest:
  def double(d: Double): JBigDecimal = JBigDecimal.valueOf(d)
  def float(f: Float): JBigDecimal   = new JBigDecimal(java.lang.Float.toString(f))
