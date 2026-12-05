package com.anjunar.scalaee.validation.bench

import jakarta.validation.Valid
import jakarta.validation.constraints.{Max, Min, NotBlank, NotNull, Pattern, Size}

import java.time.LocalDateTime
import java.util
import scala.compiletime.uninitialized

// Copies of three classes of anjunar-stack (38b80ce8) as Hibernate Validator sees them in anjunar: the property
// constraints and the class-level constraint with its original validator (Validators.scala). The same properties as
// the suite's re-expressed copies (com.anjunar.scalaee.validation.tests.Anjunar); what the class-level validators do not read is left out.

@ValidScheduleEvent
class ScheduleEvent:
  @NotBlank @Size(min = 2, max = 160)
  var title: String = uninitialized

  @NotNull
  var startsAt: LocalDateTime = uninitialized

  var endsAt: LocalDateTime = uninitialized

  @NotBlank @Size(max = 64)
  var timeZone: String = "Europe/Berlin"

  @Valid
  val fields: util.List[ScheduleField] = new util.ArrayList[ScheduleField]()

class ScheduleField:
  @NotBlank @Size(max = 80) @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$")
  var key: String = uninitialized

/** anjunar's `FormField`, as far as `FormFields.problems` reads it. */
trait FormField:
  def key: String
  def kind: String
  def options: String
  def conditionKey: String
  def conditionValue: String
  def choices: Seq[String]  = FormField.choices(options)
  def conditional: Boolean  = Option(conditionKey).exists(_.nonEmpty)
  def answered: Boolean     = kind != FormField.Heading

object FormField:
  val Choice      = "choice"
  val MultiChoice = "multi-choice"
  val YesNo       = "yes-no"
  val Heading     = "heading"
  final val KeyPattern = "^$|^[a-z][a-z0-9]*(-[a-z0-9]+)*$"

  def choices(options: String): Seq[String] =
    Option(options).toSeq.flatMap(_.split("\\R").toSeq).map(_.trim).filter(_.nonEmpty)

@ValidGroupTerms
class GroupTerms:
  @Min(1) @Max(1000)
  var capacity: Int = 10

  @Min(1) @Max(1000)
  var minimum: Integer = null

  @Min(0) @Max(60)
  var decisionDays: Integer = null

  @Size(max = 500) @Pattern(regexp = GroupTerms.LinkPattern)
  var meetingUrl: String = uninitialized

  @Valid @Size(max = 30)
  val fields: util.List[GroupField] = new util.ArrayList[GroupField]()

  @Valid @Size(max = 10)
  val consents: util.List[GroupConsent] = new util.ArrayList[GroupConsent]()

object GroupTerms:
  final val LinkPattern = "^https://\\S+$"

class GroupField extends FormField:
  @Size(max = 40) @Pattern(regexp = FormField.KeyPattern)
  var key: String = uninitialized

  @NotBlank @Pattern(regexp = "^(text|long-text|phone|choice|multi-choice|yes-no|date|time|heading)$")
  var kind: String = "text"

  var options: String = uninitialized

  @Size(max = 40) @Pattern(regexp = FormField.KeyPattern)
  var conditionKey: String = uninitialized

  @Size(max = 200)
  var conditionValue: String = uninitialized

object GroupField:
  val Reserved: Set[String] = Set("name", "email")

class GroupConsent:
  @Size(max = 40) @Pattern(regexp = FormField.KeyPattern)
  var key: String = uninitialized

  @Size(max = 2000)
  var text: String = uninitialized

object GroupConsent:
  private val Link = """\[([^\[\]]+)\]\(([^()\s]+)\)""".r

  def allowedTarget(target: String): Boolean =
    (target.startsWith("/") && !target.startsWith("//")) || target.matches(GroupTerms.LinkPattern)

  def linksAllowed(text: String): Boolean =
    Option(text).forall(value => Link.findAllMatchIn(value).forall(link => allowedTarget(link.group(2))))

class RequirementKnowledgeEvidence:
  @NotBlank @Size(max = 80)
  var documentId: String = ""

  @NotBlank @Size(max = 64)
  var documentVersion: String = ""

  @NotBlank @Pattern(regexp = "[a-f0-9]{64}") @Size(max = 64)
  var contentHash: String = ""

  @NotBlank @Pattern(regexp = "[a-z]{2}") @Size(max = 2)
  var locale: String = ""

@ValidRequirementDraft
class RequirementDraft:
  var id: util.UUID = uninitialized

  @NotNull @Size(max = 200)
  var title: String = ""

  @NotNull @Size(max = 4000)
  var goal: String = ""

  @NotNull @Size(max = 2000)
  var audience: String = ""

  @NotNull @Size(max = 4000)
  var currentBehavior: String = ""

  @NotNull @Size(max = 4000)
  var desiredBehavior: String = ""

  @NotBlank @Pattern(regexp = "[a-z]{2}")
  var locale: String = ""

  @NotBlank @Pattern(regexp = "DRAFT|READY_FOR_REVIEW")
  var status: String = "DRAFT"

  @NotBlank @Pattern(regexp = "EXISTING_CAPABILITY|ENABLE_MODULE|CUSTOM_DEVELOPMENT|UNKNOWN")
  var classification: String = "UNKNOWN"

  @NotNull @Size(max = 20)
  var scenarios: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20)
  var acceptanceCriteria: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20)
  var nonGoals: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20)
  var dependencies: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20)
  var assumptions: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20)
  var openQuestions: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 10)
  var capabilityIds: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 8) @Valid
  var knowledgeReferences: util.List[RequirementKnowledgeEvidence] = new util.ArrayList[RequirementKnowledgeEvidence]()

  @NotNull @Size(max = 10)
  var relatedRequirements: util.List[util.UUID] = new util.ArrayList[util.UUID]()

object RequirementDraft:
  val TextByteLimit = 8000

  val TextFields: Seq[(String, Int, RequirementDraft => String)] = Seq(
    ("title", 200, _.title),
    ("goal", 4000, _.goal),
    ("audience", 2000, _.audience),
    ("currentBehavior", 4000, _.currentBehavior),
    ("desiredBehavior", 4000, _.desiredBehavior),
    ("locale", 2, _.locale),
    ("status", 20, _.status),
    ("classification", 24, _.classification)
  )

  val ListFields: Seq[(String, Int, Int, RequirementDraft => util.List[String])] = Seq(
    ("scenarios", 20, 1000, _.scenarios),
    ("acceptanceCriteria", 20, 1000, _.acceptanceCriteria),
    ("nonGoals", 20, 1000, _.nonGoals),
    ("dependencies", 20, 1000, _.dependencies),
    ("assumptions", 20, 1000, _.assumptions),
    ("openQuestions", 20, 1000, _.openQuestions),
    ("capabilityIds", 10, 64, _.capabilityIds)
  )
