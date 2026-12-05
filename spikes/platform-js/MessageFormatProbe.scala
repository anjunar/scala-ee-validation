//> using scala 3.9.0
// Does java.text.MessageFormat link on Scala.js? (ARCHITECTURE.md 7, 9)
object MessageFormatProbe:
  def main(args: Array[String]): Unit =
    println(java.text.MessageFormat.format("between {0} and {1}", Int.box(1), Int.box(2)))
