package com.anjunar.scalaee.validation.internal

import com.anjunar.scalaee.reflection.{ClassDescriptor, Invocability, Reflection, SymbolId, Property as MemberProperty}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.{Each, EachKey, EachValue, Satisfies}
import com.anjunar.scalaee.validation.internal.validators.Declarations
import com.anjunar.scalaee.validation.metadata.*
import com.anjunar.scalaee.validation.spi.*

import java.util.concurrent.ConcurrentHashMap
import scala.annotation.StaticAnnotation
import scala.collection.AbstractIterator
import scala.collection.immutable.AbstractMap

/** Builds the metadata of a class from Reflection's descriptors (ARCHITECTURE.md 6.8, 12.3): constraints with typed
  * instances, composing constraints, chosen validators, prepared attributes, dependencies and the dependents index.
  * One per `ValidatorFactory`: it instantiates the classes of `validatedByClass` once, through `validatorFactory`.
  * `access` is the factory's `ValueAccess`: what a property is read as decides what a rule must accept (V106, A-V2).
  */
private[validation] final class MetadataBuilder(
    registered: Map[Class[?], Vector[ConstraintValidator[?, ?]]],
    validatorFactory: ConstraintValidatorFactory,
    access: ValueAccess = ValueAccess.Default
):

  // The metadata is built once per class, mostly cold: a further class of a fresh JVM runs this code interpreted, and
  // each lambda call site reached for the first time costs a class spun at run time. The build therefore walks with
  // loops and matches instead of closures (A-V8, 13.4).

  /** What the metadata needs of a constraint class, built once per class: what does not depend on a declaration's
    * attribute values, so that a further declaration of the class only reads its attributes and prepares (A-V8).
    */
  private final class AnnotationInfo(
      val descriptor: ClassDescriptor[?],
      val composing: Vector[StaticAnnotation],
      val reportAsSingle: Boolean,
      val overrides: Vector[(String, OverridesAttribute)],
      val names: Array[String],                          // the readable attributes, in declaration order
      val readers: Array[MemberProperty[Any, Any]],
      val groupsAt: Int,                                 // the index of `groups` in `names`
      val messageAt: Int,
      val validators: Vector[ConstraintValidator[?, ?]], // validatedBy, validatedByClass, then the factory's (4.2)
      val cross: Vector[CrossPropertyValidator[StaticAnnotation, Any]]
  )

  private val infos       = new ConcurrentHashMap[Class[?], Option[AnnotationInfo]]()
  private val instances   = new ConcurrentHashMap[Class[?], ConstraintValidator[?, ?]]()
  private val constraints = new ConcurrentHashMap[Class[?], java.lang.Boolean]()
  private lazy val sources: Map[Class[?], Vector[ConstraintSource]] = ConstraintSource.discovered.groupBy(s => s.model.runtimeClass: Class[?])

  private[validation] def declarationsFor(d: ClassDescriptor[?]): Vector[PropertyDeclaration] =
    sources.getOrElse(d.runtimeClass, Vector.empty).flatMap(_.propertyDeclarations)

  private def checksFor(d: ClassDescriptor[?]): Vector[ObjectDeclaration] =
    sources.getOrElse(d.runtimeClass, Vector.empty).flatMap(_.objectDeclarations)

  private[validation] def checksPositionFor(d: ClassDescriptor[?]): Option[String] =
    checksFor(d).map(_.position).find(_.nonEmpty)

  private[validation] def validateDeclarations(d: ClassDescriptor[?], declarations: Vector[PropertyDeclaration]): Unit =
    declarations.foreach { declaration =>
      if d.property(declaration.path.head).isEmpty then
        throw new ConstraintDeclarationException(s"V105: ${declaration.position} ${d.fullName} has no property ${declaration.path.head}")
    }

  /** The validator of class `cls`, made once (4.2). */
  private def instance(cls: Class[?]): ConstraintValidator[?, ?] =
    val hit = instances.get(cls)
    if hit != null then hit
    else
      if !classOf[ConstraintValidator[?, ?]].isAssignableFrom(cls) then
        throw new ConstraintDefinitionException(s"V101: ${cls.getName} in validatedByClass is not a ConstraintValidator")
      val made = validatorFactory.instance(cls.asInstanceOf[Class[ConstraintValidator[?, ?]]])
      val prev = instances.putIfAbsent(cls, made)
      if prev == null then made
      else
        validatorFactory.release(made)
        prev

  /** Releases what `validatorFactory` made for this builder (`ValidatorFactory.close()`). */
  def close(): Unit =
    instances.values.forEach(v => validatorFactory.release(v))
    instances.clear()

  private def describedClass(cls: Class[?]): Option[ClassDescriptor[?]] =
    Reflection.registry.forClass(cls.asInstanceOf[Class[Any]])

  /** Whether `cls` is a constraint class: described, and carrying `@Constraint`. Asked for every annotation of every
    * property, so cached.
    */
  def isConstraintClass(cls: Class[?]): Boolean =
    val hit = constraints.get(cls)
    if hit != null then hit.booleanValue
    else
      val is = describedClass(cls) match
        case Some(d) => d.isAnnotated[Constraint]
        case None    => false
      constraints.putIfAbsent(cls, java.lang.Boolean.valueOf(is))
      is

  /** Whether `x` is an instance of a constraint class. */
  private def isConstraint(x: Any): Boolean = x match
    case a: StaticAnnotation => isConstraintClass(a.getClass)
    case _                   => false

  /** Fails if constraint class `cls` is malformed (V101, V113): what the build check asks of each constraint class of a
    * module, used or not.
    */
  private[validation] def definitionOf(cls: Class[?]): Unit =
    val _ = info(cls)

  private def info(cls: Class[?]): Option[AnnotationInfo] =
    val hit = infos.get(cls)
    if hit != null then hit
    else
      val built = describedClass(cls) match
        case Some(d) =>
          d.annotation[Constraint] match
            case Some(constraint) => Some(buildInfo(cls, d, constraint))
            case None             => None
        case None => None
      infos.putIfAbsent(cls, built)
      built

  private def buildInfo(cls: Class[?], d: ClassDescriptor[?], constraint: Constraint): AnnotationInfo =
    val readable = Vector.newBuilder[MemberProperty[?, ?]]
    val ps       = d.properties.iterator
    while ps.hasNext do
      val p = ps.next()
      if p.isReadable then readable += p
    val attributes = readable.result()
    val names      = new Array[String](attributes.size)
    val readers    = new Array[MemberProperty[Any, Any]](attributes.size)
    var i          = 0
    while i < names.length do
      names(i) = attributes(i).name
      readers(i) = attributes(i).asInstanceOf[MemberProperty[Any, Any]]
      i += 1
    val groupsAt  = names.indexOf("groups")
    val messageAt = names.indexOf("message")
    if messageAt < 0 || groupsAt < 0 then
      throw new ConstraintDefinitionException(s"V101: constraint ${d.fullName} has no message or no groups attribute")

    val composingB = Vector.newBuilder[StaticAnnotation]
    val as         = d.annotations.iterator
    while as.hasNext do
      as.next().instance match
        case Some(a: StaticAnnotation) if isConstraintClass(a.getClass) => composingB += a
        case _                                                         => ()
    val composing = composingB.result()

    // @OverridesAttribute on the constructor's parameters, then on properties; the first for a name counts.
    val overridesB = Vector.newBuilder[(String, OverridesAttribute)]
    var named      = Set.empty[String]
    def collect(name: String, o: Option[OverridesAttribute]): Unit = o match
      case Some(x) if !named(name) =>
        named += name
        overridesB += name -> x
      case _ => ()
    d.primaryConstructor match
      case Some(c) =>
        val it = c.parameters.iterator
        while it.hasNext do
          val p = it.next()
          collect(p.name, p.annotation[OverridesAttribute])
      case None => ()
    val its = d.properties.iterator
    while its.hasNext do
      val p = its.next()
      collect(p.name, p.annotation[OverridesAttribute])
    val overrides = overridesB.result()
    val oi        = overrides.iterator
    while oi.hasNext do
      val (param, o) = oi.next()
      val attribute = describedClass(o.constraint) match
        case Some(cd) => cd.property(o.name)
        case None     => None
      if !contains(composing, o.constraint) || attribute.isEmpty then
        throw new ConstraintDefinitionException(
          s"V113: ${d.fullName}.$param overrides ${o.constraint.getName}.${o.name}, which is not an attribute of a composing constraint"
        )

    val validatorsB = Vector.newBuilder[ConstraintValidator[?, ?]]
    val byObject    = constraint.validatedBy
    i = 0
    while i < byObject.length do
      validatorsB += byObject(i)
      i += 1
    val byClass = constraint.validatedByClass
    i = 0
    while i < byClass.length do
      validatorsB += instance(byClass(i))
      i += 1
    registered.get(cls) match
      case Some(rs) => validatorsB ++= rs
      case None     => ()
    val validators = validatorsB.result()
    val crossB     = Vector.newBuilder[CrossPropertyValidator[StaticAnnotation, Any]]
    val vi         = validators.iterator
    while vi.hasNext do
      vi.next() match
        case v: CrossPropertyValidator[?, ?] => crossB += v.asInstanceOf[CrossPropertyValidator[StaticAnnotation, Any]]
        case _                               => ()
    val cross = crossB.result()
    if cross.nonEmpty && cross.size != validators.size then
      throw new ConstraintDefinitionException(s"V101: ${cls.getName} mixes value validators and cross-property validators")
    AnnotationInfo(d, composing, d.isAnnotated[ReportAsSingleViolation], overrides, names, readers, groupsAt, messageAt, validators, cross)

  /** Whether one of `as` is an instance of `cls`. */
  private def contains(as: Vector[StaticAnnotation], cls: Class[?]): Boolean =
    val it = as.iterator
    var found = false
    while !found && it.hasNext do found = it.next().getClass == cls
    found

  /** The metadata of a described class. */
  def build[T](d: ClassDescriptor[T], nested: Vector[PropertyDeclaration] = Vector.empty): ClassConstraints[T] =
    classLevel(d)
    val declarations = declarationsFor(d) ++ nested
    validateDeclarations(d, declarations)
    val propsB = Vector.newBuilder[PropertyConstraints[T]]
    val ps     = d.properties.iterator
    while ps.hasNext do
      val p    = ps.next()
      val node = propertyNode(d, p, declarations)
      if !node.isEmpty then propsB += PropertyConstraints[T](p.name, p, node)
    finish(d, propsB.result())

  // `build` in three steps, which the build check (13.1) calls one by one, so that it reports the problems of every
  // property, each where it was found, instead of the first problem of the class.

  /** Fails if `d` carries a class-level constraint (V102). */
  private[validation] def classLevel(d: ClassDescriptor[?]): Unit =
    val cas = d.annotations.iterator
    while cas.hasNext do
      cas.next().instance match
        case Some(a: StaticAnnotation) if isConstraintClass(a.getClass) =>
          throw new ConstraintDeclarationException(
            s"V102: ${d.fullName} carries the class-level constraint @${a.getClass.getSimpleName}; constraints go on properties (3.2)"
          )
        case _ => ()

  /** The constraints of property `p` of `d`, empty if it has none. */
  private[validation] def propertyNode(d: ClassDescriptor[?], p: MemberProperty[?, ?]): ConstraintNode =
    propertyNode(d, p, declarationsFor(d))

  private[validation] def propertyNode(d: ClassDescriptor[?], p: MemberProperty[?, ?], declarations: Vector[PropertyDeclaration]): ConstraintNode =
    val found = Vector.newBuilder[(Any, Option[Vector[Class[?]]])]
    val as    = p.annotations.iterator
    while as.hasNext do
      as.next().instance match
        case Some(x) => found += (x -> None)
        case None    => ()
    val matching = declarations.filter(_.path.head == p.name)
    def checked(declaration: PropertyDeclaration): Vector[StaticAnnotation] =
      declaration.annotations.foreach { a =>
        if !isConstraint(a) && !a.isInstanceOf[Valid] && !a.isInstanceOf[Each] && !a.isInstanceOf[EachKey] && !a.isInstanceOf[EachValue] then
          throw new ConstraintDefinitionException(s"V101: ${declaration.position} ${a.getClass.getName} is not a described constraint class")
      }
      declaration.annotations
    def groupOverride(declaration: PropertyDeclaration): Option[Vector[Class[?]]] =
      if declaration.groups.isEmpty then None else Some(declaration.groups)
    val directNested = Vector.newBuilder[PropertyDeclaration]
    val eachNested   = Vector.newBuilder[PropertyDeclaration]
    val keyNested    = Vector.newBuilder[PropertyDeclaration]
    val valueNested  = Vector.newBuilder[PropertyDeclaration]
    matching.foreach { declaration =>
      val gs = groupOverride(declaration)
      declaration.path.tail match
        case Vector() =>
          checked(declaration).foreach(a => found += (a -> gs))
        case Vector("[each]") =>
          found += (new Each(checked(declaration).toArray) -> gs)
        case Vector("[key]") =>
          found += (new EachKey(checked(declaration).toArray) -> gs)
        case Vector("[value]") =>
          found += (new EachValue(checked(declaration).toArray) -> gs)
        case "[each]" +: rest =>
          eachNested += declaration.copy(path = rest)
        case "[key]" +: rest =>
          keyNested += declaration.copy(path = rest)
        case "[value]" +: rest =>
          valueNested += declaration.copy(path = rest)
        case rest =>
          directNested += declaration.copy(path = rest)
    }
    def withNested(opt: Option[ConstraintNode], extra: Vector[PropertyDeclaration]): Option[ConstraintNode] =
      if extra.isEmpty then opt
      else Some(opt match
        case None    => ConstraintNode(Vector.empty, false, None, None, None, extra)
        case Some(n) => ConstraintNode(n.constraints, n.cascades, n.each, n.eachKey, n.eachValue, n.nested ++ extra)
      )
    val base   = buildNode(found.result(), d, p, element = false)
    val nested = directNested.result()
    val eNode  = withNested(base.each, eachNested.result())
    val kNode  = withNested(base.eachKey, keyNested.result())
    val vNode  = withNested(base.eachValue, valueNested.result())
    val node =
      if nested.isEmpty && (eNode eq base.each) && (kNode eq base.eachKey) && (vNode eq base.eachValue) then base
      else ConstraintNode(base.constraints, base.cascades, eNode, kNode, vNode, nested)
    if !node.isEmpty && !p.isReadable then
      throw new ConstraintDeclarationException(s"V114: ${d.fullName}.${p.name} carries constraints but is not readable")
    node

  /** The class's metadata from its constrained properties: the dependents index, after checking that every property a
    * cross-property constraint reads exists (V105).
    */
  private[validation] def finish[T](d: ClassDescriptor[T], props: Vector[PropertyConstraints[T]]): ClassConstraints[T] =
    // The dependents index (5.9): every constraint under its own property, and every cross-property constraint also
    // under each property it reads. An immutable map, looked up by name only: a mutable LinkedHashMap would add its own
    // classes to a Scala.js bundle (10.3).
    var index = Map.empty[String, Vector[(String, ConstraintDescriptor)]]
    def add(on: String, entry: (String, ConstraintDescriptor)): Unit =
      index = index.updated(on, index.get(on) match
        case Some(es) => es :+ entry
        case None     => Vector(entry)
      )
    val pi = props.iterator
    while pi.hasNext do
      val pc  = pi.next()
      val all = pc.node.all.iterator
      while all.hasNext do add(pc.name, pc.name -> all.next())
    val pj = props.iterator
    while pj.hasNext do
      val pc = pj.next()
      val cs = pc.node.constraints.iterator
      while cs.hasNext do
        val c = cs.next()
        if c.crossProperty then
          val deps = c.dependencies.iterator
          while deps.hasNext do
            val dep = deps.next()
            if d.property(dep).isEmpty then
              throw new ConstraintDeclarationException(
                s"V105: $c on ${d.fullName}.${pc.name} reads the property $dep, which ${d.fullName} does not have"
              )
            if dep != pc.name then add(dep, pc.name -> c)
    val objectRules = objectConstraints(d)
    objectRules.foreach(c => c.dependencies.foreach(dep => add(dep, "" -> c)))
    ClassConstraints[T](d, props, index, objectRules)

  private[validation] def objectConstraints(d: ClassDescriptor[?]): Vector[ConstraintDescriptor] =
    val checks = checksFor(d)
    checks.groupBy(_.name).foreach { (name, declarations) =>
      if name.isEmpty || declarations.size > 1 then
        throw new ConstraintDeclarationException(s"V105: ${declarations.head.position} duplicate or empty check name '$name' on ${d.fullName}")
    }
    checks.map { check =>
      check.dependencies.foreach { dep =>
        if !d.property(dep).exists(_.isReadable) then
          throw new ConstraintDeclarationException(s"V105: ${check.position} check ${check.name} on ${d.fullName} reads the unknown or unreadable property $dep")
      }
      ConstraintDescriptor(check, SymbolId("com/anjunar/scalaee/validation/spi/ObjectDeclaration#"), classOf[ObjectDeclaration],
        check.name, Map("name" -> check.name, "message" -> check.message), check.message, check.groups,
        Vector.empty, false, true, check.dependencies.distinct, Vector(ObjectDeclarationValidator), Vector(null))
    }

  private def buildNode(instances: Seq[(Any, Option[Vector[Class[?]]])], owner: ClassDescriptor[?], property: MemberProperty[?, ?], element: Boolean): ConstraintNode =
    val constraints = Vector.newBuilder[ConstraintDescriptor]
    var cascades    = false
    var each        = Option.empty[ConstraintNode]
    var eachKey     = Option.empty[ConstraintNode]
    var eachValue   = Option.empty[ConstraintNode]
    def merge(a: Option[ConstraintNode], b: ConstraintNode): Option[ConstraintNode] = Some(a match
      case None => b
      case Some(x) =>
        ConstraintNode(
          x.constraints ++ b.constraints,
          x.cascades || b.cascades,
          if x.each.isDefined then x.each else b.each,
          if x.eachKey.isDefined then x.eachKey else b.eachKey,
          if x.eachValue.isDefined then x.eachValue else b.eachValue,
          x.nested ++ b.nested
        )
    )
    val it = instances.iterator
    while it.hasNext do
      val (inst, declaredGroups) = it.next()
      inst match
        case _: Valid     => cascades = true
        case e: Each      => each = merge(each, buildNode(e.constraints.toSeq.map(_ -> declaredGroups), owner, property, element = true))
        case e: EachKey   => eachKey = merge(eachKey, buildNode(e.constraints.toSeq.map(_ -> declaredGroups), owner, property, element = true))
        case e: EachValue => eachValue = merge(eachValue, buildNode(e.constraints.toSeq.map(_ -> declaredGroups), owner, property, element = true))
        case a: StaticAnnotation if isConstraintClass(a.getClass) =>
          val c = describe(a, declaredGroups, owner, property, Set.empty)
          if element && c.crossProperty then
            throw new ConstraintDeclarationException(
              s"V106: $c inside a container element constraint on ${owner.fullName}.${property.name}: cross-property constraints apply to properties only"
            )
          constraints += c
        case _ => ()
    ConstraintNode(constraints.result(), cascades, each, eachKey, eachValue)

  /** One declaration, with its composing constraints; `inherited` are the composed constraint's groups (4.3). */
  private def describe(
      a: StaticAnnotation,
      inherited: Option[Vector[Class[?]]],
      owner: ClassDescriptor[?],
      property: MemberProperty[?, ?],
      visiting: Set[Class[?]]
  ): ConstraintDescriptor =
    val cls = a.getClass
    if visiting(cls) then throw new ConstraintDefinitionException(s"V108: ${cls.getName} contains itself through composition")
    val ai = info(cls) match
      case Some(x) => x
      case None    => throw new ConstraintDefinitionException(s"V101: ${cls.getName} is not a described constraint class")
    val values = new Array[Any](ai.readers.length)
    var i      = 0
    while i < values.length do
      values(i) = ai.readers(i).get(a)
      i += 1
    val attributes = new Attributes(ai.names, values)
    val groups = values(ai.groupsAt) match
      case gs: Array[?] if gs.length > 0 => gs.toVector.asInstanceOf[Vector[Class[?]]]
      case _                             => inherited.getOrElse(Vector(classOf[Default]))
    Declarations.check(a) match
      case Some(problem) => throw new ConstraintDeclarationException(s"V109: $problem, on ${owner.fullName}.${property.name}")
      case None          => ()
    val composing =
      if ai.composing.isEmpty then Vector.empty[ConstraintDescriptor]
      else
        val b  = Vector.newBuilder[ConstraintDescriptor]
        val ms = ai.composing.iterator
        while ms.hasNext do b += describe(overridden(ms.next(), ai, a), Some(groups), owner, property, visiting + cls)
        b.result()
    val validators = ai.validators
    val cross      = ai.cross
    val ci         = cross.iterator
    if ci.hasNext then
      val read = access.valueClass(owner, property)
      while ci.hasNext do ci.next().declare(a, owner, property, read)
    val preparedB = Vector.newBuilder[Any]
    val vi        = validators.iterator
    while vi.hasNext do preparedB += vi.next().asInstanceOf[ConstraintValidator[StaticAnnotation, Any]].prepareAny(a)
    a match
      case s: Satisfies => s.rule.seal() // a later dependency(...) throws (5.4)
      case _            => ()
    var crossProperty = cross.nonEmpty
    val dependencies =
      if cross.isEmpty && composing.isEmpty then Vector.empty[String]
      else
        val b    = Vector.newBuilder[String]
        var seen = Set.empty[String]
        def take(ds: Iterator[String]): Unit =
          while ds.hasNext do
            val dep = ds.next()
            if !seen(dep) then
              seen += dep
              b += dep
        if cross.nonEmpty then take(cross.head.dependencies(a).iterator)
        val cs = composing.iterator
        while cs.hasNext do
          val c = cs.next()
          if c.crossProperty then crossProperty = true
          take(c.dependencies.iterator)
        b.result()
    ConstraintDescriptor(
      a,
      ai.descriptor.id,
      cls,
      ai.descriptor.name,
      attributes,
      String.valueOf(values(ai.messageAt)),
      groups,
      composing,
      ai.reportAsSingle,
      crossProperty,
      dependencies,
      validators,
      preparedB.result()
    )

  /** The composing instance `m` with the attributes the composed instance `a` overrides (`@OverridesAttribute`), built
    * through the composing class's constructor dispatch (Refl. 10.1).
    */
  private def overridden(m: StaticAnnotation, ai: AnnotationInfo, a: StaticAnnotation): StaticAnnotation =
    val relevantB = Vector.newBuilder[(String, OverridesAttribute)]
    val oi        = ai.overrides.iterator
    while oi.hasNext do
      val o = oi.next()
      if o._2.constraint == m.getClass then relevantB += o
    val relevant = relevantB.result()
    if relevant.isEmpty then m
    else
      val md = describedClass(m.getClass).get
      val ctor = md.primaryConstructor match
        case Some(c) => c
        case None    => throw new ConstraintDefinitionException(s"V101: ${md.fullName} has no primary constructor")
      ctor.invocability match
        case Invocability.NotInvocable(reason) =>
          throw new ConstraintDefinitionException(s"V101: ${md.fullName}: its constructor is not invocable ($reason), so @OverridesAttribute cannot apply")
        case _ => ()
      val params = ctor.parameters
      val args   = new Array[Any](params.size)
      val pi     = params.iterator
      var i      = 0
      while pi.hasNext do
        val p = pi.next()
        var param: String = null
        val ri            = relevant.iterator
        while param == null && ri.hasNext do
          val r = ri.next()
          if r._2.name == p.name then param = r._1
        args(i) =
          if param != null then ai.descriptor.property(param).get.asInstanceOf[MemberProperty[Any, Any]].get(a)
          else
            md.property(p.name) match
              case Some(source) => source.asInstanceOf[MemberProperty[Any, Any]].get(m)
              case None         => throw new ConstraintDefinitionException(s"V101: ${md.fullName}.${p.name} is not readable, so it cannot be copied")
        i += 1
      ctor.newInstance(args*).asInstanceOf[StaticAnnotation]

/** A declaration's attributes in declaration order, as `ConstraintDescriptor.attributes` promises: a few names searched
  * in order. A `ListMap` would do the same and add its own classes to a Scala.js bundle (10.3); a changed copy is an
  * ordinary map.
  */
private object ObjectDeclarationValidator extends CrossPropertyValidator[ObjectDeclaration, Any]:
  def dependencies(declaration: ObjectDeclaration): Seq[String] = declaration.dependencies
  def isValid(value: Any, declaration: ObjectDeclaration, values: PropertyValues, context: ConstraintContext): Boolean =
    declaration.test(values.apply)

private final class Attributes(names: Array[String], values: Array[Any]) extends AbstractMap[String, Any]:
  def get(key: String): Option[Any] =
    var i = 0
    while i < names.length && names(i) != key do i += 1
    if i < names.length then Some(values(i)) else None

  def iterator: Iterator[(String, Any)] = new AbstractIterator[(String, Any)]:
    private var i         = 0
    def hasNext: Boolean  = i < names.length
    def next(): (String, Any) =
      if !hasNext then throw new NoSuchElementException("next on an exhausted iterator")
      i += 1
      (names(i - 1), values(i - 1))

  override def size: Int = names.length

  def removed(key: String): Map[String, Any] = Map.from(iterator.filter(_._1 != key))

  def updated[V1 >: Any](key: String, value: V1): Map[String, V1] = Map.from[String, V1](iterator).updated(key, value)
