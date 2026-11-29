package com.labslot.dto.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EndAfterStartValidator implements ConstraintValidator<EndAfterStart, HasTimeRange> {

    @Override
    public boolean isValid(HasTimeRange form, ConstraintValidatorContext context) {
        if (form == null || form.getStartTime() == null || form.getEndTime() == null) {
            return true; // @NotNull on each field reports missing times
        }
        if (form.getEndTime().isAfter(form.getStartTime())) {
            return true;
        }
        // Attach the error to the endTime field, so the page shows it under that input.
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("endTime")
                .addConstraintViolation();
        return false;
    }
}
