package com.anjunar.scalaee.validation.check

import java.nio.file.{Files, Path}
import scala.quoted.Quotes
import scala.tasty.inspector.{Inspector, Tasty, TastyInspector}

/** The classes of a module that carry validation annotations but are not described (V201 in the `Annotated` scope,
  * 13.3), read from the module's TASTy with the TASTy Inspector. Scala EE Reflection does not describe them, so the
  * registry cannot tell; the scan only runs where the scope is `Annotated`, and the plugin then puts the inspector on
  * the check's class path. No other class of the check refers to the inspector.
  */
private[check] object TastyScan:

  final case class Finding(className: String, position: String, annotations: Vector[String])

  /** The classes under `classDirectory` that `isDescribed` does not know and that carry, on a constructor parameter or a
    * member, an annotation whose class `isValidation` accepts (full names).
    */
  def scan(classDirectory: Path, classpath: Seq[Path], isValidation: String => Boolean, isDescribed: String => Boolean): Vector[Finding] =
    val tastyFiles =
      if !Files.isDirectory(classDirectory) then Nil
      else
        val stream = Files.walk(classDirectory)
        try stream.iterator().asScala.filter(_.toString.endsWith(".tasty")).map(_.toString).toList
        finally stream.close()
    if tastyFiles.isEmpty then Vector.empty
    else
      val findings = Vector.newBuilder[Finding]
      val inspector = new Inspector:
        def inspect(using q: Quotes)(tastys: List[Tasty[q.type]]): Unit =
          import q.reflect.*
          def validation(sym: Symbol): Vector[String] =
            sym.annotations.iterator.map(_.tpe.typeSymbol.fullName).filter(isValidation).map(n => "@" + n.substring(n.lastIndexOf('.') + 1)).toVector
          object classes extends TreeTraverser:
            override def traverseTree(tree: Tree)(owner: Symbol): Unit =
              tree match
                case cd: ClassDef =>
                  val sym  = cd.symbol
                  val name = sym.fullName
                  if !sym.flags.is(Flags.Module) && !isDescribed(name) then
                    val members = sym.primaryConstructor.paramSymss.flatten ++ sym.declaredFields ++ sym.declaredMethods
                    val marks   = members.flatMap(validation).toVector
                    if marks.nonEmpty then
                      val pos =
                        try s"${cd.pos.sourceFile.path.replace(java.io.File.separatorChar, '/')}:${cd.pos.startLine + 1}:${cd.pos.startColumn + 1}"
                        catch case _: Exception => "-"
                      findings += Finding(name, pos, marks)
                case _ => ()
              super.traverseTree(tree)(owner)
          tastys.foreach(t => classes.traverseTree(t.ast)(Symbol.spliceOwner))
      val cp = classpath.map(_.toString).filterNot(_ == classDirectory.toString).toList
      TastyInspector.inspectAllTastyFiles(tastyFiles, Nil, classDirectory.toString :: cp)(inspector)
      findings.result().sortBy(_.className)

  extension [A](it: java.util.Iterator[A])
    private def asScala: Iterator[A] = scala.jdk.CollectionConverters.IteratorHasAsScala(it).asScala
