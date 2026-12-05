package com.anjunar.scalaee.validation.bench;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A copy of anjunar-stack's ValidRequirementDraft (38b80ce8), for the oracle of exit criterion X2. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RequirementDraftValidator.class)
public @interface ValidRequirementDraft {
    String message() default "{com.anjunar.stack.validation.invalid-model}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
