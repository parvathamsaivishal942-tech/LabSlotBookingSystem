package com.labslot.exception;

/**
 * A business rule said "no". The message is written for the user and is shown on the page as-is.
 * Controllers catch this and redirect back with the message.
 */
public class RuleException extends RuntimeException {

    public RuleException(String message) {
        super(message);
    }
}
