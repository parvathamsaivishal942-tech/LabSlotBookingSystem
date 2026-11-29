package com.labslot.exception;

/** Something the user asked for (a college, lab, slot or booking) doesn't exist, or isn't theirs to see. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
