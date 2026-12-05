package com.anjunar.scalaee.validation.time.internal

import java.time.Clock

/** The clock of `ClockProvider.System` on the JVM and in a native image: the system clock in the default zone. */
private[time] object SystemClock:
  def apply(): Clock = Clock.systemDefaultZone()
