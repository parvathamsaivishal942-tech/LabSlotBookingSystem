package com.labslot.exception;

/**
 * A booking rule said "no". The message is written for the user and is shown on the page as-is.
 */
public class BookingRuleException extends RuleException {

    public BookingRuleException(String message) {
        super(message);
    }
}
