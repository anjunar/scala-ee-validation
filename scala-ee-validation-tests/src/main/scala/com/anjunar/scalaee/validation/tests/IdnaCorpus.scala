package com.anjunar.scalaee.validation.tests

/** Domains for the core's IDNA ToASCII (ARCHITECTURE.md 4.4), which stands in for `java.net.IDN.toASCII` on every
  * platform. The benchmark module writes the JDK's result for each to `idna-jdk.txt`; `V3` compares the core's with it.
  * `@Email` reads only whether the conversion succeeds and how long its result is, so a different spelling of the same
  * success matters less than a success where the JDK fails.
  */
object IdnaCorpus:
  val domains: Vector[String] = Vector(
    // Hibernate's test vectors and their relatives
    "example.com", "EXAMPLE.com", "östereich.at", "Östereich.at", "εχαμπλε.ψομ", "xn--fken-gra.no", "fåken.no",
    "例子.测试", "مثال.إختبار", "उदाहरण.परीक्षा", "✪df.ws", "➡.ws", "⌘.ws", "☺.damowmow.com", "xn--p-8sbkgc5ag7bhce.xn--ba-lmcq",
    // separators, empty labels, lengths
    "", "a..b", "a.b.", "a。b", "a．b", "a｡b", "-a-.com", "a" * 63 + ".com", "a" * 64 + ".com", "ü" * 20 + ".de", "ü" * 60 + ".de",
    "xn--ö.com", "XN--fken-gra.no", "a b.com", "a_b.com", "[127.0.0.1]",
    // nameprep's mapping (RFC 3491, tables B.1 and B.2) and NFKC
    "a­b.com", "a‍b.com", "­.com", "straße.de", "STRASSE.de", "ΣΊΣΥΦΟΣ.gr", "σίσυφος.gr", "ﬀ.com", "ﬁ.com",
    "ｅｘａｍｐｌｅ.com", "Ⅻ.com", "ǅ.com", "İstanbul.tr", "é.com", "é.com",
    // prohibited (tables C), unassigned in Unicode 3.2 (table A.1), bidirectional text (section 6)
    "a\u0080b.com", "a�b.com", "ab.com", "a b.com", "a͸b.com", "😀.com", "aא.com", "א1.com",
    "אב.com", "1אב.com"
  )
