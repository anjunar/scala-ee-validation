package com.anjunar.scalaee.validation.cdi

import com.anjunar.scalaee.cdi.context.{ApplicationScoped, Dependent}
import com.anjunar.scalaee.cdi.event.Observes
import com.anjunar.scalaee.cdi.inject.{Default, Instance}
import com.anjunar.scalaee.cdi.spi.{AfterBeanDiscovery, Bean, BeanManager, CreationalContext, Extension, ProcessBean, ProcessSyntheticBean, Unmanaged}
import com.anjunar.scalaee.reflection.{ObjectDescriptor, Reflection, Type}
import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.{ValidationException, Validator, ValidatorFactory}
import com.anjunar.scalaee.validation.spi.*

import scala.collection.mutable

/** Adjusts the factory that [[ValidationExtension]] builds, for what has no bean type of its own: a `ClockProvider` of
  * `-time` (`builder.extension(ClockProvider.Key, ...)`), a fail-fast mode. Every bean of this type is
  * applied, in no defined order.
  */
trait ValidatorFactoryCustomizer:
  def customize(builder: ValidatorFactory.Builder): Unit

/** Bean Validation's CDI integration (BV 11.3) with Scala EE CDI's means (ARCHITECTURE.md 9.4):
  *
  *   - **Injectable beans.** `ValidatorFactory` and `Validator`, `@ApplicationScoped` and `@Default`, each added only if
  *     the application declares no `@Default` bean of that type itself, such as a producer.
  *   - **Factory SPIs as beans.** The factory takes a `LocaleResolver`, `TraversalPolicy`, `Unwrapper`,
  *     `PropertyNameProvider`, `ValueFormatter`, `ValueAccess` and `ConstraintValidatorFactory` bean if there is one, every
  *     `MessageCatalog` bean in front of the built-in catalog, and every [[ValidatorFactoryCustomizer]] last.
  *   - **Managed validators.** Unless a `ConstraintValidatorFactory` bean replaces it, a class named in
  *     `validatedByClass` that is a bean is obtained from CDI, one that is not is created and injected as a non-contextual
  *     instance (`Unmanaged`); an `object` is used as it is. Each is kept for the factory's lifetime and destroyed with
  *     it (BV 11.3.2).
  *   - No interceptor: there is no method validation (3.4).
  *
  * Extensions are found as Reflection's subtypes of `Extension`; with discovery disabled, pass this one explicitly
  * (`addExtensions(ValidationExtension())`). The client proxies of the two beans are generated in this module.
  */
@reflect final class ValidationExtension extends Extension:

  private var ownFactory   = false
  private var ownValidator = false

  /** Notes an application's own `@Default` bean of `ValidatorFactory` or `Validator` (9.4). */
  def found(@Observes event: ProcessBean[?]): Unit =
    event match
      case s: ProcessSyntheticBean[?] if s.source eq this => ()
      case _ =>
        val b = event.bean
        if ValidationExtension.isDefault(b) then
          if b.types.contains(ValidationExtension.factoryType) then ownFactory = true
          if b.types.contains(ValidationExtension.validatorType) then ownValidator = true

  def addBeans(@Observes event: AfterBeanDiscovery, bm: BeanManager): Unit =
    if !ownFactory then
      val _ = event
        .addBean[ValidatorFactory]()
        .types(ValidationExtension.factoryType, Reflection.typeOf[Any])
        .scope[ApplicationScoped]
        .produceWith[ValidatorFactory](lookup => ValidationExtension.factory(lookup, bm))
        .destroyWith((f, _) => f.close())
    if !ownValidator then
      val _ = event
        .addBean[Validator]()
        .types(ValidationExtension.validatorType, Reflection.typeOf[Any])
        .scope[ApplicationScoped]
        .produceWith[Validator](lookup => lookup.select[ValidatorFactory].get.validator)

object ValidationExtension:
  def apply(): ValidationExtension = new ValidationExtension

  private[cdi] val factoryType: Type   = Reflection.typeOf[ValidatorFactory]
  private[cdi] val validatorType: Type = Reflection.typeOf[Validator]
  private val defaultSymbol            = Reflection.typeOf[Default].classSymbol

  private def isDefault(b: Bean[?]): Boolean = b.qualifiers.exists(q => defaultSymbol.contains(q.annotationType))

  /** The factory built from the beans of 9.4, with managed validators (BV 11.3.2). */
  def factory(lookup: Instance[Any], bm: BeanManager): ValidatorFactory =
    val builder = ValidatorFactory.builder
    def one[S](select: Instance[S])(set: S => Any): Unit = if select.isResolvable then set(select.get)
    one(lookup.select[LocaleResolver])(builder.localeResolver)
    one(lookup.select[TraversalPolicy])(builder.traversal)
    one(lookup.select[Unwrapper])(builder.unwrapper)
    one(lookup.select[PropertyNameProvider])(builder.names)
    one(lookup.select[ValueFormatter])(builder.formatter)
    // 1.1 (A-V3): `PropertyValueAccess.default` as a bean, for holders and live validation without a customizer. A
    // normal-scoped one would be a client proxy, which LiveValidation cannot recognise; no shape is registered for it.
    one(lookup.select[ValueAccess])(builder.valueAccess)
    val catalogs = lookup.select[MessageCatalog]
    if !catalogs.isUnsatisfied then builder.messages(catalogs.iterator.toSeq*)
    val custom = lookup.select[ConstraintValidatorFactory]
    builder.validatorFactory(if custom.isResolvable then custom.get else new ManagedValidators(bm))
    lookup.select[ValidatorFactoryCustomizer].foreach(_.customize(builder))
    builder.build()

/** Validator classes as CDI makes them (BV 11.3.2): a bean through the container, `@Dependent` ones destroyed on
  * release; another class as a non-contextual instance with injection and `@PostConstruct`; an `object` as it is.
  */
final class ManagedValidators(bm: BeanManager) extends ConstraintValidatorFactory:

  private val dependentSymbol = Reflection.typeOf[Dependent].classSymbol
  private val releases        = mutable.HashMap.empty[ConstraintValidator[?, ?], () => Unit]

  def instance[V <: ConstraintValidator[?, ?]](validatorClass: Class[V]): V =
    val descriptor = Reflection.registry.forClass(validatorClass) match
      case Some(d) => d
      case None =>
        throw new ValidationException(s"validator class ${validatorClass.getName} is not described by Scala EE Reflection (validatedByClass, 4.2)")
    descriptor match
      case o: ObjectDescriptor[?] => o.instance.asInstanceOf[V]
      case _ =>
        bm.resolve[Any](bm.getBeans(descriptor.tpe)) match
          case Some(bean) =>
            val b   = bean.asInstanceOf[Bean[Any]]
            val ctx = bm.createCreationalContext[Any](Some(b))
            val v   = bm.getReference(b, descriptor.tpe, ctx).asInstanceOf[V]
            val dependent = dependentSymbol.contains(b.scope)
            synchronized(releases(v) = () => if dependent then b.destroy(v, ctx) else ctx.release())
            v
          case None =>
            val u = new Unmanaged(bm, descriptor).newInstance().produce().inject().postConstruct()
            val v = u.get.asInstanceOf[V]
            synchronized(releases(v) = () => { val _ = u.preDestroy().dispose() })
            v

  override def release(instance: ConstraintValidator[?, ?]): Unit =
    synchronized(releases.remove(instance)).foreach(_())
