package com.labslot.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A college's "Add a lab" form. There's no college field: it is always the account's own college (R13). */
public class CollegeLabForm {

    @NotBlank(message = "Enter the lab's name.")
    @Size(max = 120, message = "Use 120 characters or fewer.")
    private String name;

    @NotNull(message = "Enter how many seats the lab has.")
    @Min(value = 1, message = "A lab needs at least 1 seat.")
    @Max(value = 1000, message = "Use 1000 seats or fewer.")
    private Integer capacity;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }
}
