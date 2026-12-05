// The check's time for a module of 100 classes with constraints (17.1, V2): each class with simple, cross-property and
// container element constraints, a pattern and a cascade. The plugin logs the forked JVM's time and the check its own
// (V301). The check runs three times, each in a fresh JVM: a changed JVM option changes the fingerprint.
ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "3.9.0")
ThisBuild / organization := "com.example"

lazy val app = (project in file("."))
  .enablePlugins(ScalaEeValidationPlugin)
  .settings(
    Compile / sourceGenerators += Def.task {
      val out = (Compile / sourceManaged).value / "app" / "Classes.scala"
      val classes = (1 to 100).map { i =>
        f"""final case class C$i%03d(
           |    @NotBlank @Size(max = 40) name: String,
           |    @Min(0) @Max(100) n: Int,
           |    @Email mail: String,
           |    @Pattern(regexp = "[a-z]+[0-9]*") code: String,
           |    @Valid leaf: Option[Leaf],
           |    @Each(Array(new NotBlank(), new Size(max = 10))) tags: List[String],
           |    start: Int,
           |    @GreaterThan("start") end: Int
           |)""".stripMargin
      }
      IO.write(
        out,
        "package app\n\nimport com.anjunar.scalaee.validation.*\nimport com.anjunar.scalaee.validation.constraints.*\n\n" +
          "final case class Leaf(@NotBlank v: String)\n\n" + classes.mkString("\n\n") + "\n"
      )
      Seq(out)
    }.taskValue
  )
