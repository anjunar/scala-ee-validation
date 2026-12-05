//> using scala 3.9.0
// Group inheritance through class literals: does Class.isAssignableFrom work for traits on every platform? (ARCHITECTURE.md 4.7)
trait Default
trait Strict extends Default
trait Other
object GroupClassProbe:
  def main(args: Array[String]): Unit =
    println(s"Default.isAssignableFrom(Strict) = ${classOf[Default].isAssignableFrom(classOf[Strict])}")
    println(s"Strict.isAssignableFrom(Default) = ${classOf[Strict].isAssignableFrom(classOf[Default])}")
    println(s"Default.isAssignableFrom(Other) = ${classOf[Default].isAssignableFrom(classOf[Other])}")
    println(s"Strict name = ${classOf[Strict].getName}")
