package com.labslot.domain;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "labs")
public class Lab extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private int capacity;

    protected Lab() {
        // for JPA
    }

    public Lab(College college, String name, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("A lab needs at least 1 seat");
        }
        this.college = Objects.requireNonNull(college, "college");
        this.name = name.trim();
        this.capacity = capacity;
    }

    @Override
    public Long getId() {
        return id;
    }

    public College getCollege() {
        return college;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }
}
