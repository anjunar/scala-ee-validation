package com.anjunar.scalaee.validation.tests

import com.anjunar.scalaee.reflection.annotation.reflect
import com.anjunar.scalaee.validation.*
import com.anjunar.scalaee.validation.constraints.*
import com.anjunar.scalaee.validation.spi.{ConstraintContext, ConstraintValidator}

import java.nio.charset.StandardCharsets
import java.time.{LocalDateTime, ZoneId}
import java.util
import scala.annotation.StaticAnnotation
import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters.*
import scala.util.Try

// Copies of three classes of anjunar-stack (38b80ce8) with their property constraints, and their class-level validators
// re-expressed as property and cross-property constraints (ARCHITECTURE.md 16.2, exit criterion X2): ScheduleEvent
// (ScheduleEventValidator), GroupTerms (GroupTermsValidator, FormFields) and RequirementDraft
// (RequirementDraftValidator). Mutable classes with body vars and Java lists, as the entities are; what the class-level
// validators do not read (kind, author, sessions, ...) is left out on both sides of the comparison. The messages are
// anjunar's: catalog keys for ScheduleEvent and GroupTerms, literal English for RequirementDraft.

// ---------------------------------------------------------------------------------------------------------------
// ScheduleEvent

/** anjunar: `Try(ZoneId.of(Option(timeZone).map(_.trim).getOrElse("")))`, so an absent zone is invalid. */
@reflect @Constraint(validatedBy = Array(ZoneIdValidator))
final class ValidZoneId(
    val message: String = "{com.anjunar.stack.validation.time-zone}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object ZoneIdValidator extends ConstraintValidator[ValidZoneId, CharSequence]:
  def isValid(value: CharSequence, constraint: ValidZoneId, context: ConstraintContext): Boolean = zone(value.toString)
  override def isValidAbsent(constraint: ValidZoneId): Boolean = zone("")
  private def zone(id: String): Boolean = Try(ZoneId.of(id.trim)).isSuccess

/** anjunar: no null field, and every key once. */
@reflect @Constraint(validatedBy = Array(UniqueFieldKeysValidator))
final class UniqueFieldKeys(
    val message: String = "{com.anjunar.stack.validation.unique-field-keys}",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object UniqueFieldKeysValidator extends ConstraintValidator[UniqueFieldKeys, util.List[?]]:
  def isValid(value: util.List[?], constraint: UniqueFieldKeys, context: ConstraintContext): Boolean =
    val fields = value.asScala.toVector
    fields.forall(_ != null) && fields.map(_.asInstanceOf[ScheduleField].key).distinct.size == fields.size

class ScheduleField:
  @NotBlank @Size(max = 80) @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$")
  var key: String = uninitialized

class ScheduleEvent:
  @NotBlank @Size(min = 2, max = 160)
  var title: String = uninitialized

  @NotNull
  var startsAt: LocalDateTime = uninitialized

  @GreaterThan("startsAt", orEqual = true, message = "{com.anjunar.stack.validation.event-time-order}")
  var endsAt: LocalDateTime = uninitialized

  @NotBlank @Size(max = 64) @ValidZoneId
  var timeZone: String = "Europe/Berlin"

  @Valid @UniqueFieldKeys
  val fields: util.List[ScheduleField] = new util.ArrayList[ScheduleField]()

// ---------------------------------------------------------------------------------------------------------------
// GroupTerms

object FormField:
  final val KeyPattern  = "^$|^[a-z][a-z0-9]*(-[a-z0-9]+)*$"
  final val LinkPattern = "^https://\\S+$"
  val Choice            = "choice"
  val MultiChoice       = "multi-choice"
  val YesNo             = "yes-no"
  val Heading           = "heading"

  /** `\R`, spelled out. */
  def choices(options: String): Seq[String] =
    Option(options).toSeq.flatMap(_.split("\r\n|[\n\u000B\u000C\r\u0085  ]").toSeq).map(_.trim).filter(_.nonEmpty)

class GroupField:
  @Size(max = 40) @Pattern(regexp = FormField.KeyPattern)
  var key: String = uninitialized

  @NotBlank @Pattern(regexp = "^(text|long-text|phone|choice|multi-choice|yes-no|date|time|heading)$")
  var kind: String = "text"

  var options: String = uninitialized

  @Size(max = 40) @Pattern(regexp = FormField.KeyPattern)
  var conditionKey: String = uninitialized

  @Size(max = 200)
  var conditionValue: String = uninitialized

class GroupConsent:
  @Size(max = 40) @Pattern(regexp = FormField.KeyPattern)
  var key: String = uninitialized

  @Size(max = 2000)
  var text: String = uninitialized

/** anjunar's `FormFields.problems`: each key once and none the booking asks itself, choices for a choice field, and a
  * condition only on an earlier yes/no or choice field with a value that field can have. No dependency: it reads its
  * own list, and reports at `fields[index].property`.
  */
object AnswerableFields extends PropertyRule[GroupTerms, util.List[GroupField]]:
  val Reserved: Set[String] = Set("name", "email")

  def isValid(value: util.List[GroupField], in: Snapshot[GroupTerms], context: ConstraintContext): Boolean =
    val fields   = value.asScala.toVector
    val problems = fields.zipWithIndex.flatMap((field, index) => problemsOf(fields, field, index).map((index, _)))
    problems.foreach { case (index, (property, message)) => context.violation(message).atIndex(index).property(property).add() }
    problems.isEmpty

  private def problemsOf(fields: Vector[GroupField], field: GroupField, index: Int): Seq[(String, String)] =
    val key = Option(field.key).getOrElse("")
    val keyProblem =
      if field.kind != FormField.Heading && Reserved.contains(key) then Some("key" -> "{com.anjunar.stack.validation.group-key-reserved}")
      else if key.nonEmpty && fields.take(index).exists(_.key == key) then Some("key" -> "{com.anjunar.stack.validation.form-key-duplicate}")
      else None
    val choicesProblem = Option.when(
      (field.kind == FormField.Choice || field.kind == FormField.MultiChoice) && FormField.choices(field.options).isEmpty
    )("options" -> "{com.anjunar.stack.validation.form-choices-required}")
    val conditionProblem =
      if !Option(field.conditionKey).exists(_.nonEmpty) then None
      else
        val value = Option(field.conditionValue).getOrElse("")
        fields.take(index).find(_.key == field.conditionKey) match
          case Some(source) if source.kind == FormField.YesNo =>
            Option.when(!Set("true", "false").contains(value))("conditionValue" -> "{com.anjunar.stack.validation.form-condition-value}")
          case Some(source) if source.kind == FormField.Choice =>
            Option.when(!FormField.choices(source.options).contains(value.trim))(
              "conditionValue" -> "{com.anjunar.stack.validation.form-condition-value}"
            )
          case _ => Some("conditionKey" -> "{com.anjunar.stack.validation.form-condition-source}")
    keyProblem.toSeq ++ choicesProblem ++ conditionProblem

/** anjunar: every consent its own key, and links only to a page of the site or to an https address. */
object SafeConsents extends PropertyRule[GroupTerms, util.List[GroupConsent]]:
  private val Link = """\[([^\[\]]+)\]\(([^()\s]+)\)""".r

  private def allowed(target: String): Boolean =
    (target.startsWith("/") && !target.startsWith("//")) || target.matches(FormField.LinkPattern)

  private def linksAllowed(text: String): Boolean =
    Option(text).forall(t => Link.findAllMatchIn(t).forall(m => allowed(m.group(2))))

  def isValid(value: util.List[GroupConsent], in: Snapshot[GroupTerms], context: ConstraintContext): Boolean =
    val consents = value.asScala.toVector
    var ok       = true
    consents.zipWithIndex.foreach { (consent, index) =>
      if Option(consent.key).exists(_.nonEmpty) && consents.take(index).exists(_.key == consent.key) then
        context.violation("{com.anjunar.stack.validation.form-key-duplicate}").atIndex(index).property("key").add()
        ok = false
      if !linksAllowed(consent.text) then
        context.violation("{com.anjunar.stack.validation.group-consent-link}").atIndex(index).property("text").add()
        ok = false
    }
    ok

class GroupTerms:
  @Min(1) @Max(1000)
  var capacity: Int = 10

  /** anjunar: `Option(minimum).exists(_.intValue() > capacity)` is a violation at `minimum`. */
  @Min(1) @Max(1000) @LessThan("capacity", orEqual = true, message = "{com.anjunar.stack.validation.group-minimum-capacity}")
  var minimum: Integer = null

  @Min(0) @Max(60)
  var decisionDays: Integer = null

  @Size(max = 500) @Pattern(regexp = FormField.LinkPattern)
  var meetingUrl: String = uninitialized

  @Valid @Size(max = 30) @Satisfies(AnswerableFields)
  val fields: util.List[GroupField] = new util.ArrayList[GroupField]()

  @Valid @Size(max = 10) @Satisfies(SafeConsents)
  val consents: util.List[GroupConsent] = new util.ArrayList[GroupConsent]()

// ---------------------------------------------------------------------------------------------------------------
// RequirementDraft

/** anjunar: every entry present, not blank, and at most `max` characters long. */
@reflect @Constraint(validatedBy = Array(EntriesValidator))
final class Entries(
    val max: Int,
    val message: String = "Entries must be nonempty and remain within their text limit.",
    val groups: Array[Class[?]] = Array()
) extends StaticAnnotation

object EntriesValidator extends ConstraintValidator[Entries, util.List[?]]:
  def isValid(value: util.List[?], constraint: Entries, context: ConstraintContext): Boolean =
    value.asScala.forall {
      case s: String => s.trim.nonEmpty && s.length <= constraint.max
      case _         => false
    }

/** anjunar: all text of the draft together at most 8000 UTF-8 bytes; 14 dependencies, and checked also without a goal. */
object TextWithinLimit extends PropertyRule[RequirementDraft, String]:
  val Limit = 8000L

  private val texts = Vector(
    dependency(_.title),
    dependency(_.audience),
    dependency(_.currentBehavior),
    dependency(_.desiredBehavior),
    dependency(_.locale),
    dependency(_.status),
    dependency(_.classification)
  )
  private val lists = Vector(
    dependency(_.scenarios),
    dependency(_.acceptanceCriteria),
    dependency(_.nonGoals),
    dependency(_.dependencies),
    dependency(_.assumptions),
    dependency(_.openQuestions),
    dependency(_.capabilityIds)
  )

  def isValid(goal: String, in: Snapshot[RequirementDraft], context: ConstraintContext): Boolean = bytes(Some(goal), in) <= Limit
  override def isValidAbsent(in: Snapshot[RequirementDraft], context: ConstraintContext): Boolean = bytes(None, in) <= Limit

  private def bytes(goal: Option[String], in: Snapshot[RequirementDraft]): Long =
    val all = goal.toVector ++ texts.flatMap(d => Option(in(d))) ++
      lists.flatMap(d => Option(in(d)).toVector.flatMap(_.asScala).filter(_ != null))
    all.map(_.getBytes(StandardCharsets.UTF_8).length.toLong).sum

/** anjunar: review needs a title, a goal, a desired behaviour and a concrete acceptance criterion. */
object ReadyForReview extends PropertyRule[RequirementDraft, String]:
  private val title    = dependency(_.title)
  private val goal     = dependency(_.goal)
  private val desired  = dependency(_.desiredBehavior)
  private val criteria = dependency(_.acceptanceCriteria)

  def isValid(status: String, in: Snapshot[RequirementDraft], context: ConstraintContext): Boolean =
    status != "READY_FOR_REVIEW" || (
      Seq(in(title), in(goal), in(desired)).forall(t => t != null && t.trim.nonEmpty) &&
        Option(in(criteria)).exists(_.asScala.exists(t => t != null && t.trim.length >= 12 && t.trim.split("\\s+").length >= 3))
    )

object DistinctCapabilities extends PropertyRule[RequirementDraft, util.List[String]]:
  def isValid(ids: util.List[String], in: Snapshot[RequirementDraft], context: ConstraintContext): Boolean =
    ids.asScala.distinct.size == ids.size()

object DistinctKnowledge extends PropertyRule[RequirementDraft, util.List[RequirementKnowledgeEvidence]]:
  def isValid(refs: util.List[RequirementKnowledgeEvidence], in: Snapshot[RequirementDraft], context: ConstraintContext): Boolean =
    refs.asScala.forall(_ != null) && refs.asScala.map(r => (r.documentId, r.locale)).distinct.size == refs.size()

object DistinctRelated extends PropertyRule[RequirementDraft, util.List[util.UUID]]:
  private val id = dependency(_.id)

  def isValid(ids: util.List[util.UUID], in: Snapshot[RequirementDraft], context: ConstraintContext): Boolean =
    val own = in(id)
    ids.asScala.forall(r => r != null && r != own) && ids.asScala.distinct.size == ids.size()

class RequirementKnowledgeEvidence:
  @NotBlank @Size(max = 80)
  var documentId: String = ""

  @NotBlank @Size(max = 64)
  var documentVersion: String = ""

  @NotBlank @Pattern(regexp = "[a-f0-9]{64}") @Size(max = 64)
  var contentHash: String = ""

  @NotBlank @Pattern(regexp = "[a-z]{2}") @Size(max = 2)
  var locale: String = ""

class RequirementDraft:
  var id: util.UUID = uninitialized

  @NotNull @Size(max = 200)
  var title: String = ""

  @NotNull @Size(max = 4000) @Satisfies(TextWithinLimit, message = "All requirement text together must remain within 8000 UTF-8 bytes.")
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
  @Satisfies(ReadyForReview, message = "Review requires a title, goal, desired behavior and a concrete acceptance criterion.")
  var status: String = "DRAFT"

  @NotBlank @Pattern(regexp = "EXISTING_CAPABILITY|ENABLE_MODULE|CUSTOM_DEVELOPMENT|UNKNOWN")
  var classification: String = "UNKNOWN"

  @NotNull @Size(max = 20) @Entries(max = 1000)
  var scenarios: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20) @Entries(max = 1000)
  var acceptanceCriteria: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20) @Entries(max = 1000)
  var nonGoals: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20) @Entries(max = 1000)
  var dependencies: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20) @Entries(max = 1000)
  var assumptions: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 20) @Entries(max = 1000)
  var openQuestions: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 10) @Entries(max = 64) @Satisfies(DistinctCapabilities, message = "Use distinct capability references.")
  var capabilityIds: util.List[String] = new util.ArrayList[String]()

  @NotNull @Size(max = 8) @Valid
  @Satisfies(DistinctKnowledge, message = "Use distinct, nonnull document and language references.")
  var knowledgeReferences: util.List[RequirementKnowledgeEvidence] = new util.ArrayList[RequirementKnowledgeEvidence]()

  @NotNull @Size(max = 10) @Satisfies(DistinctRelated, message = "Use distinct other requirement references.")
  var relatedRequirements: util.List[util.UUID] = new util.ArrayList[util.UUID]()

// ---------------------------------------------------------------------------------------------------------------
// From the shared fixture data

object Anjunar:
  private def javaList[A](xs: List[A]): util.List[A] =
    if xs == null then null
    else
      val l = new util.ArrayList[A]()
      xs.foreach(l.add)
      l

  private def time(s: String): LocalDateTime = if s == null then null else LocalDateTime.parse(s)

  def event(d: Data.Event): ScheduleEvent =
    val e = new ScheduleEvent
    e.title = d.title
    e.startsAt = time(d.startsAt)
    e.endsAt = time(d.endsAt)
    e.timeZone = d.timeZone
    d.fieldKeys.foreach { k =>
      val f = new ScheduleField
      f.key = k
      e.fields.add(f)
    }
    e

  def terms(d: Data.Terms): GroupTerms =
    val t = new GroupTerms
    t.capacity = d.capacity
    t.minimum = d.minimum
    t.decisionDays = d.decisionDays
    t.meetingUrl = d.meetingUrl
    d.fields.foreach { x =>
      val f = new GroupField
      f.key = x.key
      f.kind = x.kind
      f.options = x.options
      f.conditionKey = x.conditionKey
      f.conditionValue = x.conditionValue
      t.fields.add(f)
    }
    d.consents.foreach { x =>
      val c = new GroupConsent
      c.key = x.key
      c.text = x.text
      t.consents.add(c)
    }
    t

  def draft(d: Data.Draft): RequirementDraft =
    val r = new RequirementDraft
    r.id = util.UUID.fromString(Data.DraftId)
    r.title = d.title
    r.goal = d.goal
    r.audience = d.audience
    r.currentBehavior = d.currentBehavior
    r.desiredBehavior = d.desiredBehavior
    r.locale = d.locale
    r.status = d.status
    r.classification = d.classification
    r.scenarios = javaList(d.scenarios)
    r.acceptanceCriteria = javaList(d.acceptanceCriteria)
    r.nonGoals = javaList(d.nonGoals)
    r.dependencies = javaList(d.dependencies)
    r.assumptions = javaList(d.assumptions)
    r.openQuestions = javaList(d.openQuestions)
    r.capabilityIds = javaList(d.capabilityIds)
    r.knowledgeReferences = javaList(
      if d.knowledge == null then null
      else
        d.knowledge.map { k =>
          if k == null then null
          else
            val e = new RequirementKnowledgeEvidence
            e.documentId = k.documentId
            e.documentVersion = k.documentVersion
            e.contentHash = k.contentHash
            e.locale = k.locale
            e
        }
    )
    r.relatedRequirements = javaList(if d.related == null then null else d.related.map(s => if s == null then null else util.UUID.fromString(s)))
    r

  /** Every fixture of X2, validated: `<fixture> <path> <message key>`, sorted. */
  def lines(v: Validator): Vector[String] =
    val results =
      Data.events.map(d => d.name -> v.validate(event(d))) ++
        Data.terms.map(d => d.name -> v.validate(terms(d))) ++
        Data.drafts.map(d => d.name -> v.validate(draft(d)))
    results.flatMap((name, vs) => vs.all.map(x => s"$name ${x.path.render} ${Data.key(x.messageTemplate)}")).toVector.sorted

  /** The same fixtures with their interpolated messages. */
  def messages(v: Validator): Vector[String] =
    val results =
      Data.events.map(d => d.name -> v.validate(event(d))) ++
        Data.terms.map(d => d.name -> v.validate(terms(d))) ++
        Data.drafts.map(d => d.name -> v.validate(draft(d)))
    results.flatMap((name, vs) => vs.all.map(x => s"$name ${x.path.render}: ${x.message}")).toVector.sorted
