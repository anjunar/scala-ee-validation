package com.anjunar.scalaee.validation

import com.anjunar.scalaee.validation.metadata.ConstraintDescriptor
import com.anjunar.scalaee.validation.spi.MessageCatalog

import scala.collection.immutable.ListMap

/** One node of a path (ARCHITECTURE.md 7.2). */
enum PathNode:
  case Property(name: String)
  case Index(index: Int)
  case Key(key: Any)    // a map value's key
  case MapKey(key: Any) // a map key itself (6.4)

/** A path from the root object, as a plain sequence of nodes (7.2). */
final case class Path(nodes: Vector[PathNode]):
  def /(name: String): Path          = Path(nodes :+ PathNode.Property(name))
  def atIndex(index: Int): Path      = Path(nodes :+ PathNode.Index(index))
  def atKey(key: Any): Path          = Path(nodes :+ PathNode.Key(key))
  def atMapKey(key: Any): Path       = Path(nodes :+ PathNode.MapKey(key))
  def ++(more: Vector[PathNode]): Path = if more.isEmpty then this else Path(nodes ++ more)
  def isRoot: Boolean                = nodes.isEmpty

  /** For people and logs: `addresses[1].zip`, `quotas<key>[DE]`. */
  def render: String =
    val b = new StringBuilder
    nodes.foreach {
      case PathNode.Property(n) => if b.nonEmpty then b += '.'; b ++= n
      case PathNode.Index(i)    => b += '['; b ++= i.toString; b += ']'
      case PathNode.Key(k)      => b += '['; b ++= String.valueOf(k); b += ']'
      case PathNode.MapKey(k)   => b ++= "<key>["; b ++= String.valueOf(k); b += ']'
    }
    b.result()

  /** For JSON and forms: `Vector("addresses", 1, "zip")`. */
  def segments: Vector[Any] = nodes.map {
    case PathNode.Property(n) => n
    case PathNode.Index(i)    => i
    case PathNode.Key(k)      => k
    case PathNode.MapKey(k)   => k
  }

  override def toString: String = render

object Path:
  val root: Path = Path(Vector.empty)
  def of(names: String*): Path = Path(names.toVector.map(PathNode.Property(_)))

/** A failed constraint (7.1). */
final case class Violation(
    path: Path,
    constraint: ConstraintDescriptor,
    messageTemplate: String,
    parameters: Map[String, Any],
    message: String,
    invalidValue: Any,
    rootClass: String,
    leaf: AnyRef
):
  override def toString: String = s"Violation(${path.render}, @${constraint.name}, $message)"

/** A cross-property constraint that was not evaluated because a dependency failed (5.6), or because the call had no
  * instance (`validateValue`).
  */
final case class Skipped(path: Path, constraint: ConstraintDescriptor)

/** A constraint that a partial call evaluated, with or without a violation: what live validation replaces (5.9, 7.1). */
final case class Evaluated(path: Path, constraint: ConstraintDescriptor)

/** The result of a call, in the order of 6.5 (7.1). */
final case class Violations(all: Vector[Violation], skipped: Vector[Skipped], evaluated: Vector[Evaluated]):
  def isEmpty: Boolean  = all.isEmpty
  def nonEmpty: Boolean = all.nonEmpty
  def size: Int         = all.size
  def at(path: Path): Vector[Violation] = all.filter(_.path == path)
  def byProperty: ListMap[Path, Vector[Violation]] =
    all.foldLeft(ListMap.empty[Path, Vector[Violation]])((m, v) => m.updated(v.path, m.getOrElse(v.path, Vector.empty) :+ v))

  /** Throws [[ConstraintViolationException]] unless empty. */
  def orThrow(): Unit = if nonEmpty then throw new ConstraintViolationException(this)

  /** As `all`, as `<path>: <message>` lines, for logs and tests. */
  def lines: Vector[String] = all.map(v => s"${v.path.render}: ${v.message}")

  /** The same violations with their messages interpolated again, for another locale and catalogs (8.6). The built-in
    * catalog is consulted after `catalogs`, as by a factory; the locale chain ends at `locale`'s parents and the root.
    */
  def render(locale: LocaleTag, catalogs: MessageCatalog*): Violations =
    val interpolator = internal.Interpolator(catalogs.toVector, LocaleTag.Root, spi.ValueFormatter.Default)
    copy(all = all.map(v => v.copy(message = interpolator.interpolate(v.messageTemplate, v.parameters, locale, internal.Engine.labelKey(v)))))

object Violations:
  val empty: Violations = Violations(Vector.empty, Vector.empty, Vector.empty)

/** The base of the framework's exceptions (7.3); also an undescribed cascade target (6.3), a missing extension (6.6), and
  * a closed factory.
  */
class ValidationException(message: String, cause: Throwable = null) extends RuntimeException(message, cause)

/** A constraint class is malformed (4.1), or a composition contains itself (4.3). */
final class ConstraintDefinitionException(message: String) extends ValidationException(message)

/** A constraint is declared where it cannot apply (4.2, 5.2). */
final class ConstraintDeclarationException(message: String) extends ValidationException(message)

/** A cyclic group sequence, or a sequence member that is not a group (4.5). */
final class GroupDefinitionException(message: String) extends ValidationException(message)

/** Thrown by `Violations.orThrow()`. */
final class ConstraintViolationException(val violations: Violations)
    extends ValidationException(violations.all.map(v => s"${v.path.render}: ${v.message}").mkString("; "))
