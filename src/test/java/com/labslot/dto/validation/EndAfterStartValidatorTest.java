package com.labslot.dto.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.labslot.dto.SlotForm;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class EndAfterStartValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static SlotForm form(String start, String end) {
        SlotForm form = new SlotForm();
        form.setLabId(1L);
        form.setDate(LocalDate.of(2030, 1, 10));
        form.setStartTime(LocalTime.parse(start));
        form.setEndTime(LocalTime.parse(end));
        form.setSeats(10);
        return form;
    }

    @Test
    void endAfterStartIsValid() {
        assertThat(validator.validate(form("10:00", "12:00"))).isEmpty();
    }

    @Test
    void endBeforeOrEqualToStartIsReportedOnEndTime() {
        for (SlotForm bad : new SlotForm[] { form("14:00", "12:00"), form("10:00", "10:00") }) {
            Set<ConstraintViolation<SlotForm>> violations = validator.validate(bad);

            assertThat(violations).hasSize(1);
            ConstraintViolation<SlotForm> v = violations.iterator().next();
            assertThat(v.getPropertyPath().toString()).isEqualTo("endTime");
            assertThat(v.getMessage()).isEqualTo("End time must be after start time.");
        }
    }

    @Test
    void missingTimesAreLeftToNotNull() {
        SlotForm form = form("10:00", "12:00");
        form.setEndTime(null);

        assertThat(validator.validate(form))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly("endTime");
    }
}
