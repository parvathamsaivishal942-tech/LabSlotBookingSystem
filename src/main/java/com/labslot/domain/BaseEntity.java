package com.labslot.domain;

import java.util.Objects;

import org.hibernate.proxy.HibernateProxy;

/**
 * Two entities are equal when they are the same kind of row with the same id.
 * Entities that haven't been saved yet (id is null) are only equal to themselves.
 */
public abstract class BaseEntity {

    public abstract Long getId();

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || effectiveClass(this) != effectiveClass(other)) {
            return false;
        }
        Long id = getId();
        return id != null && Objects.equals(id, ((BaseEntity) other).getId());
    }

    @Override
    public int hashCode() {
        return effectiveClass(this).hashCode();
    }

    /** Hibernate may hand us a lazy-loading proxy subclass; compare the real entity class instead. */
    private static Class<?> effectiveClass(Object o) {
        return o instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : o.getClass();
    }
}
