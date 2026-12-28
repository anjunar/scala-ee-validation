package com.anjunar.scalaee.validation.internal

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.reflection.{Reflection, TypeToken, Property as MemberProperty}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.metadata.*
import com.anjunar.scalaee.validation.spi.*

import java.util.concurrent.ConcurrentHashMap
import scala.annotation.StaticAnnotation
import scala.collection.mutable
import scala.collection.mutable.ArrayBuffer

/** What a factory holds: the metadata cache and the SPIs (ARCHITECTURE.md 6.8, 12.4). Immutable apart from the cache. */
private[validation] final class Engine(
    builder: MetadataBuilder,
    val access: ValueAccess,
    val traversal: TraversalPolicy,
    val unwrapper: Unwrapper,
    val names: PropertyNameProvider,
    val interpolator: Interpolator,
    val defaultLocale: LocaleTag,
    val resolver: Option[LocaleResolver],
    val extensions: Map[ExtensionKey[?], Any],
    val crossMode: CrossPropertyMode
):
  private val cache     = new ConcurrentHashMap[Class[?], ClassPlan]()
  private val nestedCache = new ConcurrentHashMap[(Class[?], Vector[PropertyDeclaration]), ClassPlan]()
  private val sequences = new ConcurrentHashMap[Class[?], Option[Vector[Class[?]]]]()

  def metadataOf(cls: Class[?]): ClassConstraints[?] = planOf(cls).meta

  def metadataOf(cls: Class[?], declarations: Vector[PropertyDeclaration]): ClassConstraints[?] = planOf(cls, declarations).meta

  /** The metadata of a class with what this engine prepares on it (6.8): the path node of each property with its
    * external name (7.2), and its constraints split by level (6.2). Built once per class, at the first validation that
    * reaches it, and cached; metadata only, never objects.
    */
  def planOf(cls: Class[?]): ClassPlan =
    val hit = cache.get(cls)
    if hit != null then hit
    else
      val built = buildPlan(cls, Vector.empty)
      val prev  = cache.putIfAbsent(cls, built)
      if prev != null then prev else built

  def planOf(cls: Class[?], declarations: Vector[PropertyDeclaration]): ClassPlan =
    if declarations.isEmpty then planOf(cls)
    else
      val key = (cls, declarations)
      val hit = nestedCache.get(key)
      if hit != null then hit
      else
        val built = buildPlan(cls, declarations)
        val previous = nestedCache.putIfAbsent(key, built)
        if previous != null then previous else built

  private def buildPlan(cls: Class[?], declarations: Vector[PropertyDeclaration]): ClassPlan =
    val d = Reflection.registry.forClass(cls.asInstanceOf[Class[Any]]) match
      case Some(x) => x
      case None    => throw new ValidationException(s"V201: ${cls.getName} is not described by Scala EE Reflection, so it cannot be validated")
    val meta = builder.build(d, declarations)
    val plans = new Array[PropertyPlan](meta.properties.size)
    var i = 0
    while i < plans.length do
      val pc = meta.properties(i)
      plans(i) = PropertyPlan(pc, PathNode.Property(names.name(d, pc.name)))
      i += 1
    ClassPlan(meta, plans)

  /** The groups of a sequence, flattened; `None` for a plain group (4.5). */
  def sequenceOf(group: Class[?]): Option[Vector[Class[?]]] =
    val hit = sequences.get(group)
    if hit != null then hit
    else
      val built = members(group).map(flatten(group, _, Set(group)))
      sequences.putIfAbsent(group, built)
      built

  private def members(group: Class[?]): Option[Vector[Class[?]]] =
    Reflection.registry.forClass(group.asInstanceOf[Class[Any]]).flatMap(_.annotation[GroupSequence]).map(_.value.toVector)

  private def flatten(owner: Class[?], ms: Vector[Class[?]], seen: Set[Class[?]]): Vector[Class[?]] = ms.flatMap { m =>
    if seen(m) then throw new GroupDefinitionException(s"V107: the group sequence ${owner.getName} is cyclic through ${m.getName}")
    members(m) match
      case Some(inner) => flatten(m, inner, seen + m)
      case None        => Vector(m)
  }

/** One constrained property as the engine walks it. */
private[internal] final class PropertyPlan(val pc: PropertyConstraints[?], val node: PathNode):
  val name: String                           = pc.name
  val step: PathStep                         = PathStep.Member(pc.name) // its canonical step (Q-V21)
  val member: MemberProperty[?, ?]           = pc.member
  val simple: Vector[ConstraintDescriptor]   = PropertyPlan.split(pc.constraints, cross = false) // level 1
  val cross: Vector[ConstraintDescriptor]    = PropertyPlan.split(pc.constraints, cross = true)  // level 2
  val level1: Boolean                        = simple.nonEmpty || pc.node.each.isDefined || pc.node.eachKey.isDefined || pc.node.eachValue.isDefined
  val cascades: Boolean                      = pc.node.cascadesAnywhere                  // level 3

private[internal] object PropertyPlan:
  /** The constraints that are, or are not, cross-property; a loop, as the plan is built cold (A-V8). */
  def split(cs: Vector[ConstraintDescriptor], cross: Boolean): Vector[ConstraintDescriptor] =
    val b  = Vector.newBuilder[ConstraintDescriptor]
    val it = cs.iterator
    while it.hasNext do
      val c = it.next()
      if c.crossProperty == cross then b += c
    b.result()

private[internal] final class ClassPlan(val meta: ClassConstraints[?], val props: Array[PropertyPlan]):
  val hasCross: Boolean    = meta.objectConstraints.nonEmpty || ClassPlan.any(props, cascades = false)
  val hasCascades: Boolean = ClassPlan.any(props, cascades = true)

  /** The root of the canonical paths of a call on this class (Q-V21): the class as Reflection describes it. */
  lazy val root: TypeToken[?] = new TypeToken[Any](meta.descriptor.tpe)

private[internal] object ClassPlan:
  private def any(props: Array[PropertyPlan], cascades: Boolean): Boolean =
    var i = 0
    while i < props.length && !(if cascades then props(i).cascades else props(i).cross.nonEmpty) do i += 1
    i < props.length

private[validation] object Engine:
  /** The catalog key of `{propertyLabel}`: `<fully qualified class>.<property>` (8.5). */
  def labelKey(v: Violation): Option[String] = labelKey(v.parameters, v.leaf)

  def labelKey(parameters: Map[String, Any], leaf: AnyRef): Option[String] = parameters.get("property") match
    case Some(p: String) if leaf != null => Some(s"${className(leaf)}.$p")
    case _                               => None

  def className(value: Any): String = value match
    case null      => "null"
    case r: AnyRef => Reflection.ofInstance(r).map(_.fullName).getOrElse(r.getClass.getName)
    case other     => other.getClass.getName

  /** The elements of a container with their path nodes (`null` for none): `Option` content, collection elements with
    * their index, map values with their key (6.3, 6.4).
    */
  def foreachElement(v: Any)(f: (PathNode, Any) => Unit): Unit = v match
    case null | None                   => ()
    case Some(x)                       => f(null, x)
    case m: scala.collection.Map[?, ?] => m.foreachEntry((k, x) => f(PathNode.Key(k), x))
    case m: java.util.Map[?, ?] =>
      val it = m.entrySet().iterator()
      while it.hasNext do
        val e = it.next()
        f(PathNode.Key(e.getKey), e.getValue)
    case i: Iterable[?] =>
      var n  = 0
      val it = i.iterator
      while it.hasNext do
        f(PathNode.Index(n), it.next())
        n += 1
    case c: java.util.Collection[?] =>
      var n  = 0
      val it = c.iterator()
      while it.hasNext do
        f(PathNode.Index(n), it.next())
        n += 1
    case a: Array[?] =>
      var n = 0
      while n < a.length do
        f(PathNode.Index(n), a(n))
        n += 1
    case _ => ()

  /** What `@Valid` cascades into: the elements of a container, or the value itself. */
  def foreachTarget(v: Any)(f: (PathNode, Any) => Unit): Unit = v match
    case null | None => ()
    case _: Some[?] | _: Iterable[?] | _: java.util.Collection[?] | _: java.util.Map[?, ?] | _: Array[?] => foreachElement(v)(f)
    case x => f(null, x)

  def foreachKey(v: Any)(f: Any => Unit): Unit = v match
    case m: scala.collection.Map[?, ?] => m.foreachEntry((k, _) => f(k))
    case m: java.util.Map[?, ?] =>
      val it = m.keySet().iterator()
      while it.hasNext do f(it.next())
    case _ => ()

  def foreachEntry(v: Any)(f: (Any, Any) => Unit): Unit = v match
    case m: scala.collection.Map[?, ?] => m.foreachEntry((k, x) => f(k, x))
    case m: java.util.Map[?, ?] =>
      val it = m.entrySet().iterator()
      while it.hasNext do
        val e = it.next()
        f(e.getKey, e.getValue)
    case _ => ()

/** A path under construction, from the leaf up to the root (`null`); a [[Path]] is built only for a result (7.2). `step`
  * is the node's step in the canonical path (Q-V21): a property's member name, whatever its node's name, and for an
  * index, a map value's key and a map key the shared steps `Element`, `Value` and `Key`, so that no node allocates one.
  */
private[internal] final class PathRef(val parent: PathRef, val node: PathNode, val step: PathStep)

private[internal] object PathRef:
  def child(parent: PathRef, node: PathNode): PathRef = if node == null then parent else new PathRef(parent, node, stepOf(node))

  /** The canonical step of a node that names no member: an index, a key, or a custom violation's node (6.6). */
  def stepOf(node: PathNode): PathStep = node match
    case PathNode.Property(n) => PathStep.Member(n)
    case PathNode.Index(_)    => PathStep.Element
    case PathNode.Key(_)      => PathStep.Value
    case PathNode.MapKey(_)   => PathStep.Key

  /** The canonical path of `ref` followed by `extra`, from `root` (Q-V21). */
  def toPropertyPath(root: TypeToken[?], ref: PathRef, extra: Vector[PathNode]): PropertyPath[?, ?] =
    var n = extra.length
    var r = ref
    while r != null do
      n += 1
      r = r.parent
    val steps = new Array[PathStep](n)
    var i     = extra.length
    while i > 0 do
      i -= 1
      n -= 1
      steps(n) = stepOf(extra(i))
    r = ref
    while r != null do
      n -= 1
      steps(n) = r.step
      r = r.parent
    PropertyPath.fromSteps(root.asInstanceOf[TypeToken[Any]], steps*)

  def toPath(ref: PathRef): Path =
    if ref == null then Path.root
    else
      var n = 0
      var r = ref
      while r != null do
        n += 1
        r = r.parent
      val nodes = new Array[PathNode](n)
      r = ref
      while r != null do
        n -= 1
        nodes(n) = r.node
        r = r.parent
      Path(nodes.toVector)

/** Which constraints of one object a call evaluates (5.6, 5.9, 6.1). A plain class, as are the core's other internal
  * records: a case class's generated members cost a Scala.js bundle several KB each (10.3).
  */
private[internal] final class Selection(
    val reportSimple: String => Boolean,                     // level 1, reported
    val silentSimple: String => Boolean,                     // level 1, only to decide skips (5.6, partial calls)
    val cross: (String, ConstraintDescriptor) => Boolean,    // level 2
    val cascadeInto: String => Option[ClassConstraints[?] => Selection]
)

private[internal] object Selection:
  val all: ClassConstraints[?] => Selection = _ => everything
  private val intoAll                       = Some(all)
  lazy val everything: Selection            = new Selection(_ => true, _ => false, (_, _) => true, _ => intoAll)

  /** The constraints affected by a change of `changed`: their own, every dependent, and the simple constraints of the
    * dependents' dependencies, silently (5.6, 5.9).
    */
  def affected(meta: ClassConstraints[?], changed: Set[String], into: String => Option[ClassConstraints[?] => Selection]): Selection =
    val run  = changed.flatMap(meta.dependents).filter(_._2.crossProperty)
    val deps = run.flatMap(_._2.dependencies)
    new Selection(changed, n => deps(n) && !changed(n), (p, c) => run((p, c)), into)

  def property(meta: ClassConstraints[?], name: String): Selection =
    val own  = meta.property(name).toVector.flatMap(_.constraints).filter(_.crossProperty)
    val objectRules = meta.objectConstraints.filter(_.dependencies.contains(name))
    val deps = (own ++ objectRules).flatMap(_.dependencies).toSet
    new Selection(_ == name, n => deps(n) && n != name, (p, c) => p == name || (p.isEmpty && objectRules.contains(c)), _ => None)

  /** `validateChanges` with `Affected`: the changed properties and their dependents; a new value is validated whole if
    * it cascades, a merged object by its own changes (6.1).
    */
  def changes(meta: ClassConstraints[?], cs: Map[String, Change]): Selection =
    affected(
      meta,
      cs.keySet,
      name =>
        cs.get(name) match
          case Some(Change.Set(_))     => Some(all)
          case Some(Change.Merge(sub)) => Some(m => changes(m, sub))
          case None                    => None
    )

/** A custom violation added through the context (6.6). */
private final class Custom(val template: String, val nodes: Vector[PathNode], val parameters: Map[String, Any])

/** The context of one validator call; one per run, reset before each call. */
private final class Context(extensions: Map[ExtensionKey[?], Any]) extends ConstraintContext:
  var parameters: Map[String, Any] = Map.empty
  var custom: ArrayBuffer[Custom]  = null

  def reset(): Unit =
    parameters = Map.empty
    if custom != null then custom.clear()

  def parameter(name: String, value: Any): ConstraintContext = { parameters = parameters.updated(name, value); this }
  def extension[E](key: ExtensionKey[E]): E =
    extensions.get(key) match
      case Some(v) => v.asInstanceOf[E]
      case None =>
        key.default match
          case Some(d) => d()
          case None    => throw new ValidationException(s"no extension $key is registered on the factory")
  def violation(messageTemplate: String): ViolationBuilder = new ViolationBuilder:
    private val nodes  = Vector.newBuilder[PathNode]
    private var params = Map.empty[String, Any]
    def atIndex(index: Int): ViolationBuilder                 = { nodes += PathNode.Index(index); this }
    def atKey(key: Any): ViolationBuilder                     = { nodes += PathNode.Key(key); this }
    def property(name: String): ViolationBuilder              = { nodes += PathNode.Property(name); this }
    def parameter(name: String, value: Any): ViolationBuilder = { params = params.updated(name, value); this }
    def add(): Unit =
      if custom == null then custom = ArrayBuffer.empty
      custom += new Custom(messageTemplate, nodes.result(), params)

/** A failed evaluation, not yet a violation: its message is interpolated only if it is reported. */
private final class Pending(
    val constraint: ConstraintDescriptor,
    val template: String,
    val path: PathRef,
    val extra: Vector[PathNode],
    val parameters: Map[String, Any],
    val value: Any,
    val leaf: AnyRef
)

/** One call: the routine of 6.2 with its result. Not thread-safe; one per call. */
private[internal] final class Run(engine: Engine, locale: LocaleTag, failFast: FailFast, rootName: () => String, rootType: () => TypeToken[?], recordEvaluated: Boolean):
  private var out: ArrayBuffer[Violation]       = null
  private var skipped: ArrayBuffer[Skipped]     = null
  private var evaluated: ArrayBuffer[Evaluated] = null
  private var done: mutable.HashSet[(ConstraintDescriptor, Path)] = null // only when a sequence spans several passes
  private val violated                          = if failFast == FailFast.FirstPerProperty then mutable.HashSet.empty[Path] else null
  private var stopped                           = false
  private var overlays                          = List.empty[(AnyRef, Map[String, Change])]
  private val ctx                               = new Context(engine.extensions)
  private lazy val rootClass                    = rootName()
  private lazy val rootToken                    = rootType() // the root of the canonical paths (Q-V21)

  private def vec[A](b: ArrayBuffer[A]): Vector[A] = if b == null then Vector.empty else b.toVector
  private def outSize: Int                       = if out == null then 0 else out.size

  def result: Violations =
    if out == null && skipped == null && evaluated == null then Violations.empty
    else Violations(vec(out), vec(skipped), vec(evaluated))

  /** The requested plain groups in one pass, then each sequence group by group until one fails (4.5, 6.2). */
  def passes(groups: Seq[Class[?]])(body: Vector[Class[?]] => Unit): Unit =
    if groups.isEmpty then body(Run.DefaultGroups)
    else
      val requested = groups.toVector
      val seqs      = requested.flatMap(engine.sequenceOf)
      val plain     = requested.filter(engine.sequenceOf(_).isEmpty)
      if seqs.nonEmpty then done = mutable.HashSet.empty
      if plain.nonEmpty then body(plain)
      for seq <- seqs do
        var i          = 0
        var failedStep = false
        while i < seq.size && !failedStep && !stopped do
          val before = outSize
          body(Vector(seq(i)))
          failedStep = outSize > before
          i += 1

  // ---------------------------------------------------------------------------------------------------------------
  // Pending changes (validateChanges): overlays by identity

  def overlay(target: AnyRef, changes: Map[String, Change]): Unit =
    overlays = (target, changes) :: overlays
    val meta = engine.metadataOf(target.getClass)
    for (name, change) <- changes do
      val member = meta.member(name).getOrElse(throw new IllegalArgumentException(s"${Engine.className(target)} has no property $name"))
      change match
        case Change.Merge(sub) =>
          engine.access.get(target, member) match
            case Some(nested: AnyRef) => overlay(engine.unwrapper.unwrap(nested), sub) // the content of an Option
            case nested: AnyRef if nested != None => overlay(engine.unwrapper.unwrap(nested), sub)
            case _ => throw new IllegalArgumentException(s"cannot merge into ${Engine.className(target)}.$name: it holds no object")
        case Change.Set(_) => ()

  private def read(target: AnyRef, name: String, member: MemberProperty[?, ?]): Any =
    if overlays.isEmpty then engine.access.get(target, member)
    else
      overlays.collectFirst { case (o, cs) if o eq target => cs.get(name) }.flatten match
        case Some(Change.Set(v)) => v
        case _                   => engine.access.get(target, member)

  private def valuesOf(target: AnyRef, meta: ClassConstraints[?]): PropertyValues = name =>
    read(target, name, meta.member(name).getOrElse(throw new IllegalArgumentException(s"${Engine.className(target)} has no property $name")))

  // ---------------------------------------------------------------------------------------------------------------
  // The routine (6.2)

  private def applies(c: ConstraintDescriptor, groups: Vector[Class[?]]): Boolean =
    val cg = c.groups
    var i  = 0
    while i < groups.length do
      val g = groups(i)
      var j = 0
      while j < cg.length do
        if cg(j).isAssignableFrom(g) then return true
        j += 1
      i += 1
    false

  private def skip(path: PathRef, c: ConstraintDescriptor): Unit =
    if skipped == null then skipped = ArrayBuffer.empty
    skipped += Skipped(PathRef.toPath(path), c)

  def visit(obj: AnyRef, path: PathRef, onPath: List[AnyRef], groups: Vector[Class[?]], select: ClassConstraints[?] => Selection,
      declarations: Vector[PropertyDeclaration] = Vector.empty): Unit =
    if stopped then return
    val target = engine.unwrapper.unwrap(obj)
    var seen   = onPath
    while seen.nonEmpty do
      if seen.head eq target then return // the cycle rule of BV 5.7.1
      seen = seen.tail
    val plan   = engine.planOf(target.getClass, declarations)
    val meta   = plan.meta
    val sel    = select(meta)
    val props  = plan.props
    var failed = null: mutable.HashSet[String]

    // level 1: simple constraints, with their container elements
    var i = 0
    while i < props.length && !stopped do
      val pp = props(i)
      if pp.level1 then
        val report = sel.reportSimple(pp.name)
        if (report || sel.silentSimple(pp.name)) && engine.traversal.isReachable(target, pp.name) then
          if simple(pp.simple, pp.pc.node, read(target, pp.name, pp.member), new PathRef(path, pp.node, pp.step), target, groups, report) then
            if failed == null then failed = mutable.HashSet.empty
            failed += pp.name
      i += 1

    // level 2: cross-property constraints, skipped while a dependency failed at level 1 (5.6)
    if plan.hasCross && !stopped then
      var values: PropertyValues = null
      i = 0
      while i < props.length && !stopped do
        val pp = props(i)
        val cs = pp.cross
        if cs.nonEmpty && engine.traversal.isReachable(target, pp.name) then
          var p: PathRef = null
          var value: Any = null
          var known      = false
          var j          = 0
          while j < cs.length && !stopped do
            val c = cs(j)
            if applies(c, groups) && sel.cross(pp.name, c) then
              if p == null then p = new PathRef(path, pp.node, pp.step)
              if engine.crossMode == CrossPropertyMode.SkipOnDependencyViolation && failed != null && c.dependencies.exists(failed) then skip(p, c)
              else
                if !known then
                  value = read(target, pp.name, pp.member)
                  known = true
                if values == null then values = valuesOf(target, meta)
                evaluate(c, value, p, target, values, report = true)
            j += 1
        i += 1

      val objectRules = meta.objectConstraints.iterator
      while objectRules.hasNext && !stopped do
        val c = objectRules.next()
        if applies(c, groups) && sel.cross("", c) && c.dependencies.forall(engine.traversal.isReachable(target, _)) then
          if engine.crossMode == CrossPropertyMode.SkipOnDependencyViolation && failed != null && c.dependencies.exists(failed) then skip(path, c)
          else
            if values == null then values = valuesOf(target, meta)
            evaluate(c, target, path, target, values, report = true)

    // level 3: cascades
    if plan.hasCascades && !stopped then
      i = 0
      while i < props.length && !stopped do
        val pp = props(i)
        if pp.cascades then
          sel.cascadeInto(pp.name) match
            case Some(child) =>
              if engine.traversal.isReachable(target, pp.name) && engine.traversal.isCascadable(target, pp.name) then
                cascade(pp.pc.node, read(target, pp.name, pp.member), new PathRef(path, pp.node, pp.step), target :: onPath, groups, child)
            case None => ()
        i += 1

  /** `validateValue`: the simple constraints of one property against a candidate; cross-property ones are skipped. */
  def value(meta: ClassConstraints[?], name: String, candidate: Any, groups: Vector[Class[?]]): Unit =
    meta.property(name).foreach { pc =>
      val p = new PathRef(null, PathNode.Property(engine.names.name(meta.descriptor, name)), PathStep.Member(name))
      simple(pc.constraints, pc.node, candidate, p, null, groups, report = true)
      pc.constraints.filter(c => c.crossProperty && applies(c, groups)).foreach(skip(p, _))
    }

  /** The simple constraints `cs` of a level, then its container elements; true if any failed. */
  private def simple(
      cs: Vector[ConstraintDescriptor],
      node: ConstraintNode,
      value: Any,
      path: PathRef,
      leaf: AnyRef,
      groups: Vector[Class[?]],
      report: Boolean
  ): Boolean =
    var failed = false
    var j      = 0
    while j < cs.length && !stopped do
      val c = cs(j)
      if !c.crossProperty && applies(c, groups) && evaluate(c, value, path, leaf, null, report) then failed = true
      j += 1
    node.each.foreach { en =>
      Engine.foreachElement(value)((n, v) => if !stopped && simple(en.constraints, en, v, PathRef.child(path, n), leaf, groups, report) then failed = true)
    }
    node.eachKey.foreach { kn =>
      Engine.foreachKey(value)(k => if !stopped && simple(kn.constraints, kn, k, new PathRef(path, PathNode.MapKey(k), PathStep.Key), leaf, groups, report) then failed = true)
    }
    node.eachValue.foreach { vn =>
      Engine.foreachEntry(value)((k, v) => if !stopped && simple(vn.constraints, vn, v, new PathRef(path, PathNode.Key(k), PathStep.Value), leaf, groups, report) then failed = true)
    }
    failed

  private def cascade(node: ConstraintNode, value: Any, path: PathRef, onPath: List[AnyRef], groups: Vector[Class[?]], select: ClassConstraints[?] => Selection): Unit =
    if node.cascades || node.nested.nonEmpty then
      Engine.foreachTarget(value) { (n, v) =>
        if !stopped then
          v match
            case r: AnyRef => visit(r, PathRef.child(path, n), onPath, groups, select, node.nested)
            case _         => ()
      }
    node.each.filter(_.cascadesAnywhere).foreach { en =>
      Engine.foreachElement(value)((n, v) => if !stopped then cascade(en, v, PathRef.child(path, n), onPath, groups, select))
    }
    node.eachKey.filter(_.cascadesAnywhere).foreach { kn =>
      Engine.foreachKey(value)(k => if !stopped then cascade(kn, k, new PathRef(path, PathNode.MapKey(k), PathStep.Key), onPath, groups, select))
    }
    node.eachValue.filter(_.cascadesAnywhere).foreach { vn =>
      Engine.foreachEntry(value)((k, v) => if !stopped then cascade(vn, v, new PathRef(path, PathNode.Key(k), PathStep.Value), onPath, groups, select))
    }

  /** Evaluates one declaration; true if it failed. A silent evaluation only answers (5.6, partial calls). */
  private def evaluate(c: ConstraintDescriptor, value: Any, path: PathRef, leaf: AnyRef, values: PropertyValues, report: Boolean): Boolean =
    if !report then check(c, value, path, leaf, values).nonEmpty
    else
      val key = if done != null then (c, PathRef.toPath(path)) else null
      if key != null && done(key) then false // evaluated in an earlier step of this call (6.2)
      else if violated != null && violated(PathRef.toPath(path)) then true
      else
        if key != null then done += key
        if recordEvaluated then
          if evaluated == null then evaluated = ArrayBuffer.empty
          evaluated += Evaluated(PathRef.toPath(path), c)
        val vs = check(c, value, path, leaf, values)
        var k  = 0
        while k < vs.length do
          add(vs(k))
          k += 1
        vs.nonEmpty

  private def add(p: Pending): Unit =
    if !stopped then
      val path = PathRef.toPath(p.path) ++ p.extra
      if violated == null || !violated(path) then
        if violated != null then violated += path
        if out == null then out = ArrayBuffer.empty
        val message = engine.interpolator.interpolate(p.template, p.parameters, locale, Engine.labelKey(p.parameters, p.leaf))
        out += Violation(path, p.constraint, p.template, p.parameters, message, p.value, rootClass, p.leaf)
          .withPropertyPath(PathRef.toPropertyPath(rootToken, p.path, p.extra))
        if failFast == FailFast.FirstViolation then stopped = true

  /** A declaration with its composing constraints (4.3). */
  private def check(c: ConstraintDescriptor, value: Any, path: PathRef, leaf: AnyRef, values: PropertyValues): Vector[Pending] =
    if c.composing.isEmpty then run(c, value, path, leaf, values)
    else
      val parts = c.composing.flatMap(check(_, value, path, leaf, values))
      val own   = run(c, value, path, leaf, values)
      if !c.reportAsSingleViolation then parts ++ own
      else if parts.isEmpty && own.isEmpty then Vector.empty
      else Vector(Pending(c, c.messageTemplate, path, Vector.empty, c.attributes, value, leaf))

  private type VV = ConstraintValidator[StaticAnnotation, Any]
  private type XV = CrossPropertyValidator[StaticAnnotation, Any]

  /** Runs the declaration's validator: chosen by the value's class for a present value (4.2). */
  private def run(c: ConstraintDescriptor, value: Any, path: PathRef, leaf: AnyRef, values: PropertyValues): Vector[Pending] =
    val vs = c.validators
    if vs.isEmpty then return Vector.empty
    ctx.reset()
    // A cross-property validator is a ConstraintValidator too: it is matched first.
    def absent(none: Boolean): Boolean = vs.head match
      case v: CrossPropertyValidator[?, ?] => v.asInstanceOf[XV].isValidAbsent(c.annotation, values, ctx)
      case v                               => if none then v.asInstanceOf[VV].isValidNone(c.annotation) else v.asInstanceOf[VV].isValidAbsent(c.annotation)
    def present(x: Any): Boolean =
      var i = 0
      while i < vs.length && !vs(i).accepts(x) do i += 1
      if i == vs.length then
        throw new ConstraintDeclarationException(
          s"V104: no validator of $c accepts a ${x.getClass.getName} (at ${PathRef.toPath(path).render} of $rootClass)"
        )
      vs(i) match
        case v: CrossPropertyValidator[?, ?] => v.asInstanceOf[XV].isValid(x, c.annotation, values, ctx)
        case v                               => v.asInstanceOf[VV].checkPrepared(x, c.annotation, c.prepared(i), ctx)
    val ok = value match
      case null       => absent(none = false)
      case None       => absent(none = true)
      case Some(null) => absent(none = false)
      case Some(x)    => present(x)
      case x          => present(x)
    if ok then Vector.empty
    else
      val parameters = if ctx.parameters.isEmpty then c.attributes else c.attributes ++ ctx.parameters
      if ctx.custom != null && ctx.custom.nonEmpty then
        ctx.custom.toVector.map(cv => Pending(c, cv.template, path, cv.nodes, parameters ++ cv.parameters, value, leaf))
      else Vector(Pending(c, c.messageTemplate, path, Vector.empty, parameters, value, leaf))

private[internal] object Run:
  val DefaultGroups: Vector[Class[?]] = Vector(classOf[Default])

/** The validator (12.1). */
private[validation] final class ValidatorImpl(private[validation] val engine: Engine, private[validation] val locale: Option[LocaleTag], private[validation] val failFast: FailFast) extends Validator:

  /** The call's locale when it does not depend on a resolver. */
  private val fixed: Option[LocaleTag] = locale.orElse(if engine.resolver.isEmpty then Some(engine.defaultLocale) else None)

  private def localeOfCall: LocaleTag =
    fixed.getOrElse(engine.resolver.flatMap(_.locale()).getOrElse(engine.defaultLocale))

  /** `recordEvaluated`: the partial entry points report what they evaluated (5.9); `validate` evaluates everything. */
  private def start(root: Any, recordEvaluated: Boolean): Run =
    if root == null then throw new IllegalArgumentException("cannot validate null")
    new Run(engine, localeOfCall, failFast, () => Engine.className(root), () => engine.planOf(target(root).getClass).root, recordEvaluated)

  private def target(value: Any): AnyRef = engine.unwrapper.unwrap(value.asInstanceOf[AnyRef])

  private def requireProperty(meta: ClassConstraints[?], name: String): Unit =
    if meta.member(name).isEmpty then throw new IllegalArgumentException(s"${meta.descriptor.fullName} has no property $name")

  def validate[T](value: T, groups: Class[?]*): Violations =
    val r = start(value, recordEvaluated = false)
    r.passes(groups)(g => r.visit(target(value), null, Nil, g, Selection.all))
    r.result

  def validateProperty[T](value: T, property: String, groups: Class[?]*): Violations =
    val r = start(value, recordEvaluated = true)
    requireProperty(engine.metadataOf(target(value).getClass), property)
    r.passes(groups)(g => r.visit(target(value), null, Nil, g, m => Selection.property(m, property)))
    r.result

  def validateValue[T](property: String, candidate: Any, groups: Class[?]*)(using TypeToken[T]): Violations =
    val d    = Reflection.of[T]
    val meta = engine.metadataOf(d.runtimeClass)
    requireProperty(meta, property)
    val r = new Run(engine, localeOfCall, failFast, () => d.fullName, () => summon[TypeToken[T]], recordEvaluated = true)
    r.passes(groups)(g => r.value(meta, property, candidate, g))
    r.result

  def validateChanges[T](value: T, changes: Map[String, Change], scope: ChangeScope, groups: Class[?]*): Violations =
    val r = start(value, recordEvaluated = true)
    r.overlay(target(value), changes)
    val select: ClassConstraints[?] => Selection = scope match
      case ChangeScope.All      => Selection.all
      case ChangeScope.Affected => m => Selection.changes(m, changes)
    r.passes(groups)(g => r.visit(target(value), null, Nil, g, select))
    r.result

  def validateAffected[T](value: T, changed: Set[String], groups: Class[?]*): Violations =
    validateContextAffected(value, changed, Vector.empty, groups*)

  private[validation] def validateContextAffected[T](value: T, changed: Set[String], declarations: Vector[PropertyDeclaration], groups: Class[?]*): Violations =
    val r    = start(value, recordEvaluated = true)
    val meta = engine.metadataOf(target(value).getClass, declarations)
    changed.foreach(requireProperty(meta, _))
    r.passes(groups)(g => r.visit(target(value), null, Nil, g, m => Selection.affected(m, changed, _ => None), declarations))
    r.result

  def withLocale(l: LocaleTag): Validator    = new ValidatorImpl(engine, Some(l), failFast)
  def withFailFast(mode: FailFast): Validator = new ValidatorImpl(engine, locale, mode)
