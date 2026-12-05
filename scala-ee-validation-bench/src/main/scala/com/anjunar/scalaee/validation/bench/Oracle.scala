package com.anjunar.scalaee.validation.bench

import com.anjunar.scalaee.validation.tests.Data
import jakarta.validation.constraints.{Email, Min, NotBlank, Pattern, Size}
import jakarta.validation.{ConstraintValidator, ConstraintValidatorContext, Valid, Validation, Validator}
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator

import java.time.LocalDateTime
import java.util
import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters.*

/** The oracle of exit criterion X2: Hibernate Validator 9.1 over the copies of anjunar's classes with their original
  * class-level validators. Prints `x2 <fixture> <path> <message key>`, sorted, in the suite's format.
  */
object Oracle:

  /** Hibernate as anjunar would configure it for this comparison: message templates only, so no EL is needed. */
  def validator(): Validator =
    Validation.byDefaultProvider().configure().messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory().getValidator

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

  def lines(v: Validator): Vector[String] =
    val results: Seq[(String, util.Set[? <: jakarta.validation.ConstraintViolation[?]])] =
      Data.events.map(d => d.name -> v.validate(event(d))) ++
        Data.terms.map(d => d.name -> v.validate(terms(d))) ++
        Data.drafts.map(d => d.name -> v.validate(draft(d)))
    results.flatMap((name, vs) => vs.asScala.map(x => s"$name ${x.getPropertyPath} ${Data.key(x.getMessageTemplate)}")).toVector.sorted

  def main(args: Array[String]): Unit =
    lines(validator()).foreach(l => println(s"x2 $l"))

// ---------------------------------------------------------------------------------------------------------------
// The benchmark's Hibernate model (X5): the suite's bench booking, with its two cross-property constraints as one
// class-level constraint that reports at `end`, as anjunar writes them.

class HSeason:
  var name: String = uninitialized
  var end: Int     = 0

class HAddress:
  @NotBlank var street: String = uninitialized
  @Size(min = 5, max = 5) var zip: String = uninitialized

@ValidBookingDates
class HBooking:
  @NotBlank var name: String = uninitialized
  @NotBlank @Size(min = 3, max = 8) @Pattern(regexp = "[a-z0-9_]*") var login: String = uninitialized
  @Email var email: String = uninitialized
  @Min(0) var start: Int = 0
  var end: Int = 0
  var season: HSeason = uninitialized
  @Valid var addresses: util.List[HAddress] = new util.ArrayList[HAddress]()

class BookingDatesValidator extends ConstraintValidator[ValidBookingDates, HBooking]:
  override def isValid(value: HBooking, context: ConstraintValidatorContext): Boolean =
    if value == null then return true
    val after  = ConstraintChecks.field(context, "end", "{app.booking.end-after-start}")(value.end > value.start)
    val within = ConstraintChecks.field(context, "end", "{app.booking.end-in-season}")(value.season == null || value.end <= value.season.end)
    after && within
