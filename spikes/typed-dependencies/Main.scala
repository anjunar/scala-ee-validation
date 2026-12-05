//> using scala 3.9.0
package dep

import scala.compiletime.testing.typeCheckErrors

final case class Booking(start: Int, end: Int, label: String)

object EndAfterStart extends PropertyRule[Booking, Int]:
  val start = dependency(_.start)                      // Dependency[Booking, Int]
  def isValid(end: Int, in: Snapshot[Booking]): Boolean = end >= in(start)

object Main:
  def main(args: Array[String]): Unit =
    println(s"platform: ${System.getProperty("java.vm.name")}")
    println(s"dependencies: ${EndAfterStart.dependencies.map(_.name)}")
    val b = Booking(10, 12, "x")
    def reader(changes: Map[String, Any]): String => Any = n =>
      changes.getOrElse(n, n match
        case "start" => b.start
        case "end"   => b.end
        case "label" => b.label)
    println(s"instance:            end=12 valid=${EndAfterStart.isValid(b.end, Snapshot.of(reader(Map.empty)))}")
    println(s"overlay start=15:    end=12 valid=${EndAfterStart.isValid(b.end, Snapshot.of(reader(Map("start" -> 15))))}")
    println(s"overlay end=20, s=15: valid=${EndAfterStart.isValid(20, Snapshot.of(reader(Map("start" -> 15))))}")
    val wrongType = typeCheckErrors("""
      object R extends dep.PropertyRule[dep.Booking, Int]:
        val label = dependency(_.label)
        def isValid(v: Int, in: dep.Snapshot[dep.Booking]): Boolean = v >= in(label)
    """).map(_.message.linesIterator.next())
    println(s"a String dependency compared with an Int: ${wrongType.mkString(" | ")}")
    val notMember = typeCheckErrors("""
      object R2 extends dep.PropertyRule[dep.Booking, Int]:
        val s = dependency(_.startt)
        def isValid(v: Int, in: dep.Snapshot[dep.Booking]): Boolean = true
    """).map(_.message.linesIterator.next())
    println(s"a misspelt property: ${notMember.mkString(" | ")}")
    val expression = typeCheckErrors("""
      object R3 extends dep.PropertyRule[dep.Booking, Int]:
        val s = dependency(_.start + 1)
        def isValid(v: Int, in: dep.Snapshot[dep.Booking]): Boolean = true
    """).map(_.message.linesIterator.next())
    println(s"an expression instead of a property: ${expression.mkString(" | ")}")
    val otherClass = typeCheckErrors("""
      object R4 extends dep.PropertyRule[dep.Booking, Int]:
        def isValid(v: Int, in: dep.Snapshot[dep.Booking]): Boolean = v >= in(dep.Dependency[String, Int]("length"))
    """).map(_.message.linesIterator.next())
    println(s"a dependency of another class: ${otherClass.mkString(" | ")}")
