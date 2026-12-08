package com.anjunar.scalaee.validation.check

import com.anjunar.scalaee.reflection.{Reflection, SymbolId, Type}

import scala.collection.mutable

/** Reflection's types (Refl. 6.3) as the build check reads them: the class a type erases to, and the type that the
  * constraints of each container level see (6.4). Best effort: where a type is not a plain class, an applied class or an
  * annotated one, the check has no class and skips the checks that need one.
  *
  * With `holders`, a member declared with a holder type of Scala EE Property is read as `PropertyValueAccess` reads it
  * (9.3, A-V2): the module validates its holders' values, not the holders.
  */
private[check] final class Types(loader: ClassLoader, holders: Boolean = false):

  private val classes = mutable.Map.empty[SymbolId, Option[Class[?]]]

  private val Option_     = SymbolId("scala/Option#")
  private val Some_       = SymbolId("scala/Some#")
  private val ArraySymbol = SymbolId("scala/Array#")

  // Scala EE Property's holder types as its resolution engine recognises them: by the declared type, from a closed table
  // (Prop. 12.3); a list or set is read as a `Vector` of its elements, a map as a `VectorMap` (PropertyValueAccess).
  private val Core      = "com/anjunar/scalaee/property/"
  private val Scalars   = Set(s"${Core}Property#", s"${Core}ReadOnlyProperty#")
  private val Sequences = Set(s"${Core}ListProperty#", s"${Core}ReadOnlyListProperty#", s"${Core}SetProperty#", s"${Core}ReadOnlySetProperty#")
  private val Maps      = Set(s"${Core}MapProperty#", s"${Core}ReadOnlyMapProperty#")
  private val VectorT    = Type.Class(SymbolId("scala/collection/immutable/Vector#"))
  private val VectorMapT = Type.Class(SymbolId("scala/collection/immutable/VectorMap#"))

  /** What a member of type `t` is read as when `t` is one of Property's holder types and the check reads holders: the
    * value type of a `Property` or `ReadOnlyProperty`, a `Vector` of a list's or set's elements, a `VectorMap` of a map's
    * entries. `None` for any other type.
    */
  def read(t: Type): Option[Type] =
    if !holders then None
    else
      t match
        case Type.Annotated(u, _) => read(u)
        case Type.Applied(Type.Class(s), args) =>
          if args.size == 1 && Scalars(s.value) then Some(args.head)
          else if args.size == 1 && Sequences(s.value) then Some(Type.Applied(VectorT, args))
          else if args.size == 2 && Maps(s.value) then Some(Type.Applied(VectorMapT, args))
          else None
        case _ => None

  private val primitives: Map[String, Class[?]] = Map(
    "scala/Int#"     -> classOf[Int],
    "scala/Long#"    -> classOf[Long],
    "scala/Double#"  -> classOf[Double],
    "scala/Float#"   -> classOf[Float],
    "scala/Short#"   -> classOf[Short],
    "scala/Byte#"    -> classOf[Byte],
    "scala/Char#"    -> classOf[Char],
    "scala/Boolean#" -> classOf[Boolean],
    "scala/Unit#"    -> classOf[scala.runtime.BoxedUnit]
  )
  private val tops = Set("scala/Any#", "scala/AnyRef#", "scala/AnyVal#", "scala/Matchable#", "scala/Nothing#", "scala/Null#", "scala/Singleton#")

  /** The class of `symbol`: described, primitive, or loaded by its binary name (`a/b/Outer#Inner#` is `a.b.Outer$Inner`). */
  def classFor(symbol: SymbolId): Option[Class[?]] =
    classes.getOrElseUpdate(
      symbol, {
        val s = symbol.value
        if primitives.contains(s) then primitives.get(s)
        else if tops(s) then Some(classOf[Object])
        else
          Reflection.registry.bySymbol(symbol).map(_.runtimeClass).orElse {
            if !s.endsWith("#") then None
            else
              val binary = s.stripSuffix("#").replace('/', '.').replace('#', '$')
              try Some(Class.forName(binary, false, loader))
              catch case _: ClassNotFoundException | _: LinkageError => None
          }
      }
    )

  /** The class `t` erases to. */
  def erasure(t: Type): Option[Class[?]] = t match
    case Type.Class(s)                                  => classFor(s)
    case Type.Applied(Type.Class(ArraySymbol), Seq(e)) => erasure(e).map(_.arrayType())
    case Type.Applied(c, _)                             => erasure(c)
    case Type.Annotated(u, _)                           => erasure(u)
    case Type.Param(_, _) | Type.Wildcard(_, _)         => Some(classOf[Object])
    case _                                              => None

  /** The type a property's own constraints see: an `Option` unwrapped, as the engine unwraps it (6.4), a holder read as
    * its value (`read`), and type annotations dropped.
    */
  def value(t: Type): Type = t match
    case Type.Annotated(u, _)                                         => value(u)
    case Type.Applied(Type.Class(s), Seq(a)) if s == Option_ || s == Some_ => value(a)
    case other                                                        => read(other).fold(other)(value)

  enum Level:
    case Each, Key, Value

  /** The type of the elements (`Each`), keys (`Key`) or values (`Value`) of container type `t` (6.4): `@Each` on a map
    * applies to its values. `None` where `t` is not an applied container type the check knows.
    */
  def element(t: Type, level: Level): Option[Type] =
    value(t) match
      case Type.Applied(c, args) =>
        erasure(c).flatMap { cls =>
          if isMap(cls) && args.size == 2 then Some(value(if level == Level.Key then args(0) else args(1)))
          else if level == Level.Each && args.size == 1 && (isCollection(cls) || cls.isArray) then Some(value(args(0)))
          else None
        }
      case _ => None

  /** What `@Valid` on a property of type `t` cascades into: the elements of a collection or array, the values of a map,
    * else the value itself (6.3).
    */
  def cascadeTarget(t: Type): Type =
    val v = value(t)
    element(v, Level.Each).getOrElse(v)

  def isMap(c: Class[?]): Boolean = classOf[scala.collection.Map[?, ?]].isAssignableFrom(c) || classOf[java.util.Map[?, ?]].isAssignableFrom(c)

  def isCollection(c: Class[?]): Boolean =
    classOf[scala.collection.IterableOnce[?]].isAssignableFrom(c) || classOf[java.util.Collection[?]].isAssignableFrom(c)

  /** The annotations written on the type arguments of `t`, at any depth, or on `t` itself. */
  def typeAnnotations(t: Type): Seq[com.anjunar.scalaee.reflection.AnnotationData] = t match
    case Type.Annotated(u, as)  => as ++ typeAnnotations(u)
    case Type.Applied(c, args)  => typeAnnotations(c) ++ args.flatMap(typeAnnotations)
    case Type.Union(ms)         => ms.flatMap(typeAnnotations)
    case Type.Intersection(ms)  => ms.flatMap(typeAnnotations)
    case Type.Wildcard(lo, hi)  => typeAnnotations(lo) ++ typeAnnotations(hi)
    case Type.Opaque(_, args)   => args.flatMap(typeAnnotations)
    case _                      => Nil
