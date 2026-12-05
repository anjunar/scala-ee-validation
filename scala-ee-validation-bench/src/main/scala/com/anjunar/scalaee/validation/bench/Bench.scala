package com.anjunar.scalaee.validation.bench

import com.anjunar.scalaee.validation.tests.{Anjunar, Data}
import com.anjunar.scalaee.reflection.Reflection
import com.anjunar.scalaee.validation.{CrossPropertyMode, ValidatorFactory}

import java.util.Locale
import scala.jdk.CollectionConverters.*

/** The measurements of X5 (ARCHITECTURE.md 16.3), on the JVM, in one forked JVM with -Xms1g -Xmx1g:
  *
  *   - metadata build per class, cold: each class first in a fresh JVM (Reflection's registry and the factory started
  *     before), and the others after it in the same JVM;
  *   - metadata build per class, warm: a new factory per build, after warm-up;
  *   - `validate` at steady state against Hibernate Validator 9.1 on equivalent models.
  *
  * A plain harness, not JMH, on a desktop machine with other load: both sides warmed up for 3 s each, then 20 rounds
  * of 500 ms, ours and Hibernate's alternating, so that a disturbance hits both; reported are the medians of the rounds'
  * ns/op and the median of the 20 per-pair ratios. Results feed a volatile sink.
  */
object Bench:
  @volatile var sink: Int = 0

  def ms(ns: Double): String = String.format(Locale.ROOT, "%.2f", ns / 1e6)
  def ns(ns: Double): String = String.format(Locale.ROOT, "%.0f", ns)

  def median(xs: Seq[Double]): Double =
    val s = xs.sorted
    if s.size % 2 == 1 then s(s.size / 2) else (s(s.size / 2 - 1) + s(s.size / 2)) / 2

  /** ns per call over a round of `roundMs`. */
  def round(roundMs: Long)(body: () => Int): Double =
    var acc  = 0
    var n    = 0L
    val t0   = System.nanoTime()
    val stop = t0 + roundMs * 1000000L
    while System.nanoTime() < stop do
      var i = 0
      while i < 100 do { acc += body(); i += 1 }
      n += 100
    sink += acc
    (System.nanoTime() - t0).toDouble / n

  /** Both sides at steady state, alternating: (ours' rounds, Hibernate's rounds), in ns/op. */
  def paired(warmupMs: Long = 3000, rounds: Int = 20, roundMs: Long = 500)(ours: () => Int, hv: () => Int): (Seq[Double], Seq[Double]) =
    round(warmupMs)(ours)
    round(warmupMs)(hv)
    val pairs = (1 to rounds).map(_ => (round(roundMs)(ours), round(roundMs)(hv)))
    (pairs.map(_._1), pairs.map(_._2))

  private val ourClasses = Vector("bench.BBooking", "tests.Booking", "tests.ScheduleEvent", "tests.GroupTerms", "tests.RequirementDraft").map("com.anjunar.scalaee.validation." + _)
  private val hvClasses  = Vector("HBooking", "ScheduleEvent", "GroupTerms", "RequirementDraft").map("com.anjunar.scalaee.validation.bench." + _)

  /** The descriptor `preload` takes. */
  def descriptor(cls: Class[?]): com.anjunar.scalaee.reflection.ClassDescriptor[?] =
    Reflection.registry.forClass(cls.asInstanceOf[Class[Any]]).getOrElse(sys.error(s"${cls.getName} is not described"))

  /** Runs `Cold` in a fresh JVM with this JVM's class path and prints what it prints. */
  private def fork(args: String*): Unit =
    val java = ProcessHandle.current().info().command().orElse("java")
    val cmd  = Vector(java, "-Xms1g", "-Xmx1g", "-cp", System.getProperty("java.class.path"), "com.anjunar.scalaee.validation.bench.Cold") ++ args
    val p    = new ProcessBuilder(cmd.asJava).redirectErrorStream(true).start()
    val out  = new String(p.getInputStream.readAllBytes())
    p.waitFor()
    out.linesIterator.filter(_.startsWith("cold ")).foreach(println)

  def main(args: Array[String]): Unit =
    val parts = if args.isEmpty then Set("cold", "warm", "steady") else args.toSet
    println(s"bench java ${System.getProperty("java.version")} ${System.getProperty("java.vm.name")} cpus=${Runtime.getRuntime.availableProcessors}")

    // -------------------------------------------------------------------------------------------------------------
    // Metadata, cold: each class first in a fresh JVM (three JVMs per class), then all in one JVM

    if parts("cold") then
      for _ <- 1 to 3 do
        ourClasses.foreach(c => fork("ours", c))
        hvClasses.foreach(c => fork("hv", c))
        fork("ours" +: ourClasses*)
        fork("hv" +: hvClasses*)

    // -------------------------------------------------------------------------------------------------------------
    // Metadata, warm: a new factory per build

    if parts("warm") then warm()
    if parts("steady") then steadyState()
    println(s"sink $sink")

  private def warm(): Unit =
    for c <- ourClasses do
      val cls = Class.forName(c)
      val d   = descriptor(cls)
      (1 to 300).foreach(_ => ValidatorFactory.builder.build().preload(d))
      val times = (1 to 300).map { _ =>
        val f  = ValidatorFactory.builder.build()
        val t0 = System.nanoTime()
        f.preload(d)
        (System.nanoTime() - t0).toDouble
      }
      println(s"warm ours ${cls.getSimpleName} median ${ms(median(times))} ms")
    for c <- hvClasses do
      val cls = Class.forName(c)
      val fs  = (1 to 60).map(_ => Oracle.validator())
      fs.take(30).foreach(_.getConstraintsForClass(cls))
      val times = fs.drop(30).map { v =>
        val t0 = System.nanoTime()
        v.getConstraintsForClass(cls)
        (System.nanoTime() - t0).toDouble
      }
      println(s"warm hv ${cls.getSimpleName} median ${ms(median(times))} ms")

  // ---------------------------------------------------------------------------------------------------------------
  // validate at steady state

  private def steadyState(): Unit =
    val ours   = ValidatorFactory.builder.build().validator
    val hv     = Oracle.validator()
    val hValid = Fixtures.hv(Fixtures.valid)
    val hBad   = Fixtures.hv(Fixtures.invalid)
    println(s"check ours valid=${ours.validate(Fixtures.valid).size} invalid=${ours.validate(Fixtures.invalid).size}; hv valid=${hv.validate(hValid).size} invalid=${hv.validate(hBad).size}")

    val draft  = Data.drafts.find(_.name == "rd-valid").get
    val terms  = Data.terms.find(_.name == "gt-many").get
    val event  = Data.events.find(_.name == "se-all").get
    val cases: Vector[(String, () => Int, () => Int)] = Vector(
      ("booking-valid", () => ours.validate(Fixtures.valid).size, () => hv.validate(hValid).size),
      ("booking-invalid", () => ours.validate(Fixtures.invalid).size, () => hv.validate(hBad).size),
      ("draft-valid", { val d = Anjunar.draft(draft); () => ours.validate(d).size }, { val d = Oracle.draft(draft); () => hv.validate(d).size }),
      ("terms-invalid", { val t = Anjunar.terms(terms); () => ours.validate(t).size }, { val t = Oracle.terms(terms); () => hv.validate(t).size }),
      ("event-invalid", { val e = Anjunar.event(event); () => ours.validate(e).size }, { val e = Oracle.event(event); () => hv.validate(e).size })
    )
    for (name, o, h) <- cases do
      val (oRounds, hvRounds) = paired()(o, h)
      val ratio               = median(oRounds.zip(hvRounds).map(_ / _))
      println(
        s"steady $name ours ${ns(median(oRounds))} ns/op hv ${ns(median(hvRounds))} ns/op ratio ${String.format(Locale.ROOT, "%.2f", ratio)} " +
          s"(rounds ours ${oRounds.map(ns).mkString(",")}; hv ${hvRounds.map(ns).mkString(",")})"
      )

/** One cold measurement: builds the metadata of the classes in the order given, in this fresh JVM. */
object Cold:
  def main(args: Array[String]): Unit =
    val classes = args.toVector.drop(1).map(Class.forName)
    args(0) match
      case "ours" =>
        val t0  = System.nanoTime()
        val reg = Reflection.registry
        val t1  = System.nanoTime()
        val f   = ValidatorFactory.builder.build()
        val t2  = System.nanoTime()
        if classes.size > 1 then println(s"cold ours start registry ${Bench.ms((t1 - t0).toDouble)} factory ${Bench.ms((t2 - t1).toDouble)} ms")
        classes.zipWithIndex.foreach { (c, i) =>
          val s = System.nanoTime()
          val d = reg.forClass(c.asInstanceOf[Class[Any]]).get
          val m = System.nanoTime()
          f.preload(d)
          val e = System.nanoTime()
          println(
            s"cold ours ${if i == 0 then "first" else "next"} ${c.getSimpleName} ${Bench.ms((e - s).toDouble)} ms " +
              s"(descriptor ${Bench.ms((m - s).toDouble)}, metadata ${Bench.ms((e - m).toDouble)})"
          )
        }
      case "hv" =>
        val t = System.nanoTime()
        val v = Oracle.validator()
        if classes.size > 1 then println(s"cold hv factory ${Bench.ms((System.nanoTime() - t).toDouble)} ms")
        classes.zipWithIndex.foreach { (c, i) =>
          val t0 = System.nanoTime()
          v.getConstraintsForClass(c)
          println(s"cold hv ${if i == 0 then "first" else "next"} ${c.getSimpleName} ${Bench.ms((System.nanoTime() - t0).toDouble)} ms")
        }

/** Exit criterion X2: the suite's re-expressed classes against Hibernate Validator over the originals. */
object X2:
  def main(args: Array[String]): Unit =
    val always = Anjunar.lines(ValidatorFactory.builder.crossProperty(CrossPropertyMode.Always).build().validator)
    val skip   = Anjunar.lines(ValidatorFactory.builder.build().validator)
    val hv     = Oracle.lines(Oracle.validator())
    val fixtures = Data.events.size + Data.terms.size + Data.drafts.size
    val failing  = hv.map(_.takeWhile(_ != ' ')).distinct.size
    println(s"x2 fixtures=$fixtures failing=$failing passing=${fixtures - failing} hibernate=${hv.size} ours-always=${always.size} ours-default=${skip.size}")
    hv.diff(always).foreach(l => println(s"x2 only-hibernate $l"))
    always.diff(hv).foreach(l => println(s"x2 only-ours $l"))
    println(if hv == always then "x2 IDENTICAL (CrossPropertyMode.Always)" else "x2 DIFFERENT (CrossPropertyMode.Always)")
    hv.diff(skip).foreach(l => println(s"x2 skipped-by-default $l"))
    skip.diff(hv).foreach(l => println(s"x2 only-default $l"))

/** For a profiler: validates one benchmark case in a loop for `seconds` (default 20); `metadata <class>` builds the
  * metadata of one class with a new factory each time instead, for `Booking`'s composition path (17.1); `cold <first>
  * <second>` builds two classes once each in this fresh JVM, with a pause between them, so that a sampling profiler
  * can tell the second, cold build apart (A-V8).
  */
object Profile:
  def main(args: Array[String]): Unit =
    if args.headOption.contains("cold") then
      // A cold build of args(2) after args(1), in this fresh JVM, with a pause between them: a profiler that samples
      // this JVM sees the second build as the samples after the pause (A-V8, 17.1).
      val f = ValidatorFactory.builder.build()
      f.preload(Bench.descriptor(Class.forName(args(1))))
      Thread.sleep(300)
      val t0 = System.nanoTime()
      f.preload(Bench.descriptor(Class.forName(args(2))))
      println(s"profile cold ${args(2)} ${Bench.ms((System.nanoTime() - t0).toDouble)} ms")
      return
    if args.headOption.contains("metadata") then
      val d   = Bench.descriptor(Class.forName(args.lift(1).getOrElse("com.anjunar.scalaee.validation.tests.Booking")))
      val end = System.nanoTime() + args.lift(2).map(_.toLong).getOrElse(20L) * 1000000000L
      var n   = 0
      while System.nanoTime() < end do
        ValidatorFactory.builder.build().preload(d)
        n += 1
      println(s"profile metadata done $n")
      return
    val ours  = ValidatorFactory.builder.build().validator
    val value: AnyRef = args.headOption.getOrElse("booking-invalid") match
      case "booking-valid" => Fixtures.valid
      case "draft-valid"   => Anjunar.draft(Data.drafts.find(_.name == "rd-valid").get)
      case "terms-invalid" => Anjunar.terms(Data.terms.find(_.name == "gt-many").get)
      case _               => Fixtures.invalid
    val end = System.nanoTime() + args.lift(1).map(_.toLong).getOrElse(20L) * 1000000000L
    var acc = 0
    while System.nanoTime() < end do
      var i = 0
      while i < 1000 do { acc += ours.validate(value).size; i += 1 }
    Bench.sink += acc
    println(s"profile done $acc")
