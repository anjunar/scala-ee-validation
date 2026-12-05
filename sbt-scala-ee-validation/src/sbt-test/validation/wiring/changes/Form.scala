package app

import com.anjunar.scalaee.validation.constraints.*

final case class Form(@Min(1) n: Int)
