package com.labslot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The admin's "Add a college" form. A unique name is checked in AdminCatalogService. */
public class CollegeForm {

    @NotBlank(message = "Enter the college's name.")
    @Size(max = 150, message = "Use 150 characters or fewer.")
    private String name;

    @NotBlank(message = "Enter where the college is, for example the city.")
    @Size(max = 150, message = "Use 150 characters or fewer.")
    private String location;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
