package com.labslot.exception;

/**
 * A business rule failed because of one form field, for example "seats" being more than the lab holds.
 * Controllers show the message under that field: {@code result.rejectValue(e.getField(), "rule", e.getMessage())}.
 */
public class FieldRuleException extends RuntimeException {

    private final String field;

    public FieldRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
