package com.anjunar.scalaee.validation.spi

import com.anjunar.scalaee.reflection.{ClassDescriptor, ObjectDescriptor, Reflection, Property as MemberProperty}
import com.anjunar.scalaee.validation.{ConstraintDefinitionException, ExtensionKey, LocaleTag}

import scala.annotation.StaticAnnotation
import scala.reflect.ClassTag

/** Checks constraints of type `A` on present values of type `V` (ARCHITECTURE.md 4.2). Implementations are stateless
  * and thread-safe. A constraint names its validators in its `@Constraint`; among them, the first whose value class
  * accepts a value checks it. Primitive value classes are compared through their boxes, and generic arguments are
  * erased: a validator of `Iterable[?]` serves `List[String]` and `Set[Int]` alike.
  */
abstract class ConstraintValidator[A <: StaticAnnotation, V](using val valueClass: ClassTag[V]):

  private val boxedClass: Class[?] = ConstraintValidator.boxed(valueClass.runtimeClass)

  /** Whether this validator checks `value` (never null, never an `Option`): by default, whether `value` is an instance of
    * `valueClass`. A validator of several classes without a common one (numbers, arrays) overrides it.
    */
  def accepts(value: Any): Boolean = boxedClass.isInstance(value)

  /** Whether a property declared with class `declared` can hold values this validator checks: what the build check asks
    * before any value exists (V104, 13.6). By default, whether `declared` and `valueClass` are related, either a subclass
    * of the other, primitives through their boxes. A validator that overrides `accepts` overrides this as well.
    */
  def acceptsDeclared(declared: Class[?]): Boolean = ConstraintValidator.related(declared, boxedClass)

  /** The check. `value` is never null and never an `Option`: absent values are decided by `isValidAbsent`. */
  def isValid(value: V, constraint: A, context: ConstraintContext): Boolean

  /** Whether `null` satisfies the constraint. True for every built-in but `@NotNull`, `@NotEmpty` and `@NotBlank`. */
  def isValidAbsent(constraint: A): Boolean = true

  /** Whether `None` satisfies the constraint: true for every constraint but `@NotNull` (Q-V5, the Scala reading). */
  private[validation] def isValidNone(constraint: A): Boolean = true

  /** What the engine keeps per declaration; `PreparingValidator` overrides it. */
  private[validation] def prepareAny(constraint: A): Any = null

  /** What the engine calls, with what `prepareAny` returned for this declaration. */
  private[validation] def checkPrepared(value: V, constraint: A, prepared: Any, context: ConstraintContext): Boolean =
    isValid(value, constraint, context)

object ConstraintValidator:
  /** The box of a primitive class; any other class as it is. */
  def boxed(c: Class[?]): Class[?] =
    if !c.isPrimitive then c
    else if c == classOf[Int] then classOf[java.lang.Integer]
    else if c == classOf[Long] then classOf[java.lang.Long]
    else if c == classOf[Double] then classOf[java.lang.Double]
    else if c == classOf[Boolean] then classOf[java.lang.Boolean]
    else if c == classOf[Float] then classOf[java.lang.Float]
    else if c == classOf[Short] then classOf[java.lang.Short]
    else if c == classOf[Byte] then classOf[java.lang.Byte]
    else if c == classOf[Char] then classOf[java.lang.Character]
    else c

  /** Whether `declared` (boxed) is a subclass of one of `classes`, or one of them a subclass of it: whether a property
    * declared with `declared` can hold an instance of one of them (V104).
    */
  def related(declared: Class[?], classes: Class[?]*): Boolean =
    val d = boxed(declared)
    classes.exists(c => c.isAssignableFrom(d) || d.isAssignableFrom(c))

/** A validator that prepares a constraint's attributes once per declaration, such as a compiled pattern (4.2). */
abstract class PreparingValidator[A <: StaticAnnotation, V: ClassTag, P] extends ConstraintValidator[A, V]:
  /** Runs once per declaration when the metadata is built; may throw `ConstraintDeclarationException` (V109, V110). */
  def prepare(constraint: A): P

  /** What the engine calls, with what `prepare` returned for this declaration. */
  def check(value: V, prepared: P, context: ConstraintContext): Boolean

  final override private[validation] def prepareAny(constraint: A): Any = prepare(constraint)
  final override private[validation] def checkPrepared(value: V, constraint: A, prepared: Any, context: ConstraintContext): Boolean =
    check(value, prepared.asInstanceOf[P], context)

  /** For direct use: prepares on every call. */
  final def isValid(value: V, constraint: A, context: ConstraintContext): Boolean =
    check(value, prepare(constraint), context)

/** Instantiates the validator classes a `@Constraint` names in `validatedByClass`, once per `ValidatorFactory` (4.2,
  * 12.4). The CDI module supplies one that makes beans.
  */
trait ConstraintValidatorFactory:
  def instance[V <: ConstraintValidator[?, ?]](validatorClass: Class[V]): V

  /** Called by `ValidatorFactory.close()` for every instance this factory made for it. */
  def release(instance: ConstraintValidator[?, ?]): Unit = ()

object ConstraintValidatorFactory:
  /** Reflection's constructor dispatch (Refl. 10.1): the class must be described, with a constructor without
    * parameters; an object is used as it is.
    */
  val Default: ConstraintValidatorFactory = new ConstraintValidatorFactory:
    def instance[V <: ConstraintValidator[?, ?]](validatorClass: Class[V]): V =
      Reflection.registry.forClass(validatorClass) match
        case Some(o: ObjectDescriptor[?]) => o.instance.asInstanceOf[V]
        case Some(d) =>
          d.constructors.find(_.parameters.isEmpty) match
            case Some(c) => c.newInstance()
            case None =>
              throw new ConstraintDefinitionException(
                s"validator class ${validatorClass.getName} has no constructor without parameters (validatedByClass, 4.2)"
              )
        case None =>
          throw new ConstraintDefinitionException(
            s"validator class ${validatorClass.getName} is not described by Scala EE Reflection: mark it @reflect, or name an object in validatedBy (4.2)"
          )

/** What a validator may do besides answering (6.6). */
trait ConstraintContext:
  /** A message parameter for this constraint's message, available as {name} (8.2). */
  def parameter(name: String, value: Any): ConstraintContext

  /** A custom violation; the default violation of this evaluation is then not reported. */
  def violation(messageTemplate: String): ViolationBuilder

  /** A value registered on the factory under a key (6.6); else the key's default; else a `ValidationException`. */
  def extension[E](key: ExtensionKey[E]): E

/** A message parameter that is a template of its own (8.2): its catalog keys and parameters are resolved in the locale
  * of the message it is part of, with the parameters of that message. `-time` writes a duration as one, so that its
  * units come from the catalogs: `{days} {scalaee.validation.time.days}`. A validator builds it from constants and its
  * constraint's attributes, never from a validated value, whose braces would then be read as placeholders.
  */
final class MessageFragment(val template: String):
  override def toString: String = s"MessageFragment($template)"

/** A custom violation, below the constrained property only (5.5). */
trait ViolationBuilder:
  def atIndex(index: Int): ViolationBuilder    // appends [index]
  def atKey(key: Any): ViolationBuilder        // appends [key]
  def property(name: String): ViolationBuilder // appends .name; never a sibling (5.5)
  def parameter(name: String, value: Any): ViolationBuilder
  def add(): Unit

/** Messages per key and locale (8.3). A catalog may answer from a parent locale of its own, as a `ResourceBundle` family
  * does (`de-CH`, then `de`, then its root), as the generated catalogs do for the locales they have a file for; `None`
  * means it has nothing for the locale, and the interpolator goes on along the locale chain (8.4).
  */
trait MessageCatalog:
  def message(key: String, locale: LocaleTag): Option[String]

/** The locale of a call when none is given explicitly (8.4). */
trait LocaleResolver:
  def locale(): Option[LocaleTag]

/** Formats message parameters (8.5); `None` leaves a value to the core's locale-independent formatting. */
trait ValueFormatter:
  def format(value: Any, locale: LocaleTag): Option[String]

object ValueFormatter:
  /** Locale-independent: the core's own formatting for every value. */
  val Default: ValueFormatter = (_: Any, _: LocaleTag) => None

/** Reads a property's value (6.2). */
trait ValueAccess:
  def get(target: AnyRef, property: MemberProperty[?, ?]): Any

  /** The class of what `get` returns for `property` of `owner`, as far as it is known before any value exists: what the
    * metadata compares a rule's value type with (V106, 5.3). By default the member's own class. An access that reads a
    * member as something else returns that class, or `None` where it cannot tell; the check then waits for the values
    * (`@Satisfies` checks each value's class, 9.3; A-V2).
    */
  def valueClass(owner: ClassDescriptor[?], property: MemberProperty[?, ?]): Option[Class[?]] = Some(property.runtimeClass)

object ValueAccess:
  val Default: ValueAccess = (target: AnyRef, property: MemberProperty[?, ?]) =>
    property.asInstanceOf[MemberProperty[AnyRef, Any]].get(target)

/** Reachability and cascading (6.7). */
trait TraversalPolicy:
  def isReachable(owner: AnyRef, property: String): Boolean
  def isCascadable(owner: AnyRef, property: String): Boolean

object TraversalPolicy:
  val Default: TraversalPolicy = new TraversalPolicy:
    def isReachable(owner: AnyRef, property: String): Boolean  = true
    def isCascadable(owner: AnyRef, property: String): Boolean = true

/** Turns a proxy into the instance behind it (6.7). */
trait Unwrapper:
  def unwrap(value: AnyRef): AnyRef

object Unwrapper:
  val Identity: Unwrapper = (value: AnyRef) => value

/** External names in paths (7.2). */
trait PropertyNameProvider:
  def name(owner: ClassDescriptor[?], property: String): String

object PropertyNameProvider:
  val Identity: PropertyNameProvider = (_: ClassDescriptor[?], property: String) => property
