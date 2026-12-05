import java.time.*
import scala.util.Try

object Main:
  private def show(name: String)(body: => Any): Unit =
    println(s"$name: ${Try(body).fold(e => s"FAILS ${e.getClass.getName}: ${e.getMessage}", _.toString)}")

  def main(args: Array[String]): Unit =
    show("TimeZone.getDefault.getID")(java.util.TimeZone.getDefault.getID)
    show("ZoneId.systemDefault")(ZoneId.systemDefault())
    show("Clock.systemDefaultZone")(Clock.systemDefaultZone())
    show("LocalDate.now(systemDefaultZone)")(LocalDate.now(Clock.systemDefaultZone()))
    val offset = ZoneOffset.ofTotalSeconds(-new scalajs.js.Date().getTimezoneOffset().toInt * 60)
    show("LocalDate.now(Clock.system(offset of js.Date))")(LocalDate.now(Clock.system(offset)))
    show("ZoneId.of(Europe/Berlin)")(ZoneId.of("Europe/Berlin"))
