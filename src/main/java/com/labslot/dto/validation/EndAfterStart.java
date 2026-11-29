package com.labslot.dto.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Put on a form class that has getStartTime() and getEndTime() (via {@link HasTimeRange}).
 * The error is shown under the end time field (rule R8).
 */
@Documented
@Constraint(validatedBy = EndAfterStartValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface EndAfterStart {

    String message() default "End time must be after start time.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
