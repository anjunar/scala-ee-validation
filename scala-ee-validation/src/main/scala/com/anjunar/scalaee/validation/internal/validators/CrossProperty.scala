package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.reflection.{ClassDescriptor, Property as MemberProperty}
import com.anjunar.scalaee.validation.{ConstraintDeclarationException, Dependency, PropertyRule, Snapshot}
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.internal.{CrossPropertyValidator, PropertyValues}
import com.anjunar.scalaee.validation.spi.*

// The cross-property built-ins (ARCHITECTURE.md 5.2) and @Satisfies (5.3). Each names its dependency by a string;
// the metadata build checks that it exists (V105). An absent dependency never meets a condition (5.2).

/** Without `orEqual`, the default message is used; with it, the "or equal to" variant (8.1: no EL). */
private def orEqualMessage(context: ConstraintContext, orEqual: Boolean, message: String, default: String, variant: String): Unit =
  if orEqual && message == default then context.violation(variant).add()

object GreaterThanValidator extends CrossPropertyValidator[GreaterThan, Any]:
  override def accepts(value: Any): Boolean    = true
  def dependencies(c: GreaterThan): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: GreaterThan, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).forall { other =>
      context.parameter("propertyValue", other)
      val r  = Values.compare(value, other)
      val ok = if c.orEqual then r >= 0 else r > 0
      if !ok then orEqualMessage(context, c.orEqual, c.message, "{scalaee.validation.GreaterThan.message}", "{scalaee.validation.GreaterThan.orEqual.message}")
      ok
    }

object LessThanValidator extends CrossPropertyValidator[LessThan, Any]:
  override def accepts(value: Any): Boolean = true
  def dependencies(c: LessThan): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: LessThan, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).forall { other =>
      context.parameter("propertyValue", other)
      val r  = Values.compare(value, other)
      val ok = if c.orEqual then r <= 0 else r < 0
      if !ok then orEqualMessage(context, c.orEqual, c.message, "{scalaee.validation.LessThan.message}", "{scalaee.validation.LessThan.orEqual.message}")
      ok
    }

object EqualToValidator extends CrossPropertyValidator[EqualTo, Any]:
  override def accepts(value: Any): Boolean = true
  def dependencies(c: EqualTo): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: EqualTo, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).forall { other =>
      context.parameter("propertyValue", other)
      Values.same(value, other)
    }

object NotEqualToValidator extends CrossPropertyValidator[NotEqualTo, Any]:
  override def accepts(value: Any): Boolean    = true
  def dependencies(c: NotEqualTo): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: NotEqualTo, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).forall { other =>
      context.parameter("propertyValue", other)
      !Values.same(value, other)
    }

object RequiredWhenValidator extends CrossPropertyValidator[RequiredWhen, Any]:
  override def accepts(value: Any): Boolean      = true
  def dependencies(c: RequiredWhen): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: RequiredWhen, values: PropertyValues, context: ConstraintContext): Boolean = true
  override def isValidAbsent(c: RequiredWhen, values: PropertyValues, context: ConstraintContext): Boolean =
    !Values.condition(values(c.property), c.in, c.notIn, context)

object NullWhenValidator extends CrossPropertyValidator[NullWhen, Any]:
  override def accepts(value: Any): Boolean  = true
  def dependencies(c: NullWhen): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: NullWhen, values: PropertyValues, context: ConstraintContext): Boolean =
    !Values.condition(values(c.property), c.in, c.notIn, context)

object BothOrNeitherValidator extends CrossPropertyValidator[BothOrNeither, Any]:
  override def accepts(value: Any): Boolean       = true
  def dependencies(c: BothOrNeither): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: BothOrNeither, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).isDefined
  override def isValidAbsent(c: BothOrNeither, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).isEmpty

object SatisfiesValidator extends CrossPropertyValidator[Satisfies, Any]:
  override def accepts(value: Any): Boolean   = true
  def dependencies(c: Satisfies): Seq[String] = c.rule.dependencies.map(_.name)

  private def ruleName(rule: PropertyRule[?, ?]): String = rule.getClass.getName.stripSuffix("$")

  /** V106: the rule's owner type must accept the class, and its value type the values the property is read as (5.3):
    * the member's own class, or what the factory's `ValueAccess` reads it as, such as the value of a `Property[T]`
    * holder through `PropertyValueAccess` (9.3, A-V2). Where the access cannot tell, each value's class is checked.
    */
  override def declare(c: Satisfies, owner: ClassDescriptor[?], property: MemberProperty[?, ?], valueClass: Option[Class[?]]): Unit =
    val rule = c.rule
    if !rule.ownerClass.runtimeClass.isAssignableFrom(owner.runtimeClass) then
      throw new ConstraintDeclarationException(
        s"V106: ${ruleName(rule)} is a rule on ${rule.ownerClass.runtimeClass.getName}, but is declared on ${owner.fullName}.${property.name}"
      )
    valueClass.foreach { read =>
      val declared = ConstraintValidator.boxed(read)
      val expected = ConstraintValidator.boxed(rule.valueClass.runtimeClass)
      if !expected.isAssignableFrom(declared) && !declared.isAssignableFrom(expected) then
        val as = if read == property.runtimeClass then "" else s", read as ${read.getName}"
        throw new ConstraintDeclarationException(
          s"V106: ${ruleName(rule)} checks values of ${rule.valueClass.runtimeClass.getName}, but ${owner.fullName}.${property.name} is a ${property.runtimeClass.getName}$as"
        )
    }

  def isValid(value: Any, c: Satisfies, values: PropertyValues, context: ConstraintContext): Boolean =
    val rule = c.rule.asInstanceOf[PropertyRule[Any, Any]]
    if !ConstraintValidator.boxed(rule.valueClass.runtimeClass).isInstance(value) then
      throw new ConstraintDeclarationException(s"V106: ${ruleName(rule)} checks values of ${rule.valueClass.runtimeClass.getName}, not ${value.getClass.getName}")
    rule.isValid(value, snapshot(values), context)

  override def isValidAbsent(c: Satisfies, values: PropertyValues, context: ConstraintContext): Boolean =
    c.rule.asInstanceOf[PropertyRule[Any, Any]].isValidAbsent(snapshot(values), context)

  private def snapshot(values: PropertyValues): Snapshot[Any] = new Snapshot[Any]:
    def apply[W](dependency: Dependency[Any, W]): W = values(dependency.name).asInstanceOf[W]
