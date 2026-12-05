package com.anjunar.scalaee.validation.sbt

import _root_.sbt.*
import _root_.sbt.Keys.*

/** The ECMAScript version a module's Scala.js rows link for (V111, 13.2), read without a dependency on sbt-scalajs: the
  * plugin must load in builds without it.
  *
  * The rows of a module are the projects that share a source directory with it, as the rows of a `projectMatrix` or of
  * a cross project share `src/main/scala`. Of those, a Scala.js row has the setting `scalaJSLinkerConfig`, whose
  * `esFeatures.esVersion.edition` is read reflectively: edition 5 is ECMAScript 5.1 (2011), edition 6 is 2015, and
  * edition `e` above it is `2009 + e`. Where several rows link, the lowest counts. The project's own setting
  * (`scalaJSLinkerConfig` at project level, not per configuration or task) is the one read.
  */
private[sbt] object EsVersions:

  def ofSiblings(state: State, self: ProjectRef): Option[Int] =
    val extracted = Project.extract(state)
    val structure = extracted.structure
    def sources(ref: ProjectRef): Set[File] =
      (ref / Compile / unmanagedSourceDirectories).get(structure.data).toSeq.flatten.map(_.getCanonicalFile).toSet
    val own = sources(self)
    val rows = structure.allProjectRefs.filter(ref => ref == self || (sources(ref) & own).nonEmpty)
    val years = rows.flatMap { ref =>
      structure.data.keys.iterator
        .filter(k => k.key.label == "scalaJSLinkerConfig" && k.scope == Scope(Select(ref), Zero, Zero, Zero))
        .flatMap(k => structure.data.get(k))
        .flatMap(edition)
        .map(e => if e <= 5 then 2011 else 2009 + e)
    }
    years.minOption

  /** `config.esFeatures.esVersion.edition`, or nothing if `config` does not have it. */
  private def edition(config: Any): Option[Int] =
    try
      val features = config.getClass.getMethod("esFeatures").invoke(config)
      val version  = features.getClass.getMethod("esVersion").invoke(features)
      Some(version.getClass.getMethod("edition").invoke(version).asInstanceOf[Int])
    catch case _: ReflectiveOperationException | _: ClassCastException => None
