//> using scala 3.9.0
// Does java.util.Locale link on Scala.js, and does locale-sensitive formatting work? (ARCHITECTURE.md 7, 9)
object LocaleProbe:
  def main(args: Array[String]): Unit =
    val l = java.util.Locale.GERMANY
    println(s"locale: ${l.toLanguageTag} ${String.format(l, "%,.2f", Double.box(1234.5))}")
