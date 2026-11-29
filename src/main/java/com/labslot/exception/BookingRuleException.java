package com.labslot.exception;

/**
 * A business rule said "no". The message is written for the user and is shown on the page as-is.
 */
public class BookingRuleException extends RuntimeException {

    public BookingRuleException(String message) {
        super(message);
    }
}
