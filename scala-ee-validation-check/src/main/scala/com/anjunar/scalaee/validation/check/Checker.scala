package com.anjunar.scalaee.validation.check

import com.anjunar.scalaee.reflection.{AnnotationData, ClassDescriptor, PropertyKind, Reflection, SourcePosition, SourcePositions, SymbolId, Type}
import com.anjunar.scalaee.reflection.Property as MemberProperty
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.{Each, EachKey, EachValue, Email, Pattern, URL}
import com.anjunar.scalaee.validation.internal.{BuiltInMessages, Engine, Interpolator, MetadataBuilder}
import com.anjunar.scalaee.validation.metadata.*
import com.anjunar.scalaee.validation.spi.*

import java.nio.charset.StandardCharsets
import scala.annotation.StaticAnnotation
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

/** What the check is asked to do (13.1): the module whose classes it checks, and what the build knows about it. */
final case class Options(
    module: String,
    report: Option[java.nio.file.Path] = None,
    esVersion: Option[Int] = None,          // the Scala.js target of the module's JS rows, as a year (RegexGate)
    defaultLocale: String = "en",           // the factory's default locale (8.4), for V207
    annotated: Option[java.nio.file.Path] = None, // the class directory to scan for undescribed classes (13.3)
    classpath: Seq[java.nio.file.Path] = Nil      // the module's class path, for that scan
)

/** The outcome: the diagnostics, in the order found, and the figures of V301. */
final case class Result(
    diagnostics: Vector[Diagnostic],
    classes: Int,
    constrained: Int,
    constraints: Int,
    cross: Int,
    dependencies: Int
):
  def count(s: Severity): Int = diagnostics.count(_.severity == s)

/** The build check of ARCHITECTURE.md 13.1 over one module: for every class the module describes, the metadata built
  * with the run-time code, property by property, then the static checks the run time skips (13.6).
  */
final class Checker(options: Options, loader: ClassLoader):

  private val registry = Reflection.registry
  private val found    = mutable.LinkedHashSet.empty[Diagnostic]

  // A module with Scala EE Validation's `-property` on its class path validates the holders of Scala EE Property through
  // `PropertyValueAccess`, which reads a holder as its value (9.3): the check reads them so too (A-V2).
  private val holders =
    try
      Class.forName("com.anjunar.scalaee.validation.property.PropertyValueAccess", false, loader)
      true
    catch case _: ClassNotFoundException | _: LinkageError => false
  private val types = new Types(loader, holders)

  /** What the metadata compares a rule's value type with (V106): a holder as the module reads it, else the member. */
  private val access: ValueAccess = new ValueAccess:
    def get(target: AnyRef, property: MemberProperty[?, ?]): Any = ValueAccess.Default.get(target, property)
    override def valueClass(owner: ClassDescriptor[?], property: MemberProperty[?, ?]): Option[Class[?]] =
      types.read(property.tpe) match
        case Some(t) => types.erasure(t)
        case None    => Some(property.runtimeClass)

  private val builder = new MetadataBuilder(Map.empty, ConstraintValidatorFactory.Default, access)
  private val locale  = LocaleTag(options.defaultLocale)
  private val engine = new Engine(
    builder,
    ValueAccess.Default,
    TraversalPolicy.Default,
    Unwrapper.Identity,
    PropertyNameProvider.Identity,
    Interpolator(Vector.empty, locale, ValueFormatter.Default),
    locale,
    None,
    Map.empty,
    CrossPropertyMode.SkipOnDependencyViolation
  )

  private val ValidId     = Reflection.of[Valid].id
  private val ContainerIds = Set(Reflection.of[Each].id, Reflection.of[EachKey].id, Reflection.of[EachValue].id)
  private val ReflectId   = SymbolId("com/anjunar/scalaee/reflection/annotation/reflect#")
  // Whether Reflection lists `@reflect` among a class's annotations; if it does not, V101 cannot ask for it.
  private val reflectVisible = Reflection.of[Constraint].annotations.exists(_.annotationType == ReflectId)

  private val positions: Map[SymbolId, SourcePosition] =
    registry.modules.iterator.flatMap { m =>
      Option(loader.getResourceAsStream(SourcePositions.resource(m.id))).map { in =>
        try SourcePositions.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), m.id)
        finally in.close()
      }
    }.foldLeft(Map.empty[SymbolId, SourcePosition])(_ ++ _)

  private def at(ids: SymbolId*): String = ids.iterator.flatMap(positions.get).nextOption().map(_.toString).getOrElse("-")

  private def report(code: String, severity: Severity, position: String, subject: String, message: String): Unit =
    found += Diagnostic(code, severity, position, subject, message)

  /** An exception of the core as a diagnostic: its code is the first word of its message (7.3). */
  private def report(e: Throwable, position: String, subject: String): Unit =
    val text = Option(e.getMessage).getOrElse(e.getClass.getName)
    val code = """^(V\d{3}): """.r.findPrefixMatchOf(text)
    code match
      case Some(m) => report(m.group(1), Severity.Error, position, subject, text.substring(m.end))
      case None    => report("V101", Severity.Error, position, subject, s"the metadata cannot be built: ${e.getClass.getName}: $text")

  private val constraintSymbols = mutable.Map.empty[SymbolId, Boolean]

  /** Whether `id` names a constraint class (described, with `@Constraint`). */
  private def isConstraint(id: SymbolId): Boolean =
    constraintSymbols.getOrElseUpdate(id, registry.bySymbol(id).exists(_.isAnnotated[Constraint]))

  /** Whether an annotation of class `id` asks for validation: a constraint, `@Valid`, or a container element form. */
  private def isValidation(id: SymbolId): Boolean = id == ValidId || ContainerIds(id) || isConstraint(id)

  private def simpleName(id: SymbolId): String = id.simpleName

  // ---------------------------------------------------------------------------------------------------------------------

  private var constrained  = 0
  private var constraints  = 0
  private var cross        = 0
  private var dependencies = 0

  def run(): Result =
    val module = registry.modules.find(_.id == options.module).getOrElse {
      throw new IllegalStateException(
        s"Reflection's registry has no module ${options.module} (it has ${registry.modules.map(_.id).mkString(", ")}): " +
          "was the module compiled with sbt-scala-ee-reflection?"
      )
    }
    val described = module.classes.flatMap(registry.bySymbol).sortBy(_.fullName)
    val own       = described.iterator.map(_.id).toSet
    described.foreach(d => checkClass(d.asInstanceOf[ClassDescriptor[Any]], own))
    options.annotated.foreach(undescribed)
    Result(found.toVector, described.size, constrained, constraints, cross, dependencies)

  private def checkClass(d: ClassDescriptor[Any], own: Set[SymbolId]): Unit =
    val cls = d.runtimeClass
    if d.isAnnotated[Constraint] then constraintClass(d)
    else if classOf[StaticAnnotation].isAssignableFrom(cls) then annotationClass(d)
    else
      if d.isAnnotated[GroupSequence] then groupSequence(d)
      domainClass(d, own)

  /** V101, V113: a constraint class of the module, used or not. */
  private def constraintClass(d: ClassDescriptor[Any]): Unit =
    val pos = at(d.id)
    if !classOf[StaticAnnotation].isAssignableFrom(d.runtimeClass) then
      report("V101", Severity.Error, pos, d.fullName, "a constraint class must extend StaticAnnotation")
    if reflectVisible && !d.annotations.exists(_.annotationType == ReflectId) then
      report("V101", Severity.Error, pos, d.fullName, "a constraint class must carry @reflect, so that every module describes it (4.1)")
    try builder.definitionOf(d.runtimeClass)
    catch case e: Exception => report(e, pos, d.fullName)

  /** V101: an annotation class that composes constraints or overrides their attributes, without `@Constraint`. */
  private def annotationClass(d: ClassDescriptor[Any]): Unit =
    val composes  = d.annotations.exists(a => isConstraint(a.annotationType) || a.annotationType == Reflection.of[ReportAsSingleViolation].id)
    val overrides = d.primaryConstructor.exists(_.parameters.exists(_.isAnnotated[OverridesAttribute]))
    if composes || overrides then
      report("V101", Severity.Error, at(d.id), d.fullName, "composes constraints or overrides their attributes, but carries no @Constraint (4.1, 4.3)")

  /** V107: a group sequence, flattened as the engine flattens it, whose members must be groups (traits). */
  private def groupSequence(d: ClassDescriptor[Any]): Unit =
    val pos = at(d.id)
    try engine.sequenceOf(d.runtimeClass)
    catch case e: Exception => report(e, pos, d.fullName)
    d.annotation[GroupSequence].foreach { gs =>
      gs.value.filterNot(_.isInterface).foreach { m =>
        report("V107", Severity.Error, pos, d.fullName, s"the group sequence names ${m.getName}, which is not a group: groups are traits (4.5)")
      }
    }

  private val groupsSeen = mutable.Set.empty[Class[?]]

  /** V107 for the groups a constraint names: a group sequence among them must flatten. */
  private def groups(c: ConstraintDescriptor, pos: String, subject: String): Unit =
    c.groups.foreach { g =>
      if groupsSeen.add(g) then
        try engine.sequenceOf(g)
        catch case e: Exception => report(e, pos, subject)
    }

  // ---------------------------------------------------------------------------------------------------------------------

  private def domainClass(d: ClassDescriptor[Any], own: Set[SymbolId]): Unit =
    val pos = at(d.id)
    var ok  = true
    val declarations = builder.declarationsFor(d)
    declarations.foreach { declaration =>
      if d.property(declaration.path.head).isEmpty then
        val p = if declaration.position.nonEmpty then declaration.position else pos
        report("V105", Severity.Error, p, d.fullName, s"${d.fullName} has no property ${declaration.path.head}")
        ok = false
    }
    try builder.classLevel(d)
    catch
      case e: Exception =>
        report(e, pos, d.fullName)
        ok = false
    // A property inherited from a class this module describes is checked there.
    val checked = d.properties.filter(p => !p.isInherited || !own(p.declaringClass.id) || declarations.exists(_.path.head == p.name))
    val pcs = checked.flatMap { p =>
      try
        val node = builder.propertyNode(d, p, declarations)
        if node.isEmpty then None else Some(PropertyConstraints[Any](p.name, p, node))
      catch
        case e: Exception =>
          val declarationPosition = declarations.find(_.path.head == p.name).map(_.position).filter(_.nonEmpty)
          report(e, declarationPosition.getOrElse(at(p.id, d.id)), s"${d.fullName}.${p.name}")
          ok = false
          None
    }.toVector
    // V105 property by property; `finish` would stop at the first.
    pcs.foreach { pc =>
      pc.node.constraints.filter(_.crossProperty).foreach { c =>
        c.dependencies.filter(d.property(_).isEmpty).foreach { dep =>
          report("V105", Severity.Error, at(pc.member.id, d.id), s"${d.fullName}.${pc.name}", s"$c reads the property $dep, which ${d.fullName} does not have")
          ok = false
        }
      }
    }
    if ok then
      try
        val metadata = builder.finish(d, pcs)
        if metadata.isConstrained then constrained += 1
        metadata.objectConstraints.foreach { c =>
          constraints += 1
          cross += 1
          dependencies += c.dependencies.size
          val checkPosition = c.annotation.asInstanceOf[com.anjunar.scalaee.validation.spi.ObjectDeclaration].position
          groups(c, if checkPosition.nonEmpty then checkPosition else pos, d.fullName)
        }
      catch
        case e: Exception =>
          val checkPos = builder.checksPositionFor(d).filter(_.nonEmpty).getOrElse(pos)
          report(e, checkPos, d.fullName)
    else if pcs.nonEmpty then constrained += 1
    pcs.foreach(pc => property(d, pc))
    methods(d)
    typeArguments(d, checked, pcs)

  /** The static checks of one constrained property. */
  private def property(d: ClassDescriptor[Any], pc: PropertyConstraints[Any]): Unit =
    val p       = pc.member
    val pos     = builder.declarationsFor(d).find(_.path.head == p.name).map(_.position).filter(_.nonEmpty).getOrElse(at(p.id, d.id))
    val subject = s"${d.fullName}.${p.name}"
    if p.kind == PropertyKind.Def then
      report("V203", Severity.Info, pos, subject, "constraints on a def are validated, unlike with Hibernate Validator (Q-V4)")
    val all = pc.node.all
    constraints += all.size
    all.foreach { c =>
      if c.crossProperty then
        cross += 1
        dependencies += c.dependencies.size
        if c.dependencies.contains(p.name) then
          report("V205", Severity.Warning, pos, subject, s"$c depends on its own property ${p.name}")
    }

    def level(node: ConstraintNode, tpe: Option[Type], where: String): Unit =
      val cls = tpe.flatMap(types.erasure)
      node.constraints.foreach(c => constraint(c, cls, pos, subject + where))
      duplicates(node.constraints, pos, subject + where)
      if node.cascades then cascade(tpe, pos, subject + where)
      if node.nested.nonEmpty then checkNested(tpe, node.nested, subject + where)
      node.each.foreach(n => level(n, tpe.flatMap(types.element(_, types.Level.Each)), where + "[each]"))
      node.eachKey.foreach(n => level(n, tpe.flatMap(types.element(_, types.Level.Key)), where + "[key]"))
      node.eachValue.foreach(n => level(n, tpe.flatMap(types.element(_, types.Level.Value)), where + "[value]"))

    level(pc.node, Some(types.value(p.tpe)), "")

  private def checkNested(tpe: Option[Type], declarations: Vector[com.anjunar.scalaee.validation.spi.PropertyDeclaration], subject: String): Unit =
    val target = tpe.map(types.cascadeTarget).flatMap(types.erasure).flatMap(c => registry.forClass(c.asInstanceOf[Class[Any]]))
    declarations.foreach { declaration =>
      target match
        case Some(d) =>
          d.property(declaration.path.head) match
            case Some(p) =>
              val declPos = if declaration.position.nonEmpty then declaration.position else at(p.id, d.id)
              val name = s"$subject.${p.name}"
              try
                val node = builder.propertyNode(d, p, Vector(declaration))
                def nestedLevel(n: ConstraintNode, vt: Option[Type], where: String): Unit =
                  val cls = vt.flatMap(types.erasure)
                  n.constraints.foreach(c => constraint(c, cls, declPos, name + where))
                  duplicates(n.constraints, declPos, name + where)
                  if n.cascades then cascade(vt, declPos, name + where)
                  if n.nested.nonEmpty then checkNested(vt, n.nested, name + where)
                  n.each.foreach(en => nestedLevel(en, vt.flatMap(types.element(_, types.Level.Each)), where + "[each]"))
                  n.eachKey.foreach(kn => nestedLevel(kn, vt.flatMap(types.element(_, types.Level.Key)), where + "[key]"))
                  n.eachValue.foreach(vn => nestedLevel(vn, vt.flatMap(types.element(_, types.Level.Value)), where + "[value]"))
                nestedLevel(node, Some(types.value(p.tpe)), "")
              catch case e: Exception => report(e, declPos, name)
            case None =>
              val declPos = if declaration.position.nonEmpty then declaration.position else at(d.id)
              report("V105", Severity.Error, declPos, subject, s"${d.fullName} has no property ${declaration.path.head}")
        case None =>
          report("V201", Severity.Error, declaration.position, subject, "nested rule target is not described by Scala EE Reflection")
    }

  /** V104, V111, V207 and the groups of one constraint and its composing constraints, on values of class `cls`. */
  private def constraint(c: ConstraintDescriptor, cls: Option[Class[?]], pos: String, subject: String): Unit =
    cls.foreach { k =>
      if c.validators.nonEmpty && !c.validators.exists(_.acceptsDeclared(k)) then
        val accepted = c.validators.map(_.valueClass.runtimeClass.getName).distinct.mkString(", ")
        report("V104", Severity.Error, pos, subject, s"no validator of $c accepts the declared type ${k.getName} (its validators take $accepted)")
    }
    pattern(c.annotation).foreach((regexp, flags) => regex(c, regexp, flags, pos, subject))
    messageKeys(c.messageTemplate).filterNot(resolves).foreach { key =>
      report("V207", Severity.Warning, pos, subject, s"the message key $key of $c has no message for the default locale ${options.defaultLocale} (8.3)")
    }
    groups(c, pos, subject)
    c.composing.foreach(m => constraint(m, cls, pos, subject))

  /** V204: constraints of the same class twice at one level, with the same groups. */
  private def duplicates(cs: Vector[ConstraintDescriptor], pos: String, subject: String): Unit =
    cs.groupBy(c => (c.annotationClass, c.groups.toSet)).foreach { case ((cls, gs), same) =>
      if same.size > 1 then
        report("V204", Severity.Warning, pos, subject, s"@${cls.getSimpleName} ${same.size} times with the same groups (${gs.map(_.getSimpleName).toSeq.sorted.mkString(", ")})")
    }

  /** V202, V201: what `@Valid` cascades into must be a described class. */
  private def cascade(tpe: Option[Type], pos: String, subject: String): Unit =
    tpe.map(types.cascadeTarget).flatMap(types.erasure).foreach { k =>
      val b = ConstraintValidator.boxed(k)
      if leaf(b) then
        report("V202", Severity.Warning, pos, subject, s"@Valid on a ${b.getName}, which cannot cascade: it has no constrained properties")
      else if b != classOf[Object] && registry.forClass(b.asInstanceOf[Class[Any]]).isEmpty && !describedSubclass(b) then
        report("V201", Severity.Error, pos, subject, s"@Valid cascades into ${b.getName}, which Scala EE Reflection does not describe (13.3)")
    }

  private def leaf(c: Class[?]): Boolean =
    c.isPrimitive || c == classOf[String] || classOf[Number].isAssignableFrom(c) || c == classOf[java.lang.Boolean] ||
      c == classOf[java.lang.Character] || c.isEnum || classOf[scala.reflect.Enum].isAssignableFrom(c) ||
      ((c.getName.startsWith("java.") || c.getName.startsWith("scala.")) && !types.isCollection(c) && !types.isMap(c))

  private lazy val describedClasses: Vector[Class[?]] = registry.classes.iterator.map(_.runtimeClass).toVector

  private def describedSubclass(c: Class[?]): Boolean = describedClasses.exists(x => c.isAssignableFrom(x))

  // V111 -----------------------------------------------------------------------------------------------------------------

  /** The pattern of a built-in that has one: `@Pattern`'s, and `@Email`'s and `@URL`'s where they narrow. */
  private def pattern(a: StaticAnnotation): Option[(String, Int)] =
    def flags(fs: Array[Pattern.Flag]): Int = fs.foldLeft(0)(_ | _.value)
    a match
      case p: Pattern                                        => Some(p.regexp -> flags(p.flags))
      case e: Email if !(e.regexp == ".*" && e.flags.isEmpty) => Some(e.regexp -> flags(e.flags))
      case u: URL if !(u.regexp == ".*" && u.flags.isEmpty)   => Some(u.regexp -> flags(u.flags))
      case _                                                 => None

  private def regex(c: ConstraintDescriptor, regexp: String, flags: Int, pos: String, subject: String): Unit =
    import RegexGate.Verdict
    val shown = s"the pattern '$regexp' of $c"
    (RegexGate.verdict(regexp, flags), options.esVersion) match
      case (Verdict.Unsupported(reason), Some(es)) =>
        report("V111", Severity.Error, pos, subject, s"$shown cannot run on Scala.js at any ECMAScript version ($reason); the module links for ${RegexGate.name(es)}")
      case (Verdict.Supported(need, because), Some(es)) if need > es =>
        report("V111", Severity.Error, pos, subject, s"$shown needs ${RegexGate.name(need)} on Scala.js (${because.mkString(", ")}), and the module links for ${RegexGate.name(es)}")
      case (Verdict.Unsupported(reason), None) =>
        report("V111", Severity.Hint, pos, subject, s"$shown cannot run on Scala.js at any ECMAScript version ($reason); the module has no Scala.js target")
      case (Verdict.Supported(need, because), None) if need > 2015 =>
        report("V111", Severity.Hint, pos, subject, s"$shown needs ${RegexGate.name(need)} on Scala.js (${because.mkString(", ")}), above Scala.js's default ECMAScript 2015; the module has no Scala.js target")
      case _ => ()

  // V207 -----------------------------------------------------------------------------------------------------------------

  private val CatalogResource = "META-INF/com/anjunar/scalaee/validation/catalog"

  /** The catalogs the plugin generated for this module and its dependencies (each names itself in `CatalogResource`),
    * then the built-in catalog, as a factory consults them (8.2).
    */
  private lazy val catalogs: Vector[MessageCatalog] =
    val names = loader.getResources(CatalogResource).asScala.toVector.flatMap { url =>
      val in = url.openStream()
      try new String(in.readAllBytes(), StandardCharsets.UTF_8).linesIterator.map(_.trim).filter(_.nonEmpty).toVector
      finally in.close()
    }.distinct
    names.flatMap { name =>
      try Some(Class.forName(name + "$", true, loader).getField("MODULE$").get(null).asInstanceOf[MessageCatalog])
      catch
        case e: Exception =>
          report("V207", Severity.Warning, "-", name, s"the catalog object $name cannot be loaded: $e")
          None
    } :+ BuiltInMessages

  private lazy val chain: Vector[LocaleTag] = locale.parents :+ LocaleTag.Root

  private def resolves(key: String): Boolean = chain.exists(l => catalogs.exists(_.message(key, l).isDefined))

  /** The catalog keys of a template: `{…}` with a dot, not escaped; names without a dot are parameters (8.2). */
  private def messageKeys(template: String): Vector[String] =
    """(?<!\\)\{([^{}\\]+)\}""".r.findAllMatchIn(template).map(_.group(1)).filter(_.contains('.')).toVector.distinct

  // V103 -----------------------------------------------------------------------------------------------------------------

  /** V103: validation annotations on methods with parameters, on their parameters, and on constructor parameters that
    * are not properties: method validation is not supported (3.2).
    */
  private def methods(d: ClassDescriptor[Any]): Unit =
    d.declared.methods.foreach { m =>
      val pos = at(m.id, d.id)
      if m.parameterLists.nonEmpty then
        m.declaredAnnotations.filter(a => isValidation(a.annotationType)).foreach { a =>
          report("V103", Severity.Error, pos, s"${d.fullName}.${m.name}", s"@${simpleName(a.annotationType)} on a method with parameters: method validation is not supported (3.2)")
        }
      m.parameters.foreach { prm =>
        prm.declaredAnnotations.filter(a => isValidation(a.annotationType)).foreach { a =>
          report("V103", Severity.Error, pos, s"${d.fullName}.${m.name}", s"@${simpleName(a.annotationType)} on the parameter ${prm.name}: method validation is not supported (3.2)")
        }
      }
    }
    d.declared.constructors.foreach { ctor =>
      ctor.parameters.foreach { prm =>
        if d.property(prm.name).isEmpty then
          prm.declaredAnnotations.filter(a => isValidation(a.annotationType)).foreach { a =>
            report("V103", Severity.Error, at(ctor.id, d.id), d.fullName, s"@${simpleName(a.annotationType)} on the constructor parameter ${prm.name}, which is not a property: parameters are not validated (3.2)")
          }
      }
    }

  // V112, V206 -----------------------------------------------------------------------------------------------------------

  private def typeArguments(d: ClassDescriptor[Any], properties: Seq[MemberProperty[Any, ?]], pcs: Vector[PropertyConstraints[Any]]): Unit =
    properties.foreach { p =>
      val annotations = types.typeAnnotations(p.tpe).filter(a => isValidation(a.annotationType))
      if annotations.nonEmpty then
        val pos     = at(p.id, d.id)
        val subject = s"${d.fullName}.${p.name}"
        val names   = annotations.map(a => "@" + simpleName(a.annotationType)).distinct.mkString(", ")
        report(
          "V112",
          Severity.Error,
          pos,
          subject,
          s"$names on a type argument of ${p.tpe.show}: not validated while Scala EE Reflection does not render annotated types (RR-V2); " +
            s"write @Each(Array(new …())) on the property instead (6.4)"
        )
        val containers = pcs.find(_.name == p.name).exists(pc => pc.node.each.isDefined || pc.node.eachKey.isDefined || pc.node.eachValue.isDefined)
        if containers then
          report("V206", Severity.Warning, pos, subject, s"both container element syntaxes: @Each, @EachKey or @EachValue, and $names on a type argument (6.4)")
    }

  // V201 in the Annotated scope (13.3) --------------------------------------------------------------------------------

  private def undescribed(classDirectory: java.nio.file.Path): Unit =
    val findings = TastyScan.scan(
      classDirectory,
      options.classpath,
      name => registry.find(name).exists(_.isAnnotated[Constraint]) || isValidation(SymbolId(name.replace('.', '/') + "#")),
      name => registry.find(name).isDefined
    )
    findings.foreach { f =>
      report(
        "V201",
        Severity.Error,
        f.position,
        f.className,
        s"carries ${f.annotations.distinct.mkString(", ")} but is not described: the module's reflectionScope is Annotated, which describes a class marked " +
          "with @reflect or with a member whose annotation is, unless @unreflected, reflectionExclude or a visibility below public keeps it out " +
          "(13.3). Remove what keeps it out, or mark the class with @reflect"
      )
    }
