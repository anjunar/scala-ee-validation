package com.anjunar.scalaee.validation.time

import java.time.LocalDate

// Runs -time's own Scala.js SystemClock (compiled from scala-ee-validation-time/src/main/scalajs as it is), without
// scala-java-time-tzdb: the clock it gives, and today by it, twice (the second call takes the remembered fallback).
object FallbackMain:
  def main(args: Array[String]): Unit =
    for i <- 1 to 2 do
      val c = internal.SystemClock()
      println(s"SystemClock() #$i: $c, today ${LocalDate.now(c)}")
