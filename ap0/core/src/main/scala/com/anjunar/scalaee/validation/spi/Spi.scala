package com.anjunar.scalaee.validation.spi

import com.anjunar.scalaee.reflection.{ClassDescriptor, Property as MemberProperty}
import com.anjunar.scalaee.validation.{ExtensionKey, LocaleTag}

import scala.annotation.StaticAnnotation
import scala.reflect.ClassTag

/** The common type of the validators a `@Constraint` names (ARCHITECTURE.md 4.2): value validators, which read only
  * their property, and cross-property validators, which also read dependencies (5.2). Implementations are stateless
  * and thread-safe.
  */
sealed abstract class AbstractValidator:
  /** The class of the values this validator checks; primitive classes are compared through their boxes. */
  def valueClass: Class[?]

  private lazy val boxedClass: Class[?] = AbstractValidator.boxed(valueClass)

  /** Whether this validator checks `value` (never null, never an `Option`). */
  def accepts(value: Any): Boolean = boxedClass.isInstance(value)

object AbstractValidator:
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

/** Checks constraints of type A on present values of type V (4.2). */
abstract class ConstraintValidator[A <: StaticAnnotation, V](using tag: ClassTag[V]) extends AbstractValidator:
  final def valueClass: Class[?] = tag.runtimeClass

  /** The check. `value` is never null and never an `Option`: absent values are decided by `isValidAbsent`. */
  def isValid(value: V, constraint: A, context: ConstraintContext): Boolean

  /** Whether `null` satisfies the constraint. True for every built-in but `@NotNull`, `@NotEmpty`, `@NotBlank`. */
  def isValidAbsent(constraint: A): Boolean = true

  /** Whether `None` satisfies the constraint: true for every built-in but `@NotNull` (Q-V5, Scala reading). */
  def isValidNone(constraint: A): Boolean = true

  /** What the engine keeps per declaration; `PreparingValidator` overrides it. */
  def prepareAny(constraint: A): Any = null

  /** What the engine calls, with what `prepareAny` returned for this declaration. */
  def checkPrepared(value: V, constraint: A, prepared: Any, context: ConstraintContext): Boolean =
    isValid(value, constraint, context)

/** A validator that prepares a constraint's attributes once per declaration, such as a compiled pattern (4.2). */
abstract class PreparingValidator[A <: StaticAnnotation, V: ClassTag, P] extends ConstraintValidator[A, V]:
  def prepare(constraint: A): P                                         // when the metadata is built
  def check(value: V, prepared: P, context: ConstraintContext): Boolean // what the engine calls

  final override def prepareAny(constraint: A): Any = prepare(constraint)
  final override def checkPrepared(value: V, constraint: A, prepared: Any, context: ConstraintContext): Boolean =
    check(value, prepared.asInstanceOf[P], context)
  final def isValid(value: V, constraint: A, context: ConstraintContext): Boolean =
    check(value, prepare(constraint), context) // for direct use, unprepared

/** Checks a cross-property constraint (5.2): reads the constrained value and the values of its dependencies. */
abstract class CrossPropertyValidator[A <: StaticAnnotation, V](using tag: ClassTag[V]) extends AbstractValidator:
  final def valueClass: Class[?] = tag.runtimeClass

  /** The names of the properties this declaration reads besides its own. */
  def dependencies(constraint: A): Seq[String]

  /** Checks the declaration when the metadata is built (V105, V106); throws `ConstraintDeclarationException`. */
  def declare(constraint: A, owner: ClassDescriptor[?], property: MemberProperty[?, ?]): Unit = ()

  def isValid(value: V, constraint: A, in: PropertyValues, context: ConstraintContext): Boolean
  def isValidAbsent(constraint: A, in: PropertyValues, context: ConstraintContext): Boolean = true

/** The values of the owner's properties, with pending changes overlaid (5.4, 6.1). */
trait PropertyValues:
  def apply(name: String): Any

/** What a validator may do besides answering (6.6). */
trait ConstraintContext:
  /** A message parameter for this constraint's message, available as {name} (8.2). */
  def parameter(name: String, value: Any): ConstraintContext
  /** A custom violation; the default violation of this evaluation is then not reported. */
  def violation(messageTemplate: String): ViolationBuilder
  /** A value registered on the factory under a key (6.6). */
  def extension[E](key: ExtensionKey[E]): E

trait ViolationBuilder:
  def atIndex(index: Int): ViolationBuilder    // appends [index]
  def atKey(key: Any): ViolationBuilder        // appends [key]
  def property(name: String): ViolationBuilder // appends .name; never a sibling (5.5)
  def parameter(name: String, value: Any): ViolationBuilder
  def add(): Unit

/** Messages per key and exact locale (8.3); the interpolator walks the locale chain. */
trait MessageCatalog:
  def message(key: String, locale: LocaleTag): Option[String]

/** The locale of a call when none is given explicitly (8.4). */
trait LocaleResolver:
  def locale(): Option[LocaleTag]

/** Formats message parameters (8.5). */
trait ValueFormatter:
  def format(value: Any, locale: LocaleTag): Option[String]

object ValueFormatter:
  /** Locale-independent: the core's own formatting. */
  val Default: ValueFormatter = (_: Any, _: LocaleTag) => None

/** Reads a property's value (6.2). */
trait ValueAccess:
  def get(target: AnyRef, property: MemberProperty[?, ?]): Any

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
