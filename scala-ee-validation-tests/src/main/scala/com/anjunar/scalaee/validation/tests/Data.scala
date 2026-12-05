package com.anjunar.scalaee.validation.tests

/** The fixtures of exit criterion X2 (ARCHITECTURE.md 16.3), independent of any model: the suite turns them into the
  * re-expressed classes (property and cross-property constraints), the oracle into copies of anjunar's classes with
  * their original class-level validators under Hibernate Validator. Together they pass and fail every check of the
  * three class-level validators of `ScheduleEvent`, `GroupTerms` and `RequirementDraft` (anjunar-stack `38b80ce8`).
  * Compiled into both modules; `null` stands for an absent value.
  */
object Data:

  // ---------------------------------------------------------------------------------------------------------------
  // ScheduleEvent: time zone, order of start and end, unique field keys

  final case class Event(
      name: String,
      title: String = "Gig im Club",
      startsAt: String = "2027-01-10T20:00",
      endsAt: String = "2027-01-10T23:00",
      timeZone: String = "Europe/Berlin",
      fieldKeys: List[String] = List("door", "price")
  )

  val events: List[Event] = List(
    Event("se-valid"),
    Event("se-same-time", endsAt = "2027-01-10T20:00"),
    Event("se-no-end", endsAt = null),
    Event("se-order", endsAt = "2027-01-10T19:00"),
    Event("se-zone", timeZone = "Mars/Olympus"),
    Event("se-zone-blank", timeZone = " "),
    Event("se-zone-null", timeZone = null),
    Event("se-keys", fieldKeys = List("door", "door")),
    Event("se-keys-null", fieldKeys = List("door", null)),
    Event("se-start-null", startsAt = null, endsAt = "2027-01-10T19:00"),
    Event("se-field-key", fieldKeys = List("Bad Key")),
    Event("se-title", title = "x"),
    Event("se-all", title = "", endsAt = "2027-01-09T20:00", timeZone = "Nowhere", fieldKeys = List("a", "a", "B"))
  )

  // ---------------------------------------------------------------------------------------------------------------
  // GroupTerms: minimum against capacity, answerable fields, distinct and safely linked consents

  final case class Field(
      key: String,
      kind: String = "text",
      options: String = null,
      conditionKey: String = null,
      conditionValue: String = null
  )

  final case class Consent(key: String, text: String)

  final case class Terms(
      name: String,
      capacity: Int = 10,
      minimum: Integer = 3,
      decisionDays: Integer = 5,
      meetingUrl: String = "https://meet.example.org/abc",
      fields: List[Field] = List(
        Field("diet"),
        Field("tshirt", "choice", "S\nM\nL"),
        Field("veggie", "yes-no"),
        Field("why", "long-text", null, "veggie", "true")
      ),
      consents: List[Consent] = List(Consent("terms", "Ich akzeptiere die [Teilnahmebedingungen](/teilnahmebedingungen)."))
  )

  val terms: List[Terms] = List(
    Terms("gt-valid"),
    Terms("gt-no-minimum", minimum = null),
    Terms("gt-minimum-equal", capacity = 6, minimum = 6),
    Terms("gt-minimum", capacity = 5, minimum = 6),
    Terms("gt-minimum-invalid", minimum = 0),
    Terms("gt-capacity-invalid", capacity = 0, minimum = 5),
    Terms("gt-reserved", fields = List(Field("email"))),
    Terms("gt-heading-reserved", fields = List(Field("name", "heading"))),
    Terms("gt-field-duplicate", fields = List(Field("diet"), Field("diet"))),
    Terms("gt-choices", fields = List(Field("tshirt", "choice", " \n "))),
    Terms("gt-condition-value", fields = List(Field("veggie", "yes-no"), Field("why", "text", null, "veggie", "maybe"))),
    Terms("gt-condition-choice", fields = List(Field("tshirt", "choice", "S\nM"), Field("why", "text", null, "tshirt", "XL"))),
    Terms("gt-condition-source", fields = List(Field("why", "text", null, "nothing", "true"))),
    Terms("gt-condition-later", fields = List(Field("why", "text", null, "veggie", "true"), Field("veggie", "yes-no"))),
    Terms("gt-consent-duplicate", consents = List(Consent("terms", "a"), Consent("terms", "b"))),
    Terms("gt-consent-link", consents = List(Consent("terms", "Siehe [hier](http://example.org) und [dort](//evil.example)."))),
    Terms("gt-consent-https", consents = List(Consent("terms", "Siehe [hier](https://example.org/agb)."))),
    Terms("gt-key-pattern", fields = List(Field("Bad Key"))),
    Terms("gt-url", meetingUrl = "http://meet.example.org"),
    Terms(
      "gt-many",
      capacity = 4,
      minimum = 9,
      fields = List(Field("name"), Field("x", "choice", ""), Field("x"), Field("y", "text", null, "x", "z")),
      consents = List(Consent("k", "[a](ftp://x)"), Consent("k", "ok"))
    )
  )

  // ---------------------------------------------------------------------------------------------------------------
  // RequirementDraft: list entries, the text budget, readiness for review, distinct references

  final case class Evidence(documentId: String, documentVersion: String = "v1", contentHash: String = "a" * 64, locale: String = "de")

  val DraftId: String = "7d444840-9dc0-11d1-b245-5ffdce74fad2"
  val OtherId: String = "6ba7b810-9dad-11d1-80b4-00c04fd430c8"

  final case class Draft(
      name: String,
      title: String = "Monatsexport",
      goal: String = "Alle Buchungen eines Monats als Tabelle exportieren.",
      audience: String = "",
      currentBehavior: String = "",
      desiredBehavior: String = "Ein Knopf exportiert den Monat.",
      locale: String = "de",
      status: String = "DRAFT",
      classification: String = "UNKNOWN",
      scenarios: List[String] = List("Monatsabschluss"),
      acceptanceCriteria: List[String] = List("Der Export enthält jede Buchung des Monats"),
      nonGoals: List[String] = Nil,
      dependencies: List[String] = Nil,
      assumptions: List[String] = Nil,
      openQuestions: List[String] = Nil,
      capabilityIds: List[String] = List("bookings"),
      knowledge: List[Evidence] = List(Evidence("doc-1")),
      related: List[String] = List(OtherId)
  )

  val drafts: List[Draft] = List(
    Draft("rd-valid"),
    Draft("rd-ready-ok", status = "READY_FOR_REVIEW"),
    Draft("rd-ready-missing", status = "READY_FOR_REVIEW", acceptanceCriteria = Nil),
    Draft("rd-ready-short", status = "READY_FOR_REVIEW", acceptanceCriteria = List("zu kurz")),
    Draft("rd-ready-blank-title", status = "READY_FOR_REVIEW", title = " "),
    Draft("rd-ready-null-goal", status = "READY_FOR_REVIEW", goal = null),
    Draft("rd-bytes", title = "z" * 100, goal = "x" * 4000, desiredBehavior = "y" * 4000),
    Draft("rd-bytes-umlaut", goal = "ä" * 4000, desiredBehavior = "y"),
    Draft("rd-bytes-lists", goal = "g" * 3000, scenarios = List.fill(6)("s" * 900)),
    Draft("rd-entries", scenarios = List("", "ok")),
    Draft("rd-entries-null", nonGoals = List(null)),
    Draft("rd-entries-long", openQuestions = List("q" * 1001)),
    Draft("rd-entries-criteria", acceptanceCriteria = List(" ")),
    Draft("rd-entries-dependencies", dependencies = List("d" * 1001)),
    Draft("rd-entries-assumptions", assumptions = List("ok", null)),
    Draft("rd-entries-at-limit", scenarios = List("s" * 1000), capabilityIds = List("c" * 64)),
    Draft("rd-capabilities", capabilityIds = List("cap-a", "cap-a")),
    Draft("rd-capability-long", capabilityIds = List("c" * 65)),
    Draft("rd-knowledge", knowledge = List(Evidence("doc-1"), Evidence("doc-1", "v2"))),
    Draft("rd-knowledge-null", knowledge = List(Evidence("doc-1"), null)),
    Draft("rd-knowledge-hash", knowledge = List(Evidence("doc-1", contentHash = "xyz"))),
    Draft("rd-related-self", related = List(DraftId)),
    Draft("rd-related-duplicate", related = List(OtherId, OtherId)),
    Draft("rd-related-null", related = List(null)),
    Draft("rd-status", status = "WEIRD"),
    Draft("rd-goal-null", goal = null),
    Draft("rd-locale", locale = "deu"),
    Draft("rd-lists-null", scenarios = null, capabilityIds = null, knowledge = null, related = null)
  )

  /** The normalised message key of a template: a built-in's constraint name, otherwise the template itself. */
  def key(template: String): String =
    val jakarta = "{jakarta.validation.constraints."
    val ours    = "{scalaee.validation."
    if template.startsWith(jakarta) then "@" + template.stripPrefix(jakarta).stripSuffix(".message}")
    else if template.startsWith(ours) then "@" + template.stripPrefix(ours).stripSuffix(".message}")
    else template
