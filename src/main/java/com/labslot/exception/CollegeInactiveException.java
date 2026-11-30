package com.labslot.exception;

/**
 * A college account tried to use the app while its college isn't ACTIVE, for example after the main
 * admin suspended it mid-session (R12). GlobalExceptionHandler shows the "college not active" page.
 */
public class CollegeInactiveException extends RuleException {

    public CollegeInactiveException(String collegeName) {
        super(collegeName + " isn't active right now, so its pages are closed. Contact the main admin.");
    }
}
