//> using scala 3.9.0
// Does java.util.ResourceBundle link on Scala.js? (ARCHITECTURE.md 7, 9)
object ResourceBundleProbe:
  def main(args: Array[String]): Unit =
    val b = java.util.ResourceBundle.getBundle("ValidationMessages")
    println(s"bundle: ${b.getString("x")}")
