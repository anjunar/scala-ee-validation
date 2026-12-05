package com.anjunar.scalaee.validation.bench

import jakarta.validation.{ConstraintValidator, ConstraintValidatorContext}

import java.nio.charset.StandardCharsets
import java.time.ZoneId
import scala.jdk.CollectionConverters.*
import scala.util.Try

// The class-level validators of anjunar-stack (38b80ce8), copied unchanged apart from the imports: ConstraintChecks,
// ScheduleEventValidator, FormFields, GroupTermsValidator and RequirementDraftValidator.

object ConstraintChecks:
  def field(context: ConstraintValidatorContext, name: String, message: String)(valid: Boolean): Boolean =
    if !valid then
      context.disableDefaultConstraintViolation()
      context.buildConstraintViolationWithTemplate(message).addPropertyNode(name).addConstraintViolation()
    valid

import ConstraintChecks.field

class ScheduleEventValidator extends ConstraintValidator[ValidScheduleEvent, ScheduleEvent]:
  override def isValid(value: ScheduleEvent, context: ConstraintValidatorContext): Boolean =
    if value == null then return true
    val fields = value.fields.asScala.toSeq
    Seq(
      field(context, "timeZone", "{com.anjunar.stack.validation.time-zone}")(
        Try(ZoneId.of(Option(value.timeZone).map(_.trim).getOrElse(""))).isSuccess
      ),
      field(context, "endsAt", "{com.anjunar.stack.validation.event-time-order}")(
        value.endsAt == null || value.startsAt == null || !value.endsAt.isBefore(value.startsAt)
      ),
      field(context, "fields", "{com.anjunar.stack.validation.unique-field-keys}")(
        fields.forall(_ != null) && fields.filter(_ != null).map(_.key).distinct.size == fields.size
      )
    ).forall(identity)

object FormFields:
  final case class Problem(index: Int, property: String, message: String)

  def problems(fields: Seq[FormField], reserved: Set[String], reservedMessage: String): Seq[Problem] = fields.zipWithIndex
    .flatMap { (field, index) =>
      val key = Option(field.key).getOrElse("")
      val keyProblem =
        if field.answered && reserved.contains(key) then Some(Problem(index, "key", reservedMessage))
        else if key.nonEmpty && fields.take(index).exists(_.key == key) then
          Some(Problem(index, "key", "{com.anjunar.stack.validation.form-key-duplicate}"))
        else None
      val choicesProblem =
        Option.when((field.kind == FormField.Choice || field.kind == FormField.MultiChoice) && field.choices.isEmpty)(
          Problem(index, "options", "{com.anjunar.stack.validation.form-choices-required}")
        )
      val conditionProblem =
        if !field.conditional then None
        else
          fields.take(index).find(_.key == field.conditionKey) match
            case Some(source) if source.kind == FormField.YesNo =>
              Option.when(!Set("true", "false").contains(Option(field.conditionValue).getOrElse("")))(
                Problem(index, "conditionValue", "{com.anjunar.stack.validation.form-condition-value}")
              )
            case Some(source) if source.kind == FormField.Choice =>
              Option.when(!source.choices.contains(Option(field.conditionValue).getOrElse("").trim))(
                Problem(index, "conditionValue", "{com.anjunar.stack.validation.form-condition-value}")
              )
            case _ =>
              Some(Problem(index, "conditionKey", "{com.anjunar.stack.validation.form-condition-source}"))
      keyProblem.toSeq ++ choicesProblem ++ conditionProblem
    }

class GroupTermsValidator extends ConstraintValidator[ValidGroupTerms, GroupTerms]:
  override def isValid(value: GroupTerms, context: ConstraintValidatorContext): Boolean =
    value == null || {
      val fieldProblems = FormFields
        .problems(value.fields.asScala.toSeq, GroupField.Reserved, "{com.anjunar.stack.validation.group-key-reserved}")
        .map(problem => ("fields", problem.index, problem.property, problem.message))
      val consents = value.consents.asScala.toSeq
      val consentProblems = consents.zipWithIndex
        .flatMap { (consent, index) =>
          val duplicate =
            Option.when(Option(consent.key).exists(_.nonEmpty) && consents.take(index).exists(_.key == consent.key))(
              ("consents", index, "key", "{com.anjunar.stack.validation.form-key-duplicate}")
            )
          val link =
            Option.when(!GroupConsent.linksAllowed(consent.text))(
              ("consents", index, "text", "{com.anjunar.stack.validation.group-consent-link}")
            )
          duplicate.toSeq ++ link
        }
      val problems     = fieldProblems ++ consentProblems
      val minimumAbove = Option(value.minimum).exists(_.intValue() > value.capacity)
      if problems.nonEmpty || minimumAbove then context.disableDefaultConstraintViolation()
      if minimumAbove then
        context
          .buildConstraintViolationWithTemplate("{com.anjunar.stack.validation.group-minimum-capacity}")
          .addPropertyNode("minimum")
          .addConstraintViolation()
      problems.foreach { (list, index, property, message) =>
        context
          .buildConstraintViolationWithTemplate(message)
          .addPropertyNode(list)
          .addPropertyNode(property)
          .inIterable()
          .atIndex(index)
          .addConstraintViolation()
      }
      problems.isEmpty && !minimumAbove
    }

class RequirementDraftValidator extends ConstraintValidator[ValidRequirementDraft, RequirementDraft]:
  override def isValid(value: RequirementDraft, context: ConstraintValidatorContext): Boolean =
    if value == null then return true
    val lists = RequirementDraft.ListFields
      .map { case (name, _, max, get) =>
        field(context, name, "Entries must be nonempty and remain within their text limit.")(
          Option(get(value)).forall(_.asScala.forall(entry => entry != null && entry.trim.nonEmpty && entry.length <= max))
        )
      }
    val texts =
      RequirementDraft.TextFields.flatMap { case (_, _, get) => Option(get(value)) } ++
        RequirementDraft.ListFields.flatMap { case (_, _, _, get) => Option(get(value)).toSeq.flatMap(_.asScala).filter(_ != null) }
    val bounded =
      field(context, "goal", "All requirement text together must remain within 8000 UTF-8 bytes.")(
        texts.map(_.getBytes(StandardCharsets.UTF_8).length.toLong).sum <= RequirementDraft.TextByteLimit
      )
    val ready =
      field(context, "status", "Review requires a title, goal, desired behavior and a concrete acceptance criterion.")(
        value.status != "READY_FOR_REVIEW" || (
          Seq(value.title, value.goal, value.desiredBehavior).forall(text => text != null && text.trim.nonEmpty) &&
            Option(value.acceptanceCriteria).exists(
              _.asScala.exists(text => text != null && text.trim.length >= 12 && text.trim.split("\\s+").length >= 3)
            )
        )
      )
    val capabilities =
      field(context, "capabilityIds", "Use distinct capability references.")(
        Option(value.capabilityIds).forall(ids => ids.asScala.distinct.size == ids.size())
      )
    val knowledge =
      field(context, "knowledgeReferences", "Use distinct, nonnull document and language references.")(
        Option(value.knowledgeReferences).forall { refs =>
          refs.asScala.forall(_ != null) && refs.asScala.map(ref => (ref.documentId, ref.locale)).distinct.size == refs.size()
        }
      )
    val related =
      field(context, "relatedRequirements", "Use distinct other requirement references.")(
        Option(value.relatedRequirements).forall { ids =>
          ids.asScala.forall(id => id != null && id != value.id) && ids.asScala.distinct.size == ids.size()
        }
      )
    lists.forall(identity) && bounded && ready && capabilities && knowledge && related
