package com.anjunar.scalaee.validation.bench;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The class-level rule of the benchmark's Hibernate model: end after start and within the season. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = BookingDatesValidator.class)
public @interface ValidBookingDates {
    String message() default "{app.booking.dates}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
