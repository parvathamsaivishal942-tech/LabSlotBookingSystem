package com.labslot.domain;

/** Why a college reports a student (D-28). */
public enum ReportCategory {
    DAMAGED_EQUIPMENT("Damaged equipment"),
    MISBEHAVIOUR("Misbehaviour"),
    SAFETY_RULE_BROKEN("Safety rule broken"),
    NO_SHOW("Didn't show up"),
    OTHER("Other");

    private final String label;

    ReportCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
