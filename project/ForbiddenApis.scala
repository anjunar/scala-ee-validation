import sbt.*

import java.io.{ByteArrayInputStream, DataInputStream}

/** The forbidden-API scan of ARCHITECTURE.md 17.2. It looks for the names in code, not in words about code: in a source
  * file after its comments and string literals are removed, and in a class file among the names its constant pool
  * refers to, not in its string constants. Reflection's generated type graph, for instance, is a string constant that
  * names `java/lang/reflect/Type` as a supertype of `Class`; that is data, not a use.
  */
object ForbiddenApis:

  val names: Seq[String] = Seq(
    "java.lang.reflect",
    "java.util.ResourceBundle",
    "java.util.Locale",
    "java.text",
    "java.time",
    "com.anjunar.scalaee.property",
    "com.anjunar.scalaee.cdi"
  )

  /** `source` with its comments (nested, as in Scala) and string and character literals replaced by spaces, newlines
    * kept, so that line numbers stay right.
    */
  def code(source: String): String =
    val b = new StringBuilder(source.length)
    val n = source.length
    var i = 0
    def blank(from: Int, until: Int): Unit =
      var j = from
      while j < until do
        b += (if source.charAt(j) == '\n' then '\n' else ' ')
        j += 1
    while i < n do
      if source.startsWith("//", i) then
        val end = source.indexOf('\n', i) match
          case -1 => n
          case e  => e
        blank(i, end)
        i = end
      else if source.startsWith("/*", i) then
        var depth = 1
        var j     = i + 2
        while j < n && depth > 0 do
          if source.startsWith("/*", j) then
            depth += 1
            j += 2
          else if source.startsWith("*/", j) then
            depth -= 1
            j += 2
          else j += 1
        blank(i, j)
        i = j
      else if source.startsWith("\"\"\"", i) then
        val end = source.indexOf("\"\"\"", i + 3) match
          case -1 => n
          case e  =>
            var k = e + 3
            while k < n && source.charAt(k) == '"' do k += 1
            k
        blank(i, end)
        i = end
      else if source.charAt(i) == '"' then
        var j = i + 1
        while j < n && source.charAt(j) != '"' && source.charAt(j) != '\n' do
          j += (if source.charAt(j) == '\\' then 2 else 1)
        blank(i, math.min(j + 1, n))
        i = j + 1
      else if source.charAt(i) == '\'' && i + 2 < n && (source.charAt(i + 2) == '\'' || source.charAt(i + 1) == '\\') then
        val end = source.indexOf('\'', if source.charAt(i + 1) == '\\' then i + 3 else i + 2) + 1
        blank(i, end)
        i = end
      else
        b += source.charAt(i)
        i += 1
    b.result()

  /** The `Utf8` entries of a class file's constant pool, except those only a `String` constant refers to. */
  def referencedNames(bytes: Array[Byte]): Seq[String] =
    val in = new DataInputStream(new ByteArrayInputStream(bytes))
    require(in.readInt() == 0xcafebabe, "not a class file")
    in.readUnsignedShort()
    in.readUnsignedShort()
    val count   = in.readUnsignedShort()
    val utf8    = scala.collection.mutable.Map.empty[Int, String]
    val strings = scala.collection.mutable.Set.empty[Int]
    var i       = 1
    while i < count do
      in.readUnsignedByte() match
        case 1                       => utf8(i) = in.readUTF()
        case 8                       => strings += in.readUnsignedShort()
        case 7 | 16 | 19 | 20        => in.readUnsignedShort()
        case 3 | 4                   => in.readInt()
        case 5 | 6                   => in.readLong(); i += 1
        case 9 | 10 | 11 | 12 | 17 | 18 => in.readInt()
        case 15                      => in.readUnsignedByte(); in.readUnsignedShort()
        case tag                     => sys.error(s"constant pool tag $tag")
      i += 1
    utf8.iterator.collect { case (idx, s) if !strings(idx) => s }.toSeq

  /** The hits in `sources` and `classFiles`, as `path:line: name` and `path: name`, relative to `base`. */
  def scan(base: File, sources: Seq[File], classFiles: Seq[File]): Seq[String] =
    def rel(f: File) = base.toPath.relativize(f.toPath).toString
    val sourceHits = for
      f           <- sources
      (line, idx) <- code(IO.read(f)).linesIterator.zipWithIndex.toSeq
      name        <- names
      if allowed(line, '.').contains(name)
    yield s"${rel(f)}:${idx + 1}: $name"
    val classHits = for
      f    <- classFiles
      refs  = referencedNames(IO.readBytes(f))
      name <- names.map(_.replace('.', '/'))
      if refs.exists(r => allowed(r, '/').contains(name))
    yield s"${rel(f)}: $name"
    sourceHits ++ classHits

  /** The package of a forbidden name that the core may use: Scala EE Property's path artifact, which needs Reflection's
    * api only (Q-V21, decided 2026-12-08; ARCHITECTURE.md 17.2).
    */
  val exempt: Seq[String] = Seq("com.anjunar.scalaee.property.path")

  /** `text` without the exempt packages: a name followed by a character that cannot continue an identifier. */
  private def allowed(text: String, separator: Char): String =
    exempt.foldLeft(text) { (t, p) =>
      val pkg = java.util.regex.Pattern.quote(p.replace('.', separator))
      t.replaceAll(pkg + "(?![\\p{L}\\p{N}_$])", "")
    }
