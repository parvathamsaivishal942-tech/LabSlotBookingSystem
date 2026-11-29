package com.labslot.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * What the registration page sends. Spring checks these rules before the controller runs (S2).
 * The form never contains a role, so nobody can register themselves as an admin (S11).
 */
public class RegisterForm {

    @NotBlank(message = "Enter your name.")
    @Size(max = 100, message = "Use 100 characters or fewer.")
    private String name;

    @NotBlank(message = "Enter your email address.")
    @Email(message = "Enter a valid email address, like name@college.edu.")
    @Size(max = 150, message = "Use 150 characters or fewer.")
    private String email;

    /** BCrypt only reads the first 72 bytes, so longer passwords are refused rather than silently cut. */
    @NotBlank(message = "Choose a password.")
    @Size(min = 8, max = 72, message = "Use between 8 and 72 characters.")
    private String password;

    @NotBlank(message = "Type your password again.")
    private String confirmPassword;

    @NotNull(message = "Choose your college.")
    private Long collegeId;

    @AssertTrue(message = "The two passwords don't match.")
    public boolean isPasswordConfirmed() {
        return password == null || confirmPassword == null || password.equals(confirmPassword);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }
}
