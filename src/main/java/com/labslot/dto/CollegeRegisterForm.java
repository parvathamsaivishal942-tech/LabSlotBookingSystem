package com.labslot.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * "Register your college" (D-25). Creates a PENDING college and its COLLEGE account.
 * A unique college name and email are checked in RegistrationService.
 */
public class CollegeRegisterForm {

    @NotBlank(message = "Enter the college's name.")
    @Size(max = 150, message = "Use 150 characters or fewer.")
    private String collegeName;

    @NotBlank(message = "Enter where the college is, for example the city.")
    @Size(max = 150, message = "Use 150 characters or fewer.")
    private String location;

    @NotBlank(message = "Enter the name of the person who will manage labs.")
    @Size(max = 100, message = "Use 100 characters or fewer.")
    private String contactName;

    @NotBlank(message = "Enter an email address.")
    @Email(message = "Enter a valid email address, like labs@college.edu.")
    @Size(max = 150, message = "Use 150 characters or fewer.")
    private String email;

    @NotBlank(message = "Choose a password.")
    @Size(min = 8, max = 72, message = "Use between 8 and 72 characters.")
    private String password;

    @NotBlank(message = "Type the password again.")
    private String confirmPassword;

    @AssertTrue(message = "The two passwords don't match.")
    public boolean isPasswordConfirmed() {
        return password == null || confirmPassword == null || password.equals(confirmPassword);
    }

    public String getCollegeName() {
        return collegeName;
    }

    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
