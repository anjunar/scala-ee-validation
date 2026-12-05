package app

import com.anjunar.scalaee.validation.constraints.*

// V104: no validator of @Size takes an Int.
final case class Form(@Size(max = 1) n: Int)
