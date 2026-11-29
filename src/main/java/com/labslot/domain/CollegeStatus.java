package com.labslot.domain;

/**
 * A college's place in the approval process (D-25).
 * Only ACTIVE colleges are visible to students and have a college account that can log in (R12).
 */
public enum CollegeStatus {
    /** Registered itself and is waiting for the main admin. */
    PENDING,
    ACTIVE,
    /** The main admin turned down the registration. */
    REJECTED,
    /** Was active, but the main admin paused it. */
    SUSPENDED
}
