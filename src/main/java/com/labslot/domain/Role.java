package com.labslot.domain;

public enum Role {
    STUDENT,
    /** One account per college; manages that college's labs (D-23). */
    COLLEGE,
    /** The main admin, who oversees every college. */
    ADMIN
}
