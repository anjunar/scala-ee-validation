package com.anjunar.scalaee.validation.time.internal

import java.time.{Clock, DateTimeException, ZoneOffset}
import scala.scalajs.js

/** The clock of `ClockProvider.System` on Scala.js: the system clock in the default zone. scala-java-time knows a named
  * zone only with scala-java-time-tzdb linked, which `-time` does not require: without it, a default zone other than
  * UTC (`Europe/Berlin`) throws `ZoneRulesException` (docs/v3/report.md, spike `spikes/time-tzdb`). Then the clock
  * takes the zone's current offset from `js.Date`, which gives the same date and time now, and keeps doing so.
  */
private[time] object SystemClock:
  private var named = true

  def apply(): Clock =
    if named then
      try return Clock.systemDefaultZone()
      catch case _: DateTimeException => named = false
    Clock.system(ZoneOffset.ofTotalSeconds(-new js.Date().getTimezoneOffset().toInt * 60))
