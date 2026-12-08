package com.anjunar.scalaee.validation.cdi.tests

import com.anjunar.scalaee.annotation.{PostConstruct, PreDestroy}
import com.anjunar.scalaee.cdi.context.{ApplicationScoped, Dependent, RequestScoped}
import com.anjunar.scalaee.cdi.inject.{Produces, Singleton}
import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.cdi.ValidatorFactoryCustomizer
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.property.PropertyValueAccess
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator, LocaleResolver, MessageCatalog, ValueAccess}

import scala.annotation.StaticAnnotation
import scala.collection.mutable.ArrayBuffer

// The deployments of V5's suite (ARCHITECTURE.md 9.4).

object Log:
  val lines: ArrayBuffer[String] = ArrayBuffer.empty
  def add(line: String): Unit    = lines += line
  def clear(): Unit              = lines.clear()

final case class Booking(@NotBlank title: String, @Min(1) nights: Int)

/** A bean that injects the validator. */
@ApplicationScoped class BookingService(validator: Validator):
  def check(b: Booking): Vector[String] = validator.validate(b).lines

// ---- Managed validators (BV 11.3.2) ----------------------------------------------------------------------------------

/** What a managed validator injects. */
@Dependent class ReservedWords:
  val words: Set[String] = Set("admin", "root")

@Constraint(validatedByClass = Array(classOf[NotReservedValidator]))
final class NotReserved(
    val message: String = "is reserved",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

/** A bean: constructor injection, @PostConstruct, and @PreDestroy when the factory closes. */
@Dependent class NotReservedValidator(reserved: ReservedWords) extends ConstraintValidator[NotReserved, String]:
  @PostConstruct def started(): Unit = Log.add("validator constructed")
  @PreDestroy def stopped(): Unit    = Log.add("validator destroyed")
  def isValid(value: String, constraint: NotReserved, context: ConstraintContext): Boolean = !reserved.words(value)

final case class Account(@NotReserved login: String)

/** A validator class that is not a bean of the deployment: created as a non-contextual instance. */
@Constraint(validatedByClass = Array(classOf[EvenValidator]))
final class Even(val message: String = "must be even", val groups: Array[Class[?]] = Array()) extends StaticAnnotation

class EvenValidator extends ConstraintValidator[Even, Int]:
  @PostConstruct def started(): Unit = Log.add("unmanaged constructed")
  @PreDestroy def stopped(): Unit    = Log.add("unmanaged destroyed")
  def isValid(value: Int, constraint: Even, context: ConstraintContext): Boolean = value % 2 == 0

final case class Pair(@Even count: Int)

// ---- Factory SPIs as beans -------------------------------------------------------------------------------------------

/** The locale of the current request, as anjunar's (8.4). */
@RequestScoped class RequestLocale extends LocaleResolver:
  private var current: Option[LocaleTag] = None
  def use(tag: LocaleTag): Unit           = current = Some(tag)
  def locale(): Option[LocaleTag]         = current

@Singleton object AppMessages extends MessageCatalog:
  def message(key: String, locale: LocaleTag): Option[String] =
    if key != "scalaee.validation.NotBlank.message" then None
    else if locale.value == "en" then Some("please fill in")
    else if locale.value == "de" then Some("bitte eintragen")
    else None

@Singleton object FirstViolationOnly extends ValidatorFactoryCustomizer:
  def customize(builder: ValidatorFactory.Builder): Unit = { val _ = builder.failFast(FailFast.FirstViolation) }

// ---- An application's own factory ------------------------------------------------------------------------------------

@Singleton object OwnFactory:
  val made: ValidatorFactory = ValidatorFactory.builder.failFast(FailFast.FirstViolation).build()
  @Produces @ApplicationScoped def factory: ValidatorFactory = made

// ---- Live validation with an injected validator (A-V3, 1.1) ----------------------------------------------------------

/** The Property Framework's access as a bean, without a customizer: a producer in the default pseudo-scope, so the
  * factory gets the access itself and not a client proxy (9.4).
  */
@Singleton object PropertyAccess:
  @Produces def access: ValueAccess = PropertyValueAccess.default

/** A form whose properties are holders (9.3). */
final class SignupForm:
  @NotBlank val name: Property[String] = Property("")
