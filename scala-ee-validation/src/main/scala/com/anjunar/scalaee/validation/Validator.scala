package com.anjunar.scalaee.validation

import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection, TypeToken}
import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.internal.{Engine, MetadataBuilder, ValidatorImpl}
import com.anjunar.scalaee.validation.metadata.ClassConstraints
import com.anjunar.scalaee.validation.spi.*

import scala.annotation.StaticAnnotation
import scala.reflect.ClassTag

/** A BCP 47 language tag (`"de-CH"`); `java.util.Locale` does not link on Scala.js (ARCHITECTURE.md 8.4). */
opaque type LocaleTag = String

object LocaleTag:
  /** `tag` with `_` read as `-`, so that `"de_CH"` and `"de-CH"` are the same tag. */
  def apply(tag: String): LocaleTag = tag.replace('_', '-')
  val Root: LocaleTag               = ""
  extension (t: LocaleTag)
    def value: String = t
    /** `de-CH`, `de`: the tag and its parents, most specific first; empty for the root, and for a tag of more than 100
      * characters, which no language has: its parents would be the square of its length, and a request may name it.
      */
    def parents: Vector[LocaleTag] =
      if t.isEmpty || t.length > 100 then Vector.empty
      else
        val parts = t.split('-').toVector
        (parts.size to 1 by -1).map(n => parts.take(n).mkString("-")).toVector

/** A value a module's validators read from the factory, such as `-time`'s clock (6.6). A key may carry a default, which
  * the context returns when the factory has nothing registered under it: the system clock for `-time`'s `ClockProvider`
  * (12.4). Keys are compared by identity.
  */
final class ExtensionKey[E](val name: String, private[validation] val default: Option[() => E]):
  def this(name: String) = this(name, None)
  override def toString: String = s"ExtensionKey($name)"

object ExtensionKey:
  def apply[E](name: String): ExtensionKey[E] = new ExtensionKey[E](name, None)

  /** A key whose value is `default` unless the factory registers one. */
  def withDefault[E](name: String)(default: => E): ExtensionKey[E] = new ExtensionKey[E](name, Some(() => default))

enum FailFast:
  case Off, FirstViolation, FirstPerProperty

enum CrossPropertyMode:
  case SkipOnDependencyViolation, Always

enum ChangeScope:
  case Affected, All

/** A pending change of a property, for `validateChanges` (6.1). */
enum Change:
  /** A new value; a new object in it is validated whole if `@Valid` cascades. */
  case Set(value: Any)
  /** Merged into the object the property holds now. */
  case Merge(changes: Map[String, Change])

/** Validates objects (12.1). Immutable and safe to share between threads. Described (`@reflect`) so that `-cdi` can
  * generate its client proxy (9.4).
  */
@reflect trait Validator:
  def validate[T](value: T, groups: Class[?]*): Violations
  def validateProperty[T](value: T, property: String, groups: Class[?]*): Violations
  inline def validateProperty[T](value: T, inline property: T => Any, groups: Class[?]*): Violations =
    validateProperty[T](value, PropertyRef.name[T, Any](property), groups*)
  def validateValue[T](property: String, candidate: Any, groups: Class[?]*)(using TypeToken[T]): Violations
  inline def validateValue[T](inline property: T => Any, candidate: Any, groups: Class[?]*)(using TypeToken[T]): Violations =
    validateValue[T](PropertyRef.name[T, Any](property), candidate, groups*)
  def validateChanges[T](value: T, changes: Map[String, Change], scope: ChangeScope, groups: Class[?]*): Violations
  def validateAffected[T](value: T, changed: scala.collection.immutable.Set[String], groups: Class[?]*): Violations
  def validated[T](value: T, groups: Class[?]*): Either[Violations, T] =
    val v = validate(value, groups*)
    if v.isEmpty then Right(value) else Left(v)
  def withLocale(locale: LocaleTag): Validator
  def withFailFast(mode: FailFast): Validator

/** Builds metadata once per class and hands out validators (12.1). Thread-safe. After `close()` it hands out nothing
  * more; validators it handed out before keep working with the metadata built so far.
  */
@reflect trait ValidatorFactory extends AutoCloseable:
  def validator: Validator
  def preload(classes: ClassDescriptor[?]*): Unit
  def constraintsOf[T](using TypeToken[T]): ClassConstraints[T]
  def close(): Unit

object ValidatorFactory:
  /** The built-in catalog, `FailFast.Off`, `SkipOnDependencyViolation`. */
  lazy val default: ValidatorFactory = builder.build()

  def builder: Builder = new Builder

  final class Builder private[ValidatorFactory] ():
    private var catalogs      = Vector.empty[MessageCatalog]
    private var defaultLocale = LocaleTag("en")
    private var resolver      = Option.empty[LocaleResolver]
    private var failFast      = FailFast.Off
    private var crossMode     = CrossPropertyMode.SkipOnDependencyViolation
    private var registered    = Map.empty[Class[?], Vector[ConstraintValidator[?, ?]]]
    private var factory       = ConstraintValidatorFactory.Default
    private var access        = ValueAccess.Default
    private var traversal     = TraversalPolicy.Default
    private var unwrapper     = Unwrapper.Identity
    private var names         = PropertyNameProvider.Identity
    private var formatter     = ValueFormatter.Default
    private var extensions    = Map.empty[ExtensionKey[?], Any]

    /** Catalogs consulted before the built-in catalog, in this order (8.2). */
    def messages(cs: MessageCatalog*): Builder                 = { catalogs = catalogs ++ cs; this }
    def defaultLocale(locale: LocaleTag): Builder              = { defaultLocale = locale; this }
    def localeResolver(r: LocaleResolver): Builder             = { resolver = Some(r); this }
    def failFast(mode: FailFast): Builder                      = { failFast = mode; this }
    def crossProperty(mode: CrossPropertyMode): Builder        = { crossMode = mode; this }
    def validatorFactory(f: ConstraintValidatorFactory): Builder = { factory = f; this }
    def valueAccess(a: ValueAccess): Builder                   = { access = a; this }
    def traversal(p: TraversalPolicy): Builder                 = { traversal = p; this }
    def unwrapper(u: Unwrapper): Builder                       = { unwrapper = u; this }
    def names(p: PropertyNameProvider): Builder                = { names = p; this }
    def formatter(f: ValueFormatter): Builder                  = { formatter = f; this }
    def extension[E](key: ExtensionKey[E], value: E): Builder  = { extensions = extensions.updated(key, value); this }

    /** Explicit registration of a validator for a constraint `A`, after the constraint's own (4.2):
      * `builder.validator[Size](SizeOfMyRange)`.
      */
    def validator[A <: StaticAnnotation](v: ConstraintValidator[A, ?])(using tag: ClassTag[A]): Builder =
      val c = tag.runtimeClass
      registered = registered.updated(c, registered.getOrElse(c, Vector.empty) :+ v)
      this

    def build(): ValidatorFactory =
      val metadata = new MetadataBuilder(registered, factory, access)
      val engine = new Engine(
        metadata,
        access,
        traversal,
        unwrapper,
        names,
        internal.Interpolator(catalogs, defaultLocale, formatter),
        defaultLocale,
        resolver,
        extensions,
        crossMode
      )
      new ValidatorFactory:
        @volatile private var closed = false
        private val v                = new ValidatorImpl(engine, None, failFast)
        private def open(): Unit     = if closed then throw new ValidationException("the ValidatorFactory is closed")
        def validator: Validator     = { open(); v }
        def preload(classes: ClassDescriptor[?]*): Unit =
          open()
          classes.foreach(d => engine.metadataOf(d.runtimeClass))
        def constraintsOf[T](using t: TypeToken[T]): ClassConstraints[T] =
          open()
          engine.metadataOf(Reflection.of[T].runtimeClass).asInstanceOf[ClassConstraints[T]]
        def close(): Unit =
          if !closed then
            closed = true
            metadata.close()
