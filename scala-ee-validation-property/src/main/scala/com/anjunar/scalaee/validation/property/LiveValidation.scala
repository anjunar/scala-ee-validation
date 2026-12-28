package com.anjunar.scalaee.validation.property

import com.anjunar.scalaee.property.{ListProperty, Property, ReadOnlyListProperty, ReadOnlyProperty, Subscription}
import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.property.resolution.LogicalProperty
import com.anjunar.scalaee.reflection.TypeToken
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.internal.{Engine, ValidatorImpl}
import com.anjunar.scalaee.validation.metadata.{ClassConstraints, ConstraintDescriptor, ConstraintNode}
import com.anjunar.scalaee.validation.spi.PropertyDeclaration

import scala.collection.mutable

/** Live validation of an object whose properties are Property Framework holders, for forms (ARCHITECTURE.md 9.3).
  *
  * {{{
  * val live = LiveValidation(form, validator)  // FailFast.FirstPerProperty by default (6.5)
  * live.violations(_.end)                      // ReadOnlyListProperty[Violation]: this field's violations
  * live.messages(_.title)                      // ReadOnlyListProperty[String]: what a control shows
  * live.isValid                                // ReadOnlyProperty[Boolean]
  * live.close()                                // ends every subscription
  * }}}
  *
  * The validator's factory must read values through [[PropertyValueAccess]]; an injected `Validator`, CDI's client
  * proxy, will do (9.4: a `ValueAccess` bean in a pseudo-scope gives the factory the access). On creation the object is
  * validated, and every stable holder whose change can change a result is observed: the object's own, and those of the
  * objects that `@Valid` reaches. A change calls `validateAffected` with the changed name (5.9): it re-runs the changed
  * property's constraints and the cross-property constraints that depend on it, nothing else, and their results replace
  * the earlier ones per property and constraint. A change of a property that cascades also attaches to the objects it
  * now reaches and detaches from those it no longer reaches.
  *
  * Results are kept without fail-fast and the fail-fast mode is applied to the whole when they are published, so that
  * after the last delivery of a batch the violations equal those of one `validate` call with the same groups and mode,
  * in the order of 6.5 (A-V7). A group sequence differs by design: it is passed per change, so a field stops at its own
  * first failing group.
  *
  * Not observed: plain members (a `var` that is not a holder fires no event), holders that are not stable (a `def`
  * that returns a holder, Prop. 12.3), a holder that the application replaces, and changes inside an object that a
  * cross-property constraint reads (5.9). [[unobserved]] lists the first two; [[revalidate]] validates everything again
  * and re-reads every holder.
  *
  * Thread-confined, as the properties it observes are (Prop. 16).
  */
final class LiveValidation[T <: AnyRef] private (
    val target: T,
    validator: ValidatorImpl,
    val failFast: FailFast,
    val groups: Seq[Class[?]]
):

  private val engine = validator.engine
  private val access = engine.access match
    case a: PropertyValueAccess => a
    case _ =>
      throw new IllegalArgumentException(
        "LiveValidation reads holders through PropertyValueAccess: build the factory with " +
          "ValidatorFactory.builder.valueAccess(PropertyValueAccess.default), or with CDI declare a ValueAccess bean that " +
          "is PropertyValueAccess.default, @Dependent or @Singleton (9.4)"
      )
  private val rootObject = engine.unwrapper.unwrap(target)
  private val rootClass  = Engine.className(target)
  private val rootMeta   = engine.metadataOf(rootObject.getClass)
  private val rootToken  = new TypeToken[Any](rootMeta.descriptor.tpe) // the root of the canonical paths (Q-V21)

  /** One object that live validation observes: the target, or one that `@Valid` reaches from it at `prefix`, whose
    * canonical steps (Q-V21) are `steps`.
    */
  private final class Node(val obj: AnyRef, val prefix: Path, val steps: Vector[PathStep], val onPath: List[AnyRef],
      val declarations: Vector[PropertyDeclaration]):
    val meta: ClassConstraints[?] = engine.metadataOf(obj.getClass, declarations)
    /** The property each path node stands for. */
    val byNode: Map[PathNode, String] = meta.properties.iterator.map(pc => (PathNode.Property(pathName(meta, pc.name)): PathNode) -> pc.name).toMap
    /** Per constrained property, its own violations without fail-fast, relative to `obj`, in the order of 6.5. */
    val own: mutable.HashMap[String, Vector[Violation]] = mutable.HashMap.empty
    /** Per cascading property, the objects it reaches. */
    val children: mutable.HashMap[String, Vector[Node]]  = mutable.HashMap.empty
    val subscriptions: mutable.ArrayBuffer[Subscription] = mutable.ArrayBuffer.empty
    val unobserved: mutable.ArrayBuffer[String]          = mutable.ArrayBuffer.empty

    def close(): Unit =
      subscriptions.foreach(_.close())
      subscriptions.clear()
      children.valuesIterator.foreach(_.foreach(_.close()))
      children.clear()

  private var closed     = false
  private var root: Node = null

  /** Every violation; kept from the first call of `violations` on, and until then not gathered on a change. */
  private var all: ListProperty[Violation] = null
  private val valid                        = Property(true)
  private val fields = mutable.HashMap.empty[String, (ListProperty[Violation], ListProperty[String])]

  attach()

  // -------------------------------------------------------------------------------------------------------------------
  // The API

  /** Every violation, in the order of 6.5. Kept up to date from its first call on: a form that shows only its fields'
    * violations does not pay for gathering every violation on each change.
    */
  def violations: ReadOnlyListProperty[Violation] =
    if all == null then all = ListProperty[Violation](current*)
    all

  /** The violations of the target's property `name` and of what it contains (its elements, the objects it cascades
    * into): what a form's control for it shows.
    */
  def violations(name: String): ReadOnlyListProperty[Violation] = field(name)._1

  /** Violations addressed to the aggregate itself by object-level constraints. */
  def objectViolations: ReadOnlyListProperty[Violation] = field("", objectLevel = true)._1

  inline def violations(inline property: T => Any): ReadOnlyListProperty[Violation] =
    violations(PropertyRef.name[T, Any](property))

  /** The messages of `violations(name)`. */
  def messages(name: String): ReadOnlyListProperty[String] = field(name)._2

  inline def messages(inline property: T => Any): ReadOnlyListProperty[String] =
    messages(PropertyRef.name[T, Any](property))

  /** True while there is no violation. */
  def isValid: ReadOnlyProperty[Boolean] = valid

  /** The members whose changes live validation does not notice, each as `<path>: <reason>`: plain `var`s and holders
    * that are not stable, among those whose change can change a result.
    */
  def unobserved: Vector[String] =
    val b = Vector.newBuilder[String]
    def walk(n: Node): Unit =
      b ++= n.unobserved
      n.meta.properties.foreach(pc => n.children.get(pc.name).foreach(_.foreach(walk)))
    if root != null then walk(root)
    b.result()

  /** Validates everything again and re-reads every holder: after a change that live validation cannot observe. */
  def revalidate(): Unit =
    if closed then throw new IllegalStateException("LiveValidation is closed")
    if root != null then root.close()
    attach()

  /** Ends every subscription; the properties keep their last values. Closing twice is harmless. */
  def close(): Unit =
    if !closed then
      closed = true
      violations // its last value, taken while the cascaded objects are still attached
      if root != null then root.close()

  // -------------------------------------------------------------------------------------------------------------------
  // Attaching

  private def attach(): Unit =
    root = node(rootObject, Path.root, Vector.empty, Nil).orNull
    publish()

  /** The node of `obj` at `prefix`, validated and observed; `None` on a cycle (BV 5.7.1). */
  private def node(obj: AnyRef, prefix: Path, steps: Vector[PathStep], onPath: List[AnyRef],
      declarations: Vector[PropertyDeclaration] = Vector.empty): Option[Node] =
    if onPath.exists(_ eq obj) then None
    else
      val n     = new Node(obj, prefix, steps, onPath, declarations)
      val names = n.meta.properties.map(_.name)
      val objectRules = n.meta.objectConstraints
      val affected = names.toSet ++ objectRules.flatMap(_.dependencies)
      if affected.nonEmpty || objectRules.nonEmpty then
        val ordinary = if affected.nonEmpty then validator.validateContextAffected(obj, affected, declarations, groups*).all else Vector.empty
        val constantRules = objectRules.filter(_.dependencies.isEmpty)
        val constantViolations = if constantRules.nonEmpty then
          validator.validate(obj, groups*).all.filter(v => v.path.isRoot && constantRules.exists(_ eq v.constraint))
        else Vector.empty
        val vs = byProperty(n, ordinary ++ constantViolations)
        names.foreach(name => n.own(name) = vs.getOrElse(name, Vector.empty))
        if objectRules.nonEmpty then n.own("") = ordered(n.meta, "", vs.getOrElse("", Vector.empty))
      n.meta.properties.foreach(pc => if pc.node.cascadesAnywhere then n.children(pc.name) = cascade(n, pc.name))
      observe(n)
      Some(n)

  /** The nodes that `@Valid` reaches from `n`'s property `name`, as the engine's cascade walks it (6.3). */
  private def cascade(n: Node, name: String): Vector[Node] =
    if !engine.traversal.isReachable(n.obj, name) || !engine.traversal.isCascadable(n.obj, name) then Vector.empty
    else
      val pc    = n.meta.property(name).get
      val value = access.get(n.obj, n.meta.member(name).get)
      val b     = Vector.newBuilder[Node]
      val on    = n.obj :: n.onPath
      def at(path: Path, pn: PathNode): Path = if pn == null then path else Path(path.nodes :+ pn)
      def stepsAt(steps: Vector[PathStep], pn: PathNode): Vector[PathStep] = pn match
        case null              => steps
        case PathNode.Index(_) => steps :+ PathStep.Element
        case _                 => steps :+ PathStep.Value // foreachElement gives an index or a map value's key
      def walk(cn: ConstraintNode, v: Any, path: Path, steps: Vector[PathStep]): Unit =
        if cn.cascades || cn.nested.nonEmpty then
          Engine.foreachTarget(v) { (pn, x) =>
            x match
              case r: AnyRef => b ++= node(engine.unwrapper.unwrap(r), at(path, pn), stepsAt(steps, pn), on, cn.nested)
              case _         => ()
          }
        cn.each.filter(_.cascadesAnywhere).foreach(en => Engine.foreachElement(v)((pn, x) => walk(en, x, at(path, pn), stepsAt(steps, pn))))
        cn.eachKey.filter(_.cascadesAnywhere).foreach(kn => Engine.foreachKey(v)(k => walk(kn, k, path.atMapKey(k), steps :+ PathStep.Key)))
        cn.eachValue.filter(_.cascadesAnywhere).foreach(vn => Engine.foreachEntry(v)((k, x) => walk(vn, x, path.atKey(k), steps :+ PathStep.Value)))
      walk(pc.node, value, n.prefix / pathName(n.meta, name), n.steps :+ PathStep.Member(name))
      b.result()

  /** Subscribes to every holder of `n.obj` whose change can change a result: a constrained property's, and that of a
    * property a cross-property constraint reads.
    */
  private def observe(n: Node): Unit =
    access.modelOf(n.obj).foreach { model =>
      model.properties.foreach { p =>
        val name = p.name
        if n.meta.property(name).isDefined || n.meta.dependents(name).nonEmpty then
          val where = (n.prefix / pathName(n.meta, name)).render
          p match
            case _: LogicalProperty.Plain[?] =>
              if p.isWritable then n.unobserved += s"$where: a plain var, which fires no event"
            case _ if !p.isStable =>
              n.unobserved += s"$where: its holder is not stable (${p.reason})"
            case _ =>
              PropertyValueAccess.holder(p, n.obj) match
                case Some(h) => n.subscriptions += h.onInvalidate(() => changed(n, name))
                case None    => n.unobserved += s"$where: it holds no property"
      }
    }

  // -------------------------------------------------------------------------------------------------------------------
  // Changes

  /** `name` of `n.obj` changed: its constraints and those depending on it run again (5.9), and replace their earlier
    * results; if it cascades, its children are attached again.
    */
  private def changed(n: Node, name: String): Unit =
    if !closed then
      val meta = n.meta
      if meta.member(name).isDefined then
        val fresh      = byProperty(n, validator.validateContextAffected(n.obj, Set(name), n.declarations, groups*).all)
        val dependents = meta.dependents(name)
        // The changed property: every constraint of it ran, so its result is the new one.
        if meta.property(name).isDefined then n.own(name) = fresh.getOrElse(name, Vector.empty)
        // Each other property with a constraint that reads it: those constraints are replaced, the others kept.
        dependents.iterator.map(_._1).filter(_ != name).distinct.foreach { d =>
          val rerun: Seq[ConstraintDescriptor] = dependents.collect { case (`d`, c) => c }
          val kept                             = n.own.getOrElse(d, Vector.empty).filterNot(v => rerun.exists(_ eq v.constraint))
          n.own(d) = ordered(meta, d, kept ++ fresh.getOrElse(d, Vector.empty))
        }
        if meta.property(name).exists(_.node.cascadesAnywhere) then
          n.children.get(name).foreach(_.foreach(_.close()))
          n.children(name) = cascade(n, name)
        // The target's properties whose violations this change can change: at the target, the changed one and those
        // with a cross-property constraint that reads it; below a cascade, the one the object hangs under.
        val affected =
          if n eq root then dependents.iterator.map(_._1).toSet + name
          else n.prefix.nodes.headOption.flatMap(root.byNode.get).toSet
        publish(Some(affected))

  /** The violations of a call on `n.obj`, by the property they belong to, with the target as their root (7.1). */
  private def byProperty(n: Node, vs: Vector[Violation]): Map[String, Vector[Violation]] =
    vs.groupBy(v => v.path.nodes.headOption.flatMap(n.byNode.get).getOrElse(""))
      .view
      .mapValues(_.map(v => if v.rootClass == rootClass then v else keepPath(v, v.copy(rootClass = rootClass))))
      .toMap

  /** `moved` with `v`'s canonical path, which `copy` does not take over. */
  private def keepPath(v: Violation, moved: Violation): Violation = v.propertyPath.fold(moved)(moved.withPropertyPath)

  /** `v`, found at `n`, with the target as its root: its path under `n.prefix`, its canonical path under `n.steps`. */
  private def prefixed(n: Node, v: Violation): Violation =
    val moved = v.copy(path = n.prefix ++ v.path.nodes)
    v.propertyPath.fold(moved)(p => moved.withPropertyPath(PropertyPath.fromSteps(rootToken, (n.steps ++ p.steps)*)))

  /** A property's violations in the order of 6.5: simple constraints as they were, then cross-property ones in their
    * declaration order.
    */
  private def ordered(meta: ClassConstraints[?], name: String, vs: Vector[Violation]): Vector[Violation] =
    val declared = if name.isEmpty then meta.objectConstraints else meta.property(name).map(_.constraints).getOrElse(Vector.empty)
    def rank(v: Violation): Int =
      if !v.constraint.crossProperty then -1
      else
        val i = declared.indexWhere(_ eq v.constraint)
        if i < 0 then Int.MaxValue else i
    vs.sortBy(rank) // stable: the simple ones keep their order

  private def pathName(meta: ClassConstraints[?], name: String): String = engine.names.name(meta.descriptor, name)

  // -------------------------------------------------------------------------------------------------------------------
  // Publishing

  /** The violations of `n` and its children in the order of 6.5: simple constraints, cross-property ones, cascades. */
  private def collect(n: Node, b: mutable.Builder[Violation, Vector[Violation]]): Unit =
    def add(cross: Boolean): Unit =
      n.meta.properties.foreach { pc =>
        n.own.get(pc.name).foreach(_.foreach { v =>
          if v.constraint.crossProperty == cross then b += (if n.prefix.isRoot then v else prefixed(n, v))
        })
      }
    add(cross = false)
    add(cross = true)
    n.own.get("").foreach(_.foreach(v => b += (if n.prefix.isRoot then v else prefixed(n, v))))
    n.meta.properties.foreach(pc => n.children.get(pc.name).foreach(_.foreach(collect(_, b))))

  /** Everything, with the fail-fast mode applied (6.5). */
  private def current: Vector[Violation] =
    if root == null then Vector.empty
    else
      val b = Vector.newBuilder[Violation]
      collect(root, b)
      val vs = b.result()
      failFast match
        case FailFast.Off            => vs
        case FailFast.FirstViolation => vs.take(1)
        case FailFast.FirstPerProperty =>
          val seen = mutable.HashSet.empty[Path]
          vs.filter(v => seen.add(v.path))

  private def under(name: String, vs: Vector[Violation]): Vector[Violation] =
    if name.isEmpty then vs.filter(_.path.isRoot)
    else
      val head = PathNode.Property(pathName(rootMeta, name))
      vs.filter(_.path.nodes.headOption.contains(head))

  /** The violations of the target's property `name` and of what it cascades into: `under(name, current)`, gathered
    * from that property alone. `FirstViolation` keeps the first violation of all, so it needs everything.
    */
  private def ofField(name: String): Vector[Violation] =
    if root == null then Vector.empty
    else if failFast == FailFast.FirstViolation then under(name, current)
    else
      val b = Vector.newBuilder[Violation]
      root.own.get(name).foreach { vs =>
        vs.foreach(v => if !v.constraint.crossProperty then b += v)
        vs.foreach(v => if v.constraint.crossProperty then b += v)
      }
      root.children.get(name).foreach(_.foreach(collect(_, b)))
      val vs = b.result()
      if failFast == FailFast.Off then vs
      else
        val seen = mutable.HashSet.empty[Path]
        vs.filter(v => seen.add(v.path))

  /** True while no object holds a violation; allocates nothing. */
  private def noViolation(n: Node): Boolean =
    n == null || (n.own.valuesIterator.forall(_.isEmpty) && n.children.valuesIterator.forall(_.forall(noViolation)))

  /** Publishes the results: `isValid`, every violation if `violations` was asked for, and the fields named in
    * `affected`, or every field. A change publishes only the fields it can change, so that its cost does not grow with
    * the number of fields a form shows (XR-UI8 of Scala EE UI).
    */
  private def publish(affected: Option[Set[String]] = None): Unit =
    Property.batch {
      if all != null then
        val vs = current
        if all.snapshot != vs then all.setAll(vs)
      valid.set(noViolation(root))
      if affected.isEmpty || failFast == FailFast.FirstViolation then
        fields.foreach { case (name, (fv, fm)) => update(fv, fm, ofField(name)) }
      else affected.get.foreach(name => fields.get(name).foreach((fv, fm) => update(fv, fm, ofField(name))))
    }

  private def update(fv: ListProperty[Violation], fm: ListProperty[String], vs: Vector[Violation]): Unit =
    if fv.snapshot != vs then fv.setAll(vs)
    val ms = vs.map(_.message)
    if fm.snapshot != ms then fm.setAll(ms)

  private def field(name: String, objectLevel: Boolean = false): (ListProperty[Violation], ListProperty[String]) =
    if !objectLevel && rootMeta.member(name).isEmpty then
      throw new IllegalArgumentException(s"${rootMeta.descriptor.fullName} has no property $name")
    fields.getOrElseUpdate(
      name, {
        // Once closed, the cascaded objects are detached: the last value of everything holds the answer.
        val vs = if closed then under(name, violations.snapshot) else ofField(name)
        (ListProperty[Violation](vs*), ListProperty[String](vs.map(_.message)*))
      }
    )

object LiveValidation:
  /** Live validation of `target` with `validator`'s factory and locale, `failFast` (6.5) and `groups`. */
  def apply[T <: AnyRef](
      target: T,
      validator: Validator,
      failFast: FailFast = FailFast.FirstPerProperty,
      groups: Seq[Class[?]] = Nil
  ): LiveValidation[T] =
    if target == null then throw new IllegalArgumentException("cannot validate null")
    // The results are kept without fail-fast; `failFast` applies when they are published. Asked of the validator itself,
    // so that a client proxy of CDI (an injected `Validator`, 9.4) answers with the validator it stands for (A-V3, 1.1).
    validator.withFailFast(FailFast.Off) match
      case v: ValidatorImpl => new LiveValidation[T](target, v, failFast, groups)
      case _ =>
        throw new IllegalArgumentException(s"LiveValidation needs a validator of a ValidatorFactory, not ${validator.getClass.getName}")
