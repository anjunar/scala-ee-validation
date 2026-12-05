package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.reflection.{ClassDescriptor, Property as MemberProperty}
import com.anjunar.scalaee.validation.{ConstraintDeclarationException, Dependency, PropertyRule, Snapshot}
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

import java.util.regex.{Pattern as JPattern, PatternSyntaxException}

// The validators of the built-in constraints (ARCHITECTURE.md 4.4, 5.2). Stateless objects: they are the arguments of
// the constraints' @Constraint(validatedBy = ...), and must therefore be public, though they are not API.

object NotNullValidator extends ConstraintValidator[NotNull, Any]:
  def isValid(value: Any, constraint: NotNull, context: ConstraintContext): Boolean = true
  override def isValidAbsent(constraint: NotNull): Boolean = false
  override def isValidNone(constraint: NotNull): Boolean   = false

object NullValidator extends ConstraintValidator[Null, Any]:
  def isValid(value: Any, constraint: Null, context: ConstraintContext): Boolean = false

object AssertTrueValidator extends ConstraintValidator[AssertTrue, java.lang.Boolean]:
  def isValid(value: java.lang.Boolean, constraint: AssertTrue, context: ConstraintContext): Boolean = value.booleanValue

object AssertFalseValidator extends ConstraintValidator[AssertFalse, java.lang.Boolean]:
  def isValid(value: java.lang.Boolean, constraint: AssertFalse, context: ConstraintContext): Boolean = !value.booleanValue

/** Blank means `Character.isWhitespace` for every character, as in Hibernate Validator. */
object NotBlankValidator extends ConstraintValidator[NotBlank, CharSequence]:
  def isValid(value: CharSequence, constraint: NotBlank, context: ConstraintContext): Boolean =
    var i = 0
    while i < value.length do
      if !Character.isWhitespace(value.charAt(i)) then return true
      i += 1
    false
  override def isValidAbsent(constraint: NotBlank): Boolean = false

object NotEmptyValidator extends ConstraintValidator[NotEmpty, Any]:
  override def accepts(value: Any): Boolean = Values.sizeOf(value).isDefined
  def isValid(value: Any, constraint: NotEmpty, context: ConstraintContext): Boolean = Values.sizeOf(value).exists(_ > 0)
  override def isValidAbsent(constraint: NotEmpty): Boolean = false

private def sizeIn(n: Int, c: Size): Boolean = n >= c.min && n <= c.max

object SizeOfCharSequence extends ConstraintValidator[Size, CharSequence]:
  def isValid(value: CharSequence, c: Size, context: ConstraintContext): Boolean = sizeIn(value.length, c)

object SizeOfIterable extends ConstraintValidator[Size, Iterable[?]]:
  def isValid(value: Iterable[?], c: Size, context: ConstraintContext): Boolean = sizeIn(value.size, c)

object SizeOfJavaCollection extends ConstraintValidator[Size, java.util.Collection[?]]:
  def isValid(value: java.util.Collection[?], c: Size, context: ConstraintContext): Boolean = sizeIn(value.size, c)

object SizeOfJavaMap extends ConstraintValidator[Size, java.util.Map[?, ?]]:
  def isValid(value: java.util.Map[?, ?], c: Size, context: ConstraintContext): Boolean = sizeIn(value.size, c)

object SizeOfArray extends ConstraintValidator[Size, AnyRef]:
  override def accepts(value: Any): Boolean = value != null && value.getClass.isArray
  def isValid(value: AnyRef, c: Size, context: ConstraintContext): Boolean = Values.sizeOf(value).exists(sizeIn(_, c))

object PatternValidator extends PreparingValidator[Pattern, CharSequence, JPattern]:
  def prepare(c: Pattern): JPattern =
    try JPattern.compile(c.regexp)
    catch case e: PatternSyntaxException => throw new ConstraintDeclarationException(s"V110: @Pattern(${c.regexp}) does not compile: ${e.getDescription}")
  def check(value: CharSequence, prepared: JPattern, context: ConstraintContext): Boolean = prepared.matcher(value).matches()

object MinValidator extends ConstraintValidator[Min, Any]:
  override def accepts(value: Any): Boolean = Numbers.isNumber(value)
  def isValid(value: Any, c: Min, context: ConstraintContext): Boolean = Numbers.compareTo(value, c.value).exists(_ >= 0)

object MaxValidator extends ConstraintValidator[Max, Any]:
  override def accepts(value: Any): Boolean = Numbers.isNumber(value)
  def isValid(value: Any, c: Max, context: ConstraintContext): Boolean = Numbers.compareTo(value, c.value).exists(_ <= 0)

/** Hibernate Validator's e-mail check (AbstractEmailValidator, DomainNameUtil), ported in outline for AP0: the local
  * part and domain patterns are Hibernate's; IDN conversion (java.net.IDN, absent on Scala.js) and the full IPv6
  * literal are left out. Phase V3 ports it with Hibernate's test vectors (Q-V9).
  */
object EmailValidator extends PreparingValidator[Email, CharSequence, Option[JPattern]]:
  private val Atom       = "[a-z0-9!#$%&'*+/=?^_`{|}~\u0080-￿-]"
  private val QuotedAtom = "(?:[a-z0-9!#$%&'*.(),<>\\[\\]:;  @+/=?^_`{|}~\u0080-￿-]|\\\\\\\\|\\\\\")"
  private val LocalPart = JPattern.compile(
    s"(?:$Atom+|\"$QuotedAtom+\")(?:\\.(?:$Atom+|\"$QuotedAtom+\"))*",
    JPattern.CASE_INSENSITIVE
  )
  private val DomainChars = "[a-z\u0080-￿0-9!#$%&'*+/=?^_`{|}~]"
  private val DomainLabel = s"(?:$DomainChars-*)*$DomainChars+"
  private val Domain = JPattern.compile(
    s"$DomainLabel+(?:\\.$DomainLabel+)*|\\[[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\]|\\[IPv6:[0-9a-f:.]+\\]",
    JPattern.CASE_INSENSITIVE
  )

  def prepare(c: Email): Option[JPattern] =
    if c.regexp == ".*" then None
    else
      try Some(JPattern.compile(c.regexp))
      catch case e: PatternSyntaxException => throw new ConstraintDeclarationException(s"V110: @Email(regexp = ${c.regexp}): ${e.getDescription}")

  def check(value: CharSequence, prepared: Option[JPattern], context: ConstraintContext): Boolean =
    val s = value.toString
    if s.isEmpty then return true
    val at = s.lastIndexOf('@')
    if at < 0 then return false
    val local  = s.substring(0, at)
    val domain = s.substring(at + 1)
    local.length <= 64 && LocalPart.matcher(local).matches() &&
    !domain.endsWith(".") && domain.length <= 255 && Domain.matcher(domain).matches() &&
    prepared.forall(_.matcher(s).matches())

// ---------------------------------------------------------------------------------------------------------------
// Cross-property built-ins (5.2)

object GreaterThanValidator extends CrossPropertyValidator[GreaterThan, Any]:
  def dependencies(c: GreaterThan): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: GreaterThan, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).forall { other =>
      context.parameter("propertyValue", other)
      val r = Values.compare(value, other)
      if c.orEqual then r >= 0 else r > 0
    }

object LessThanValidator extends CrossPropertyValidator[LessThan, Any]:
  def dependencies(c: LessThan): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: LessThan, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).forall { other =>
      context.parameter("propertyValue", other)
      val r = Values.compare(value, other)
      if c.orEqual then r <= 0 else r < 0
    }

object RequiredWhenValidator extends CrossPropertyValidator[RequiredWhen, Any]:
  def dependencies(c: RequiredWhen): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: RequiredWhen, values: PropertyValues, context: ConstraintContext): Boolean = true
  override def isValidAbsent(c: RequiredWhen, values: PropertyValues, context: ConstraintContext): Boolean =
    !Values.condition(values(c.property), c.in, c.notIn, context)

object NullWhenValidator extends CrossPropertyValidator[NullWhen, Any]:
  def dependencies(c: NullWhen): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: NullWhen, values: PropertyValues, context: ConstraintContext): Boolean =
    !Values.condition(values(c.property), c.in, c.notIn, context)

object BothOrNeitherValidator extends CrossPropertyValidator[BothOrNeither, Any]:
  def dependencies(c: BothOrNeither): Seq[String] = Seq(c.property)
  def isValid(value: Any, c: BothOrNeither, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).isDefined
  override def isValidAbsent(c: BothOrNeither, values: PropertyValues, context: ConstraintContext): Boolean =
    Values.present(values(c.property)).isEmpty

object SatisfiesValidator extends CrossPropertyValidator[Satisfies, Any]:
  override def accepts(value: Any): Boolean = true
  def dependencies(c: Satisfies): Seq[String] = c.rule.dependencies.map(_.name)

  override def declare(c: Satisfies, owner: ClassDescriptor[?], property: MemberProperty[?, ?]): Unit =
    val rule = c.rule
    if !rule.ownerClass.isAssignableFrom(owner.runtimeClass) then
      throw new ConstraintDeclarationException(
        s"V106: ${rule.getClass.getName.stripSuffix("$")} is a rule on ${rule.ownerClass.getName}, but is declared on ${owner.fullName}.${property.name}"
      )
    val declared = AbstractValidator.boxed(property.runtimeClass)
    val expected = AbstractValidator.boxed(rule.valueClass)
    if !expected.isAssignableFrom(declared) && !declared.isAssignableFrom(expected) then
      throw new ConstraintDeclarationException(
        s"V106: ${rule.getClass.getName.stripSuffix("$")} checks values of ${rule.valueClass.getName}, but ${owner.fullName}.${property.name} is a ${property.runtimeClass.getName}"
      )

  def isValid(value: Any, c: Satisfies, values: PropertyValues, context: ConstraintContext): Boolean =
    val rule = c.rule.asInstanceOf[PropertyRule[Any, Any]]
    if !AbstractValidator.boxed(rule.valueClass).isInstance(value) then
      throw new ConstraintDeclarationException(
        s"${rule.getClass.getName.stripSuffix("$")} checks values of ${rule.valueClass.getName}, not ${value.getClass.getName}"
      )
    rule.isValid(value, snapshot(values), context)

  override def isValidAbsent(c: Satisfies, values: PropertyValues, context: ConstraintContext): Boolean =
    c.rule.asInstanceOf[PropertyRule[Any, Any]].isValidAbsent(snapshot(values), context)

  private def snapshot(values: PropertyValues): Snapshot[Any] = new Snapshot[Any]:
    def apply[W](dependency: Dependency[Any, W]): W = values(dependency.name).asInstanceOf[W]

// ---------------------------------------------------------------------------------------------------------------

/** Exact comparison of numbers through `java.math.BigDecimal`; floating point is accepted (4.4). */
object Numbers:
  def isNumber(v: Any): Boolean = v match
    case _: Byte | _: Short | _: Int | _: Long | _: Float | _: Double => true
    case _: BigInt | _: BigDecimal | _: java.math.BigInteger | _: java.math.BigDecimal => true
    case _ => false

  /** The exact value as `Right`; infinities as `Left(sign)`; `None` for NaN and for what is not a number. */
  def decimal(v: Any): Option[Either[Int, java.math.BigDecimal]] = v match
    case d: Double if d.isNaN      => None
    case d: Double if d.isInfinite => Some(Left(if d > 0 then 1 else -1))
    case f: Float if f.isNaN       => None
    case f: Float if f.isInfinite  => Some(Left(if f > 0 then 1 else -1))
    case d: Double                 => Some(Right(new java.math.BigDecimal(d)))
    case f: Float                  => Some(Right(new java.math.BigDecimal(f.toDouble)))
    case b: Byte                   => Some(Right(java.math.BigDecimal.valueOf(b.toLong)))
    case s: Short                  => Some(Right(java.math.BigDecimal.valueOf(s.toLong)))
    case i: Int                    => Some(Right(java.math.BigDecimal.valueOf(i.toLong)))
    case l: Long                   => Some(Right(java.math.BigDecimal.valueOf(l)))
    case b: BigInt                 => Some(Right(new java.math.BigDecimal(b.bigInteger)))
    case b: BigDecimal             => Some(Right(b.bigDecimal))
    case b: java.math.BigInteger   => Some(Right(new java.math.BigDecimal(b)))
    case b: java.math.BigDecimal   => Some(Right(b))
    case _                         => None

  /** The sign of `v - bound`; `None` for NaN, which satisfies no bound. */
  def compareTo(v: Any, bound: Long): Option[Int] = compare(v, java.math.BigDecimal.valueOf(bound))

  def compare(v: Any, bound: java.math.BigDecimal): Option[Int] = decimal(v).map {
    case Left(s)  => s
    case Right(d) => d.compareTo(bound)
  }

/** Helpers over values shared by the built-ins. */
object Values:
  def present(v: Any): Option[Any] = v match
    case null    => None
    case None    => None
    case Some(x) => present(x)
    case x       => Some(x)

  def sizeOf(v: Any): Option[Int] = v match
    case s: CharSequence            => Some(s.length)
    case i: Iterable[?]             => Some(i.size)
    case c: java.util.Collection[?] => Some(c.size)
    case m: java.util.Map[?, ?]     => Some(m.size)
    case a: Array[AnyRef]           => Some(a.length)
    case a: Array[Int]              => Some(a.length)
    case a: Array[Long]             => Some(a.length)
    case a: Array[Double]           => Some(a.length)
    case a: Array[Byte]             => Some(a.length)
    case a: Array[Char]             => Some(a.length)
    case a: Array[Boolean]          => Some(a.length)
    case a: Array[Short]            => Some(a.length)
    case a: Array[Float]            => Some(a.length)
    case _                          => None

  /** The sign of `v` compared with `w`: numbers exactly, otherwise through `Comparable` of the same class. */
  def compare(v: Any, w: Any): Int =
    if Numbers.isNumber(v) && Numbers.isNumber(w) then
      (Numbers.decimal(v), Numbers.decimal(w)) match
        case (Some(Right(a)), Some(Right(b))) => a.compareTo(b)
        case (Some(Left(a)), Some(Left(b)))   => Integer.compare(a, b)
        case (Some(Left(a)), Some(_))         => a
        case (Some(_), Some(Left(b)))         => -b
        case _                                => throw new ConstraintDeclarationException("NaN cannot be compared")
    else
      (v, w) match
        case (a: Comparable[?], b) if a.getClass.isInstance(b) || b.getClass.isInstance(a) =>
          a.asInstanceOf[Comparable[Any]].compareTo(b)
        case _ =>
          throw new ConstraintDeclarationException(s"cannot compare a ${v.getClass.getName} with a ${w.getClass.getName}")

  /** The string form of 5.2: an enum by its name, a Boolean as true or false, a number by its decimal form. */
  def stringForm(v: Any): String = v match
    case e: java.lang.Enum[?] => e.name()
    case s: CharSequence      => s.toString
    case b: Boolean           => b.toString
    case n if Numbers.isNumber(n) =>
      Numbers.decimal(n) match
        case Some(Right(d)) => if d.signum == 0 then "0" else d.stripTrailingZeros.toPlainString
        case _              => String.valueOf(n)
    case other => String.valueOf(other)

  /** The condition of `@RequiredWhen` and `@NullWhen`: `w` present, and its string form in `in` / not in `notIn`. */
  def condition(w: Any, in: Array[String], notIn: Array[String], context: ConstraintContext): Boolean =
    present(w) match
      case None => false
      case Some(x) =>
        val s = stringForm(x)
        context.parameter("propertyValue", s)
        (in.isEmpty || in.contains(s)) && (notIn.isEmpty || !notIn.contains(s))
