package com.labslot.domain;

/** A report starts OPEN; the main admin either acts on it (a block) or dismisses it. */
public enum ReportStatus {
    OPEN,
    ACTION_TAKEN,
    DISMISSED
}
