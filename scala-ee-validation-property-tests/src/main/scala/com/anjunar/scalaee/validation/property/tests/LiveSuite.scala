package com.anjunar.scalaee.validation.property.tests

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.property.path.{PropertyPath, each, eachValue}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.property.{LiveValidation, PropertyValueAccess}

import scala.util.Random

/** V4's suite (ARCHITECTURE.md 9.3, 17.1): one main program, run on the JVM and on Node.js. Prints one line per check
  * (`check ok <name>` or `check FAIL <name>: ...`) and a summary; throws if a check failed.
  *
  * A-V7: after every delivery, single changes and batches alike, the live violations equal those of one `validate`
  * call; a change re-runs the changed property's constraints and the cross-property constraints that depend on it,
  * nothing else.
  */
object LiveSuite:

  private var passed = 0
  private var failed = Vector.empty[String]

  def check(name: String)(cond: => Boolean, detail: => String = ""): Unit =
    val (ok, why) =
      try (cond, "")
      catch case e: Throwable => (false, s"${e.getClass.getName}: ${e.getMessage}")
    if ok then
      passed += 1
      println(s"check ok $name")
    else
      failed :+= name
      println(s"check FAIL $name: ${if why.nonEmpty then why else detail}")

  private val factory   = ValidatorFactory.builder.valueAccess(PropertyValueAccess.default).build()
  private val validator = factory.validator

  private def lines(vs: Seq[Violation]): Vector[String] =
    vs.toVector.map(v => s"${v.path.render} @${v.constraint.name} ${v.message}")

  /** The live violations against one `validate` call with the same mode. */
  private def same[T <: AnyRef](live: LiveValidation[T], mode: FailFast = FailFast.FirstPerProperty): (Boolean, String) =
    val expected = validator.withFailFast(mode).validate(live.target).all
    val actual   = live.violations.snapshot
    (lines(actual) == lines(expected) && actual.map(_.rootClass) == expected.map(_.rootClass),
     s"live ${lines(actual)} != validate ${lines(expected)}")

  private def agrees[T <: AnyRef](name: String, live: LiveValidation[T], mode: FailFast = FailFast.FirstPerProperty): Unit =
    lazy val r = same(live, mode)
    check(name)(r._1, r._2)

  def main(args: Array[String]): Unit =
    valueAccess()
    booking()
    rules()
    customer()
    unobservable()
    constructorParameters()
    paths()
    randomized()
    println(s"summary: $passed passed, ${failed.size} failed")
    if failed.nonEmpty then
      println(s"failed: ${failed.mkString(", ")}")
      throw new AssertionError(s"${failed.size} checks failed")

  // -------------------------------------------------------------------------------------------------------------------

  private def valueAccess(): Unit =
    val form = BookingForm()
    val vs   = validator.validate(form)
    check("access/values-not-holders")(lines(vs.all) == Vector("title @NotBlank must not be blank"), lines(vs.all).toString)
    form.title.set("x" * 11)
    check("access/size-of-value")(validator.validate(form).all.map(_.constraint.name) == Vector("Size"))
    val c = CustomerForm()
    c.tags.addAll(Seq("a", " ", "toolong", "b"))
    val tags = validator.validate(c).all.filter(_.path.render.startsWith("tags")).map(v => s"${v.path.render} @${v.constraint.name}")
    check("access/list-as-elements")(tags == Vector("tags @Size", "tags[1] @NotBlank", "tags[2] @Size"), tags.toString)
    c.quotas.put("a", -1)
    check("access/map-values")(validator.validate(c).all.exists(_.path.render == "quotas[a]"))
    check("access/plain-objects")(validator.validate(Plain("", List(1, 2))).size == 2)
    val default = ValidatorFactory.builder.build().validator
    check("access/requires-property-access")(
      try { LiveValidation(BookingForm(), default); false }
      catch case _: IllegalArgumentException => true
    )

  private def booking(): Unit =
    val form = BookingForm()
    val live = LiveValidation(form, validator)
    agrees("booking/initial", live)
    check("booking/messages")(live.messages(_.title).snapshot == Vector("must not be blank"), live.messages(_.title).snapshot.toString)
    check("booking/invalid")(!live.isValid.get)

    var seen = Vector.empty[Vector[String]]
    live.messages(_.end).onChange(_ => seen :+= live.messages(_.end).snapshot)

    // A change of start re-runs start's constraints and @GreaterThan on end, nothing else (9.3).
    CountedValidator.reset()
    form.start.set(5)
    check("booking/start-reruns-start")(CountedValidator.counts.get("start").contains(1), CountedValidator.counts.toString)
    check("booking/start-not-end-simple")(!CountedValidator.counts.contains("end"), CountedValidator.counts.toString)
    check("booking/start-not-title")(!CountedValidator.counts.contains("title"), CountedValidator.counts.toString)
    agrees("booking/after-start", live)
    check("booking/end-violated")(live.violations(_.end).snapshot.map(_.constraint.name) == Vector("GreaterThan"))

    CountedValidator.reset()
    form.title.set("Trip")
    check("booking/title-only")(CountedValidator.counts.keySet == Set("title"), CountedValidator.counts.toString)
    agrees("booking/after-title", live)

    // A batch: delivered per changed property after it ends, and the result is that of one combined run.
    Property.batch {
      form.start.set(2)
      form.end.set(3)
    }
    agrees("booking/after-batch", live)
    check("booking/valid")(live.isValid.get)
    check("booking/end-messages-delivered")(seen.size >= 2 && seen.last.isEmpty && seen.head.nonEmpty, seen.toString)

    live.close()
    form.title.set("")
    check("booking/closed")(live.isValid.get && live.violations.snapshot.isEmpty)
    live.close()
    check("booking/closed-twice")(true)

  // A-V2: @Satisfies on holders, read as their values: the rule's dependencies are typed as their values, a rule on a
  // list sees a Vector, and V106 compares the rule's value type with what the holder holds.
  private def rules(): Unit =
    val form = Schedule()
    def found(vs: Seq[Violation]): Vector[String] = vs.toVector.map(v => s"${v.path.render} @${v.constraint.name}")
    check("rules/holder-value")(found(validator.validate(form).all) == Vector("end @Satisfies"), found(validator.validate(form).all).toString)
    val live = LiveValidation(form, validator)
    agrees("rules/initial", live)
    form.start.set(4)
    agrees("rules/after-dependency", live)
    check("rules/dependency-reruns")(live.violations.snapshot.isEmpty, lines(live.violations.snapshot).toString)
    form.slots.addAll(Seq("a", "b", "c"))
    agrees("rules/after-list", live)
    check("rules/list-as-vector")(found(live.violations.snapshot) == Vector("slots @Satisfies"), found(live.violations.snapshot).toString)
    form.limit.set(3)
    agrees("rules/after-limit", live)
    check("rules/valid")(live.isValid.get)
    live.close()
    def v106(v: Validator, target: AnyRef): String =
      try { v.validate(target); "no exception" }
      catch case e: ConstraintDeclarationException => e.getMessage
    val mismatch = v106(validator, Mismatched())
    check("rules/v106-holder-value")(mismatch.startsWith("V106: ") && mismatch.contains("read as int"), mismatch)
    val default = v106(ValidatorFactory.builder.build().validator, Schedule())
    check("rules/v106-without-property-access")(default.startsWith("V106: ") && default.contains("is a com.anjunar.scalaee.property.Property"), default)

  /** Q-V21: canonical paths through holders, from `validate` and from live validation, which moves the violations of
    * the objects it cascades into under their prefix; rules whose dependencies are paths.
    */
  private def paths(): Unit =
    def canonical(vs: Seq[Violation]): Vector[String] =
      vs.toVector.map(v => s"${v.path.render} ${v.propertyPath.fold("none")(_.render)}")
    val form = CustomerForm()
    form.tags.addAll(Seq("a", " "))
    val a = Address()
    form.addresses.addAll(Seq(Address(), a))
    val billing = Address()
    form.billing.set(Some(billing))
    form.quotas.put("q", -1)
    a.zip.set("12345")
    val vs = validator.validate(form)
    check("paths/holders")(
      vs.at(PropertyPath[CustomerForm](_.tags.each)).map(_.path.render) == Vector("tags[1]") &&
        vs.at(PropertyPath[CustomerForm](_.addresses.each.zip)).map(_.path.render).distinct == Vector("addresses[0].zip") &&
        vs.at(PropertyPath[CustomerForm](_.billing.get.get.zip)).map(_.path.render).distinct == Vector("billing.zip") &&
        vs.at(PropertyPath[CustomerForm](_.quotas.eachValue)).map(_.path.render) == Vector("quotas[q]") &&
        vs.at(PropertyPath[CustomerForm](_.name)).map(_.path.render) == Vector("name") &&
        vs.all.forall(_.propertyPath.isDefined),
      canonical(vs.all).toString
    )
    val live = LiveValidation(form, validator, FailFast.Off)
    def agreesOnPaths(name: String): Unit =
      val expected = canonical(validator.validate(form).all)
      val actual   = canonical(live.violations.snapshot)
      check(name)(actual == expected, s"live $actual != validate $expected")
    agreesOnPaths("paths/live-initial")
    a.zip.set("")
    agreesOnPaths("paths/live-after-element-change")
    form.addresses.insert(0, Address())
    agreesOnPaths("paths/live-after-insert")
    check("paths/live-field")(
      live.violations(_.addresses).snapshot.flatMap(_.propertyPath).distinct == Vector(PropertyPath[CustomerForm](_.addresses.each.zip)),
      canonical(live.violations(_.addresses).snapshot).toString
    )
    live.close()

    val schedule = PathSchedule()
    def found(vs: Seq[Violation]): Vector[String] = vs.toVector.map(v => s"${v.path.render} @${v.constraint.name}")
    check("paths/rule-holder-value")(found(validator.validate(schedule).all) == Vector("end @Satisfies"), found(validator.validate(schedule).all).toString)
    schedule.start.set(4)
    schedule.slots.addAll(Seq("a", "b", "c"))
    check("paths/rule-list-as-vector")(found(validator.validate(schedule).all) == Vector("limit @Satisfies"), found(validator.validate(schedule).all).toString)
    val liveSchedule = LiveValidation(schedule, validator)
    schedule.limit.set(3)
    check("paths/rule-live")(liveSchedule.isValid.get && liveSchedule.violations.snapshot.isEmpty, lines(liveSchedule.violations.snapshot).toString)
    liveSchedule.close()

  private def customer(): Unit =
    val form = CustomerForm()
    val live = LiveValidation(form, validator)
    agrees("customer/initial", live)

    form.tags.addAll(Seq("a", " ", "b", "toolongvalue"))
    agrees("customer/tags", live)
    check("customer/tags-field")(
      live.violations(_.tags).snapshot.map(_.path.render) == Vector("tags", "tags[1]", "tags[3]"),
      live.violations(_.tags).snapshot.map(_.path.render).toString
    )
    form.tags.setAll(Seq("a"))
    agrees("customer/tags-fixed", live)
    check("customer/tags-field-empty")(live.violations(_.tags).snapshot.isEmpty)

    val a1 = Address()
    form.addresses.add(a1)
    agrees("customer/address-added", live)
    check("customer/address-path")(live.violations(_.addresses).snapshot.map(_.path.render).contains("addresses[0].zip"))
    a1.zip.set("12345")
    agrees("customer/element-observed", live)
    val a0 = Address()
    a0.city.set("")
    form.addresses.insert(0, a0)
    agrees("customer/address-inserted-at-head", live)
    check("customer/paths-shifted")(
      live.violations(_.addresses).snapshot.map(_.path.render).forall(_.startsWith("addresses[0]")),
      live.violations(_.addresses).snapshot.map(_.path.render).toString
    )
    a1.zip.set("")
    agrees("customer/moved-element-observed", live)
    form.addresses.removeAt(1)
    agrees("customer/address-removed", live)
    a1.zip.set("1")
    agrees("customer/removed-element-detached", live)

    val b = Address()
    form.billing.set(Some(b))
    agrees("customer/option-attached", live)
    b.zip.set("54321")
    agrees("customer/option-element-observed", live)
    form.billing.set(None)
    agrees("customer/option-detached", live)

    form.roles.addAll(Seq("a", "b", "c"))
    agrees("customer/set", live)
    form.quotas.put("x", -2)
    agrees("customer/map", live)

    // A cross-property constraint: retirement > age.
    form.age.set(70)
    agrees("customer/cross-dependency", live)
    check("customer/cross-reported")(live.violations(_.retirement).snapshot.map(_.constraint.name) == Vector("GreaterThan"))
    form.age.set(10)
    agrees("customer/cross-skipped-on-dependency-violation", live)
    form.age.set(20)
    agrees("customer/cross-fixed", live)

    // The fail-fast modes, applied to the whole.
    for mode <- Seq(FailFast.Off, FailFast.FirstViolation) do
      val l = LiveValidation(form, validator, mode)
      agrees(s"customer/mode-$mode", l, mode)
      form.name.set(if form.name.get.isEmpty then "Ann" else "")
      agrees(s"customer/mode-$mode-change", l, mode)
      l.close()
    live.close()

  private def unobservable(): Unit =
    val form = Unobservable()
    val live = LiveValidation(form, validator)
    check("unobserved/listed")(
      live.unobserved.exists(_.startsWith("plain:")) && live.unobserved.exists(_.startsWith("computed:")) && !live.unobserved.exists(_.startsWith("fine:")),
      live.unobserved.toString
    )
    agrees("unobserved/initial", live)
    form.plain = "set"
    check("unobserved/not-noticed")(live.violations.snapshot.exists(_.path.render == "plain"))
    live.revalidate()
    agrees("unobserved/revalidate", live)
    form.fine.set("")
    agrees("unobserved/stable-observed", live)
    live.close()

  /** XR-V1 (15.4): the constraints of constructor parameters that hold properties reach their logical properties, for
    * `validate` and for live validation alike.
    */
  private def constructorParameters(): Unit =
    val form  = SignupForm(Property(""), Property(16), Property(10))
    val first = validator.validate(form)
    val found = first.all.map(v => s"${v.path.render} @${v.constraint.name}").toSet
    check("parameters/validate")(found == Set("name @NotBlank", "age @Min"), found.toString)
    // @GreaterThan("age") is skipped while age violates @Min (5.6): it is found, and not evaluated.
    val skipped = first.skipped.map(s => s"${s.path.render} @${s.constraint.name}")
    check("parameters/cross-property-skipped")(skipped == Vector("retirement @GreaterThan"), skipped.toString)
    val live = LiveValidation(form, validator)
    agrees("parameters/initial", live)
    form.name.set("Ann")
    agrees("parameters/name", live)
    check("parameters/name-field")(live.violations(_.name).snapshot.isEmpty, live.violations(_.name).snapshot.toString)
    form.age.set(70)
    agrees("parameters/age", live)
    check("parameters/cross-property")(
      live.violations(_.retirement).snapshot.map(_.constraint.name) == Vector("GreaterThan"),
      live.violations(_.retirement).snapshot.toString
    )
    form.retirement.set(75)
    agrees("parameters/retirement", live)
    check("parameters/valid")(live.isValid.get)
    live.close()

  /** A-V7: random changes, single and batched, against one `validate` call after each. */
  private def randomized(): Unit =
    val rnd  = new Random(7)
    val form = CustomerForm()
    val pool = Vector.fill(4)(Address())
    val live = LiveValidation(form, validator)
    // A second one that is only asked for its fields, as a form asks: it never gathers every violation (XR-UI8).
    val names  = Vector("name", "tags", "addresses", "billing", "roles", "quotas", "age", "retirement")
    val fields = LiveValidation(form, validator)
    names.foreach(fields.violations(_))
    var fieldsBad = Vector.empty[String]
    var bad  = Vector.empty[String]
    var sizes = Set.empty[Int]
    def step(): Unit = rnd.nextInt(9) match
      case 0 => form.name.set(if rnd.nextBoolean() then "" else "N")
      case 1 => form.age.set(rnd.nextInt(80))
      case 2 => form.retirement.set(rnd.nextInt(80))
      case 3 => form.tags.setAll(Vector.fill(rnd.nextInt(5))(Vector("", " ", "ok", "waytoolong")(rnd.nextInt(4))))
      case 4 =>
        val a = pool(rnd.nextInt(pool.size))
        if form.addresses.snapshot.exists(_ eq a) then form.addresses.setAll(form.addresses.snapshot.filterNot(_ eq a))
        else form.addresses.insert(rnd.nextInt(form.addresses.size + 1), a)
      case 5 => pool(rnd.nextInt(pool.size)).zip.set(Vector("", "1", "12345")(rnd.nextInt(3)))
      case 6 => pool(rnd.nextInt(pool.size)).city.set(if rnd.nextBoolean() then "" else "C")
      case 7 => form.billing.set(if rnd.nextBoolean() then None else Some(pool(rnd.nextInt(pool.size))))
      case _ => form.quotas.put(s"k${rnd.nextInt(3)}", rnd.nextInt(3) - 1)
    for i <- 0 until 400 do
      if rnd.nextInt(4) == 0 then Property.batch { for _ <- 0 to rnd.nextInt(4) do step() }
      else step()
      val (ok, detail) = same(live)
      sizes += live.violations.size
      if !ok && bad.size < 3 then bad :+= s"step $i: $detail"
      val expected = validator.withFailFast(FailFast.FirstPerProperty).validate(form).all
      names.foreach { name =>
        val want = lines(expected.filter(_.path.nodes.headOption.contains(PathNode.Property(name))))
        val got  = lines(fields.violations(name).snapshot)
        if got != want && fieldsBad.size < 3 then fieldsBad :+= s"step $i $name: $got != $want"
      }
      if fields.isValid.get != expected.isEmpty && fieldsBad.size < 3 then fieldsBad :+= s"step $i: isValid ${fields.isValid.get}"
    check("random/400-steps")(bad.isEmpty, bad.mkString("; "))
    check("random/varied")(sizes.size >= 5, sizes.toString)
    live.close()
    check("random/fields-only")(fieldsBad.isEmpty, fieldsBad.mkString("; "))
    fields.close()
