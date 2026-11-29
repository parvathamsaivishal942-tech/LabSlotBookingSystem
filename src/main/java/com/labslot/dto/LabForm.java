package com.labslot.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The admin's "Add a lab" form. A unique name per college is checked in AdminCatalogService. */
public class LabForm {

    @NotNull(message = "Choose a college.")
    private Long collegeId;

    @NotBlank(message = "Enter the lab's name.")
    @Size(max = 120, message = "Use 120 characters or fewer.")
    private String name;

    @NotNull(message = "Enter how many seats the lab has.")
    @Min(value = 1, message = "A lab needs at least 1 seat.")
    @Max(value = 1000, message = "Use 1000 seats or fewer.")
    private Integer capacity;

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }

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
