package com.anjunar.scalaee.validation.cdi.tests

import com.anjunar.scalaee.cdi.testkit.CdiTestKit
import com.anjunar.scalaee.reflection.Reflection
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.cdi.ValidationExtension
import com.anjunar.scalaee.validation.property.LiveValidation

/** V5's suite (ARCHITECTURE.md 9.4, 17.1): one main program in Scala EE CDI's test kit, run on the JVM and on Node.js.
  * Prints one line per check (`check ok <name>` or `check FAIL <name>: ...`) and a summary; throws if a check failed.
  */
object CdiSuite:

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

  private def named(simpleName: String): com.anjunar.scalaee.reflection.ClassDescriptor[?] =
    Reflection.registry.find("com.anjunar.scalaee.validation.cdi.tests." + simpleName).getOrElse(throw new IllegalStateException("not described: " + simpleName))

  private def kit(classes: com.anjunar.scalaee.reflection.ClassDescriptor[?]*): CdiTestKit =
    CdiTestKit.of(classes*).extensions(ValidationExtension())

  def main(args: Array[String]): Unit =
    injection()
    managed()
    spis()
    ownFactory()
    live()
    println(s"summary: $passed passed, ${failed.size} failed")
    if failed.nonEmpty then throw new AssertionError(s"${failed.size} checks failed")

  private def injection(): Unit =
    kit(Reflection.of[BookingService]).run { c =>
      val v = c.select[Validator].get
      check("inject/validator")(v.validate(Booking("", 0)).lines == Vector("title: must not be blank", "nights: must be greater than or equal to 1"), v.validate(Booking("", 0)).lines.toString)
      check("inject/into-bean")(c.select[BookingService].get.check(Booking("Trip", 0)) == Vector("nights: must be greater than or equal to 1"))
      check("inject/factory")(c.select[ValidatorFactory].get.validator.validate(Booking("Trip", 2)).isEmpty)
      check("inject/one-factory")(c.select[ValidatorFactory].get.constraintsOf[Booking] eq c.select[ValidatorFactory].get.constraintsOf[Booking])
      check("inject/resolvable")(c.select[Validator].isResolvable && c.select[ValidatorFactory].isResolvable)
    }

  private def managed(): Unit =
    Log.clear()
    kit(Reflection.of[NotReservedValidator], Reflection.of[ReservedWords]).run { c =>
      val v = c.select[Validator].get
      check("managed/injected")(v.validate(Account("admin")).lines == Vector("login: is reserved"), v.validate(Account("admin")).lines.toString)
      check("managed/valid")(v.validate(Account("ann")).isEmpty)
      check("managed/once")(Log.lines.count(_ == "validator constructed") == 1, Log.lines.toString)
      check("managed/unmanaged")(v.validate(Pair(3)).lines == Vector("count: must be even"))
      check("managed/unmanaged-post-construct")(Log.lines.contains("unmanaged constructed"), Log.lines.toString)
    }
    check("managed/destroyed-with-factory")(Log.lines.contains("validator destroyed"), Log.lines.toString)
    check("managed/unmanaged-destroyed")(Log.lines.contains("unmanaged destroyed"), Log.lines.toString)

  private def spis(): Unit =
    kit(Reflection.of[RequestLocale], named("AppMessages"), named("FirstViolationOnly")).run { c =>
      check("spi/locale-resolver-bean")(c.select[com.anjunar.scalaee.validation.spi.LocaleResolver].isResolvable)
      val v = c.select[Validator].get
      c.inRequest {
        check("spi/catalog")(v.validate(Booking("", 0)).lines == Vector("title: please fill in"), v.validate(Booking("", 0)).lines.toString)
        c.select[RequestLocale].get.use(LocaleTag("de"))
        check("spi/resolver-sees-request")(c.select[com.anjunar.scalaee.validation.spi.LocaleResolver].get.locale().map(_.value).contains("de"), c.select[com.anjunar.scalaee.validation.spi.LocaleResolver].get.locale().toString + " " + c.select[RequestLocale].get.locale().toString)
        check("spi/request-locale")(v.validate(Booking("", 0)).lines == Vector("title: bitte eintragen"), v.validate(Booking("", 0)).lines.toString)
      }
      c.inRequest {
        check("spi/new-request")(v.validate(Booking("", 0)).lines == Vector("title: please fill in"), v.validate(Booking("", 0)).lines.toString)
      }
    }

  private def ownFactory(): Unit =
    kit(named("OwnFactory")).run { c =>
      check("own/no-ambiguity")(c.select[ValidatorFactory].isResolvable)
      check("own/factory-used")(c.select[ValidatorFactory].get.validator.validate(Booking("", 0)).size == 1)
      check("own/validator-from-own-factory")(c.select[Validator].get.validate(Booking("", 0)).size == 1)
    }

  /** A-V3 (1.1): the factory takes a `ValueAccess` bean, and live validation takes the injected validator, a client
    * proxy, without a customizer or a factory of its own (9.3, 9.4).
    */
  private def live(): Unit =
    kit(named("PropertyAccess")).run { c =>
      val v    = c.select[Validator].get
      val form = SignupForm()
      check("live/access-bean")(v.validate(form).lines == Vector("name: must not be blank"), v.validate(form).lines.toString)
      val live = LiveValidation(form, v)
      check("live/injected-validator")(!live.isValid.get && live.messages(_.name).snapshot == Vector("must not be blank"), live.messages(_.name).snapshot.toString)
      form.name.set("Ann")
      check("live/follows-the-form")(live.isValid.get && live.messages(_.name).snapshot.isEmpty, live.messages(_.name).snapshot.toString)
      live.close()
    }
    kit(Reflection.of[BookingService]).run { c =>
      check("live/without-access-bean")(
        try { LiveValidation(SignupForm(), c.select[Validator].get); false }
        catch case e: IllegalArgumentException => e.getMessage.contains("ValueAccess bean"),
        "no IllegalArgumentException naming the ValueAccess bean"
      )
    }
