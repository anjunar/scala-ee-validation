package probe.app

import com.anjunar.scalaee.reflection.*
import com.anjunar.scalaee.reflection.Property as MemberProperty
import probe.constraints.*

import scala.compiletime.testing.typeCheckErrors

/** Prints what a validator built on Scala EE Reflection's public API sees, and runs a deliberately tiny validation
  * routine over it. The same lines are expected on the JVM, in a native image and on Node.js, except the platform line
  * and the lines marked "platform-dependent".
  */
object Probe:

  def main(args: Array[String]): Unit =
    println(s"platform: ${System.getProperty("java.vm.name")}")
    for name <- Seq("probe.app.Booking", "probe.app.Address", "probe.app.Lambda", "probe.app.Tagged") do describe(name)
    typed()
    selectors()
    validation()
    regex()

  // ---------------------------------------------------------------------------------------------------------------
  // What the metadata holds

  def render(v: AnnotationValue): String = v match
    case AnnotationValue.Bool(b)            => b.toString
    case AnnotationValue.Integral(l, _)     => l.toString
    case AnnotationValue.Floating(d, _)     => d.toString
    case AnnotationValue.Str(s)             => "\"" + s + "\""
    case AnnotationValue.ClassRef(t)        => s"classOf[${t.show}]"
    case AnnotationValue.EnumCase(e, n)     => s"${e.value}/$n"
    case AnnotationValue.Arr(es)            => es.map(render).mkString("[", ",", "]")
    case AnnotationValue.Nested(d)          => s"@${d.annotationType.value}"
    case AnnotationValue.Unevaluated(src)   => s"Unevaluated($src)"

  def show(a: Annotation): String =
    val values = a.values.toSeq.sortBy(_._1).map((k, v) => s"$k=${render(v)}${if a.isExplicit(k) then "" else "*"}")
    val inst   = a.instance.map(_.getClass.getName.stripPrefix("probe.constraints.")).getOrElse("none")
    s"@${a.annotationType.simpleName} site=${a.site} inherited=${a.isInherited} source=${a.source.value} " +
      s"values={${values.mkString(", ")}} instance=$inst"

  def describe(name: String): Unit =
    Reflection.registry.find(name) match
      case None => println(s"describe $name: not described")
      case Some(d) =>
        println(s"describe $name: ${d.properties.size} properties")
        for p <- d.properties do
          println(s"  ${p.name}: ${p.tpe.show} kind=${p.kind} readable=${p.isReadable}")
          println(s"    tpe structure: ${p.tpe}")
          for a <- p.annotations do
            println(s"    ${show(a)}")
            for m <- a.metaAnnotations if m.annotationType.simpleName != "constraint" do
              println(s"      meta ${show(m)}")

  // ---------------------------------------------------------------------------------------------------------------
  // Typed instances: the rule object, the composed constraint, the lambda

  def typed(): Unit =
    val d   = Reflection.of[Booking]
    val end = d.property("end").get
    val sat = end.annotation[Satisfies].get
    println(s"typed: Satisfies.rule eq EndAfterStart = ${sat.rule eq EndAfterStart}; dependsOn = ${sat.rule.dependsOn}")
    println(s"typed: After.property = ${end.annotation[After].get.property}")
    val login    = d.property("login").get.findAnnotation[Username].get
    val composed = login.metaAnnotations.flatMap(_.instance).collect {
      case s: Size     => s"Size(${s.min},${s.max})"
      case _: NotBlank => "NotBlank"
    }
    println(s"typed: Username composes ${composed.mkString(", ")}")
    val lambda = Reflection.of[Lambda].property("value").get
    val outcome =
      try s"instance ${lambda.annotation[SatisfiesFn]}"
      catch case e: ReflectionException => s"${e.getClass.getSimpleName}"
    println(s"typed: SatisfiesFn with a function argument: isAnnotated=${lambda.isAnnotated[SatisfiesFn]}, annotation -> $outcome")

  // ---------------------------------------------------------------------------------------------------------------
  // Compile-time checked property references

  def selectors(): Unit =
    println(s"selector: _.start -> ${PropertyRef.name[Booking](_.start)}")
    println(s"selector: _.addresses -> ${PropertyRef.name[Booking](_.addresses)}")
    val e1 = typeCheckErrors("probe.constraints.PropertyRef.name[probe.app.Booking](_.start + 1)").map(_.message)
    val e2 = typeCheckErrors("probe.constraints.PropertyRef.name[probe.app.Booking](_.startt)").map(_.message)
    val e3 = typeCheckErrors("probe.constraints.PropertyRef.name[probe.app.Booking](b => b.copy())").map(_.message)
    println(s"selector: _.start + 1 -> ${e1.mkString(" | ")}")
    println(s"selector: _.startt -> ${e2.map(_.linesIterator.next()).mkString(" | ")}")
    println(s"selector: b => b.copy() -> ${e3.mkString(" | ")}")

  // ---------------------------------------------------------------------------------------------------------------
  // A tiny validation routine over the public API: property constraints, cross-property constraints, cascading

  final case class Violation(path: String, constraint: String, value: Any)

  private def inDefaultGroup(groups: Array[Class[?]]): Boolean = groups.isEmpty || groups.contains(classOf[Default])

  private val email = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$".r

  /** Checks one constraint instance; None if it is not a value constraint this probe knows. */
  private def check(c: Any, value: Any, owner: Any, d: ClassDescriptor[?]): Option[Boolean] = c match
    case nb: NotBlank => Option.when(inDefaultGroup(nb.groups))(value match
        case s: String => s.trim.nonEmpty
        case _         => false
      )
    case s: Size => Option.when(inDefaultGroup(s.groups))(value match
        case str: String => str.length >= s.min && str.length <= s.max
        case _           => true
      )
    case _: Email => Some(value match
        case s: String => email.matches(s)
        case _         => true
      )
    case a: After =>
      val other = d.property(a.property).get.asInstanceOf[MemberProperty[Any, Any]].get(owner)
      Some((value, other) match
        case (v: Int, o: Int) => if a.orEqual then v >= o else v > o
        case _                => true
      )
    case s: Satisfies => Some(s.rule.asInstanceOf[PropertyRule[Any, Any]].isValid(value, owner))
    case _            => None

  private def walk(obj: Any, prefix: String, onPath: List[AnyRef], out: collection.mutable.Buffer[Violation]): Unit =
    val ref = obj.asInstanceOf[AnyRef]
    if onPath.exists(_ eq ref) then return
    val d = Reflection.ofInstance(ref).get
    for p <- d.properties do
      val value = p.asInstanceOf[MemberProperty[Any, Any]].get(obj)
      val path  = prefix + p.name
      for a <- p.annotations; inst <- a.instance do
        inst match
          case u: Username =>
            // composing constraints, each reported on its own (Jakarta Validation 3.3 without @ReportAsSingleViolation)
            for m <- a.metaAnnotations; mi <- m.instance; ok <- check(mi, value, obj, d) if !ok do
              out += Violation(path, s"Username/${m.annotationType.simpleName}", value)
          case e: each =>
            value match
              case xs: Iterable[?] =>
                for (x, i) <- xs.zipWithIndex; c <- e.constraints; ok <- check(c, x, obj, d) if !ok do
                  out += Violation(s"$path[$i]", c.getClass.getSimpleName, x)
              case _ => ()
          case e: eachKey =>
            value match
              case m: Map[?, ?] =>
                for k <- m.keys; c <- e.constraints; ok <- check(c, k, obj, d) if !ok do
                  out += Violation(s"$path<key>[$k]", c.getClass.getSimpleName, k)
              case _ => ()
          case _: valid =>
            value match
              case None | null       => ()
              case Some(x)           => walk(x, path + ".", ref :: onPath, out)
              case xs: Iterable[?]   => xs.zipWithIndex.foreach((x, i) => walk(x, s"$path[$i].", ref :: onPath, out))
              case x                 => walk(x, path + ".", ref :: onPath, out)
          case c =>
            if check(c, value, obj, d).contains(false) then
              out += Violation(path, a.annotationType.simpleName, value)
      // container element constraints: only if the property type carries annotated type arguments
      p.tpe match
        case Type.Applied(_, args) if args.exists(_.isInstanceOf[Type.Annotated]) =>
          println(s"  (container element annotations present on ${p.name}: ${p.tpe.show})")
        case _ => ()

  def validation(): Unit =
    val b = Booking(
      name = " ",
      login = "al",
      email = "nope",
      start = 10,
      end = 5,
      addresses = List(Address("Main St", "12345"), Address("", "1")),
      tags = List("ok", " "),
      labels = Map(" " -> 1),
      notes = "",
      home = Some(Address("x", "123"))
    )
    val out = collection.mutable.ArrayBuffer.empty[Violation]
    walk(b, "", Nil, out)
    walk(Tagged(List("ok", " ", "long"), Map(" " -> 1, "k" -> 2)), "tagged.", Nil, out)
    for v <- out.sortBy(v => (v.path, v.constraint)) do println(s"violation: ${v.path} ${v.constraint} value=${v.value}")
    println(s"violations: ${out.size} (Booking.tags[1] and Booking.labels<key> would need type-annotation support)")

  // ---------------------------------------------------------------------------------------------------------------
  // java.util.regex on this platform (platform-dependent lines)

  def regex(): Unit =
    val patterns = Seq("(?<=a)b", "a++b", "\\p{L}+", "\\p{IsLatin}+", "(?<y>\\d{4})", "(?U)\\w+", "[a-z&&[^e]]+", "\\Qa.b\\E")
    for p <- patterns do
      val r =
        try
          val c = java.util.regex.Pattern.compile(p)
          s"compiles; matches äb=${c.matcher("äb").matches()} ab=${c.matcher("ab").matches()}"
        catch case e: Throwable => s"${e.getClass.getSimpleName}: ${Option(e.getMessage).map(_.linesIterator.next()).getOrElse("")}"
      println(s"regex (platform-dependent) $p -> $r")

/** For appScoped (reflectionScope := Annotated): which classes are described. */
object Scoped:
  def main(args: Array[String]): Unit =
    for n <- Seq("probe.app.Booking", "probe.app.PlainForm", "probe.app.MarkedForm", "probe.app.Address", "probe.app.Lambda",
        "probe.app.ZipCheck") do
      println(s"scoped: $n described=${Reflection.registry.find(n).isDefined}")
