package com.anjunar.scalaee.validation.internal

import com.anjunar.scalaee.reflection.{ClassDescriptor, Invocability, Reflection, Property as MemberProperty}
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.{Each, EachKey, EachValue, Satisfies, Size}
import com.anjunar.scalaee.validation.metadata.*
import com.anjunar.scalaee.validation.spi.*

import java.util.concurrent.ConcurrentHashMap
import scala.annotation.StaticAnnotation
import scala.collection.immutable.ListMap
import scala.collection.mutable

/** Builds the metadata of a class from Reflection's descriptors (ARCHITECTURE.md 6.8, 12.3): constraints with typed
  * instances, composing constraints, chosen validators, prepared attributes, dependencies and the dependents index.
  */
private[validation] final class MetadataBuilder(registered: Map[Class[?], Vector[AbstractValidator]]):

  /** What the metadata needs of a constraint class, built once per class. */
  private final class AnnotationInfo(
      val descriptor: ClassDescriptor[?],
      val constraint: Constraint,
      val composing: Vector[StaticAnnotation],
      val reportAsSingle: Boolean,
      val overrides: Vector[(String, OverridesAttribute)],
      val attributes: Vector[MemberProperty[?, ?]]
  )

  private val infos = new ConcurrentHashMap[Class[?], Option[AnnotationInfo]]()

  private def describedClass(cls: Class[?]): Option[ClassDescriptor[?]] =
    Reflection.registry.forClass(cls.asInstanceOf[Class[Any]])

  /** Whether `cls` is a constraint class: described, and carrying `@Constraint`. */
  def isConstraintClass(cls: Class[?]): Boolean = describedClass(cls).exists(_.isAnnotated[Constraint])

  private def info(cls: Class[?]): Option[AnnotationInfo] =
    val hit = infos.get(cls)
    if hit != null then hit
    else
      val built = buildInfo(cls)
      infos.putIfAbsent(cls, built)
      built

  private def buildInfo(cls: Class[?]): Option[AnnotationInfo] =
    describedClass(cls).flatMap { d =>
      d.annotation[Constraint].map { constraint =>
        val attributes = d.properties.toVector.filter(_.isReadable)
        val names      = attributes.map(_.name).toSet
        if !names("message") || !names("groups") then
          throw new ConstraintDefinitionException(s"V101: constraint ${d.fullName} has no message or no groups attribute")
        val composing = d.annotations.toVector.flatMap(_.instance).collect {
          case a: StaticAnnotation if a.getClass != cls && isConstraintClass(a.getClass) => a
        }
        val fromParameters = d.primaryConstructor.toVector.flatMap(_.parameters).flatMap(p => p.annotation[OverridesAttribute].map(p.name -> _))
        val fromProperties = d.properties.toVector.flatMap(p => p.annotation[OverridesAttribute].map(p.name -> _))
        val overrides      = (fromParameters ++ fromProperties).distinctBy(_._1)
        for (param, o) <- overrides do
          val target = composing.find(_.getClass == o.constraint)
          if target.isEmpty || describedClass(o.constraint).flatMap(_.property(o.name)).isEmpty then
            throw new ConstraintDefinitionException(
              s"V113: ${d.fullName}.$param overrides ${o.constraint.getName}.${o.name}, which is not an attribute of a composing constraint"
            )
        AnnotationInfo(d, constraint, composing, d.isAnnotated[ReportAsSingleViolation], overrides, attributes)
      }
    }

  /** The metadata of a described class. */
  def build[T](d: ClassDescriptor[T]): ClassConstraints[T] =
    val props = d.properties.toVector.flatMap { p =>
      val node = buildNode(p.annotations.flatMap(_.instance), d, p, element = false)
      if node.isEmpty then None
      else if !p.isReadable then
        throw new ConstraintDeclarationException(s"V114: ${d.fullName}.${p.name} carries constraints but is not readable")
      else Some(PropertyConstraints[T](p.name, p, node))
    }
    for pc <- props; c <- pc.node.constraints if c.crossProperty; dep <- c.dependencies do
      if d.property(dep).isEmpty then
        throw new ConstraintDeclarationException(
          s"V105: $c on ${d.fullName}.${pc.name} reads the property $dep, which ${d.fullName} does not have"
        )
    val index = mutable.LinkedHashMap.empty[String, Vector[(String, ConstraintDescriptor)]]
    def add(on: String, entry: (String, ConstraintDescriptor)): Unit = index.update(on, index.getOrElse(on, Vector.empty) :+ entry)
    for pc <- props; c <- pc.node.all do add(pc.name, pc.name -> c)
    for pc <- props; c <- pc.node.constraints if c.crossProperty; dep <- c.dependencies if dep != pc.name do add(dep, pc.name -> c)
    ClassConstraints[T](d, props, index.toMap)

  private def buildNode(instances: Seq[Any], owner: ClassDescriptor[?], property: MemberProperty[?, ?], element: Boolean): ConstraintNode =
    val constraints = Vector.newBuilder[ConstraintDescriptor]
    var cascades    = false
    var each        = Option.empty[ConstraintNode]
    var eachKey     = Option.empty[ConstraintNode]
    var eachValue   = Option.empty[ConstraintNode]
    def merge(a: Option[ConstraintNode], b: ConstraintNode): Option[ConstraintNode] = Some(a match
      case None => b
      case Some(x) =>
        ConstraintNode(x.constraints ++ b.constraints, x.cascades || b.cascades, x.each.orElse(b.each), x.eachKey.orElse(b.eachKey), x.eachValue.orElse(b.eachValue))
    )
    instances.foreach {
      case _: Valid      => cascades = true
      case e: Each       => each = merge(each, buildNode(e.constraints.toSeq, owner, property, element = true))
      case e: EachKey    => eachKey = merge(eachKey, buildNode(e.constraints.toSeq, owner, property, element = true))
      case e: EachValue  => eachValue = merge(eachValue, buildNode(e.constraints.toSeq, owner, property, element = true))
      case a: StaticAnnotation if isConstraintClass(a.getClass) =>
        val c = describe(a, None, owner, property, Set.empty)
        if element && c.crossProperty then
          throw new ConstraintDeclarationException(
            s"$c inside a container element constraint on ${owner.fullName}.${property.name}: cross-property constraints apply to properties only"
          )
        constraints += c
      case _ => ()
    }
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
    val ai = info(cls).getOrElse(throw new ConstraintDefinitionException(s"V101: ${cls.getName} is not a described constraint class"))
    val attributes = ListMap.from(ai.attributes.map(p => p.name -> p.asInstanceOf[MemberProperty[Any, Any]].get(a)))
    val own = attributes.get("groups") match
      case Some(gs: Array[?]) => gs.toVector.map(_.asInstanceOf[Class[?]])
      case _                  => Vector.empty
    val groups = inherited.getOrElse(if own.isEmpty then Vector(classOf[Default]) else own)
    a match
      case s: Size if s.min < 0 || s.max < s.min =>
        throw new ConstraintDeclarationException(s"V109: @Size(min = ${s.min}, max = ${s.max}) on ${owner.fullName}.${property.name}")
      case _ => ()
    val composing  = ai.composing.map(m => describe(overridden(m, ai, a), Some(groups), owner, property, visiting + cls))
    val validators = ai.constraint.validatedBy.toVector ++ registered.getOrElse(cls, Vector.empty)
    val cross      = validators.collect { case v: CrossPropertyValidator[?, ?] => v.asInstanceOf[CrossPropertyValidator[StaticAnnotation, Any]] }
    if cross.nonEmpty && cross.size != validators.size then
      throw new ConstraintDefinitionException(s"${cls.getName} mixes value validators and cross-property validators")
    cross.foreach(_.declare(a, owner, property))
    val prepared = validators.map {
      case v: ConstraintValidator[?, ?] => v.asInstanceOf[ConstraintValidator[StaticAnnotation, Any]].prepareAny(a)
      case _                            => null
    }
    a match
      case s: Satisfies => s.rule.seal() // a later dependency(...) throws (5.4)
      case _            => ()
    val dependencies = (cross.headOption.toVector.flatMap(_.dependencies(a)) ++ composing.flatMap(_.dependencies)).distinct
    ConstraintDescriptor(
      a,
      cls,
      ai.descriptor.name,
      attributes,
      String.valueOf(attributes.getOrElse("message", "")),
      groups,
      composing,
      ai.reportAsSingle,
      cross.nonEmpty || composing.exists(_.crossProperty),
      dependencies,
      validators,
      prepared
    )

  /** The composing instance `m` with the attributes the composed instance `a` overrides (`@OverridesAttribute`), built
    * through the composing class's constructor dispatch (Refl. 10.1).
    */
  private def overridden(m: StaticAnnotation, ai: AnnotationInfo, a: StaticAnnotation): StaticAnnotation =
    val relevant = ai.overrides.filter(_._2.constraint == m.getClass)
    if relevant.isEmpty then m
    else
      val md   = describedClass(m.getClass).get
      val ctor = md.primaryConstructor.getOrElse(throw new ConstraintDefinitionException(s"${md.fullName} has no primary constructor"))
      ctor.invocability match
        case Invocability.NotInvocable(reason) =>
          throw new ConstraintDefinitionException(s"${md.fullName}: its constructor is not invocable ($reason), so @OverridesAttribute cannot apply")
        case _ => ()
      val args = ctor.parameters.map { p =>
        relevant.find(_._2.name == p.name) match
          case Some((param, _)) => ai.descriptor.property(param).get.asInstanceOf[MemberProperty[Any, Any]].get(a)
          case None =>
            md.property(p.name)
              .getOrElse(throw new ConstraintDefinitionException(s"${md.fullName}.${p.name} is not readable, so it cannot be copied"))
              .asInstanceOf[MemberProperty[Any, Any]]
              .get(m)
      }
      ctor.newInstance(args*).asInstanceOf[StaticAnnotation]
