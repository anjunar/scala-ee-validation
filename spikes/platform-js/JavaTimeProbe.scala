//> using scala 3.9.0
// Does java.time link on Scala.js without scala-java-time? (ARCHITECTURE.md 9)
object JavaTimeProbe:
  def main(args: Array[String]): Unit =
    println(s"today after epoch: ${java.time.LocalDate.now().isAfter(java.time.LocalDate.of(1970, 1, 1))}")
