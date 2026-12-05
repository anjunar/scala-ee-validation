package com.anjunar.scalaee.validation.internal.validators

import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.*

// The validators of the built-in constraints without numbers or text formats (ARCHITECTURE.md 4.4). Stateless objects:
// they are the arguments of the constraints' @Constraint(validatedBy = ...), and must therefore be public, though they
// are not API.

object NotNullValidator extends ConstraintValidator[NotNull, Any]:
  def isValid(value: Any, constraint: NotNull, context: ConstraintContext): Boolean = true
  override def isValidAbsent(constraint: NotNull): Boolean                         = false
  override private[validation] def isValidNone(constraint: NotNull): Boolean       = false

object NullValidator extends ConstraintValidator[Null, Any]:
  def isValid(value: Any, constraint: Null, context: ConstraintContext): Boolean = false

object AssertTrueValidator extends ConstraintValidator[AssertTrue, java.lang.Boolean]:
  def isValid(value: java.lang.Boolean, constraint: AssertTrue, context: ConstraintContext): Boolean = value.booleanValue

object AssertFalseValidator extends ConstraintValidator[AssertFalse, java.lang.Boolean]:
  def isValid(value: java.lang.Boolean, constraint: AssertFalse, context: ConstraintContext): Boolean = !value.booleanValue

/** Blank means `Character.isWhitespace` for every character, as in Hibernate Validator (E-V25). */
object NotBlankValidator extends ConstraintValidator[NotBlank, CharSequence]:
  def isValid(value: CharSequence, constraint: NotBlank, context: ConstraintContext): Boolean =
    var i = 0
    while i < value.length do
      if !Character.isWhitespace(value.charAt(i)) then return true
      i += 1
    false
  override def isValidAbsent(constraint: NotBlank): Boolean = false

object NotEmptyValidator extends ConstraintValidator[NotEmpty, Any]:
  override def accepts(value: Any): Boolean                                          = Values.sizeOf(value).isDefined
  override def acceptsDeclared(declared: Class[?]): Boolean                          = Values.hasSize(declared)
  def isValid(value: Any, constraint: NotEmpty, context: ConstraintContext): Boolean = Values.sizeOf(value).exists(_ > 0)
  override def isValidAbsent(constraint: NotEmpty): Boolean                          = false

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
  override def accepts(value: Any): Boolean                                = value.isInstanceOf[Array[?]]
  override def acceptsDeclared(declared: Class[?]): Boolean                = Values.isArrayClass(declared)
  def isValid(value: AnyRef, c: Size, context: ConstraintContext): Boolean = Values.sizeOf(value).exists(sizeIn(_, c))

object LengthValidator extends ConstraintValidator[Length, CharSequence]:
  def isValid(value: CharSequence, c: Length, context: ConstraintContext): Boolean =
    value.length >= c.min && value.length <= c.max

object CodePointLengthValidator extends ConstraintValidator[CodePointLength, CharSequence]:
  def isValid(value: CharSequence, c: CodePointLength, context: ConstraintContext): Boolean =
    val n = Character.codePointCount(value, 0, value.length)
    n >= c.min && n <= c.max

/** Hibernate's check: duplicates by equality, reported as the parameter `{duplicates}`, which the core formats joined by
  * ", " (8.5). Equality is Scala's `==` (4.4), but NaN is a duplicate of NaN, as Java's `equals` has it: `==` holds
  * between two NaNs only when they are the same object, which a native image's constant folding makes them, and the
  * JVM's boxing does not.
  */
private def unique(elements: Iterator[Any], context: ConstraintContext): Boolean =
  val seen       = scala.collection.mutable.HashSet.empty[Any]
  val duplicates = elements.filterNot(e => seen.add(uniqueKey(e))).toVector
  if duplicates.isEmpty then true
  else
    context.parameter("duplicates", duplicates)
    false

private object NaNKey
private def uniqueKey(e: Any): Any = e match
  case d: Double if d.isNaN => NaNKey
  case f: Float if f.isNaN  => NaNKey
  case other                => other

object UniqueElementsOfIterable extends ConstraintValidator[UniqueElements, Iterable[?]]:
  def isValid(value: Iterable[?], c: UniqueElements, context: ConstraintContext): Boolean = unique(value.iterator, context)

object UniqueElementsOfJavaCollection extends ConstraintValidator[UniqueElements, java.util.Collection[?]]:
  def isValid(value: java.util.Collection[?], c: UniqueElements, context: ConstraintContext): Boolean =
    unique(Values.elements(value).get, context)

object UniqueElementsOfArray extends ConstraintValidator[UniqueElements, AnyRef]:
  override def accepts(value: Any): Boolean = value.isInstanceOf[Array[?]]
  override def acceptsDeclared(declared: Class[?]): Boolean = Values.isArrayClass(declared)
  def isValid(value: AnyRef, c: UniqueElements, context: ConstraintContext): Boolean =
    unique(Values.elements(value).get, context)
