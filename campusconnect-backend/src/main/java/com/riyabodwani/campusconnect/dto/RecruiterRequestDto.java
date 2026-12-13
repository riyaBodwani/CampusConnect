package com.riyabodwani.campusconnect.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class RecruiterRequestDto {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be a valid 10-digit number")
    private String phoneNumber;

    private Long companyId;

    private String companyName;

    private String designation;

    @AssertTrue(message = "Company ID or Company Name is required")
    public boolean isCompanyProvided() {
        return companyId != null || (companyName != null && !companyName.trim().isEmpty());
    }

    public RecruiterRequestDto() {
    }

    public RecruiterRequestDto(String fullName, String email, String password, String phoneNumber, Long companyId) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.phoneNumber = phoneNumber;
        this.companyId = companyId;
    }

    public RecruiterRequestDto(String fullName, String email, String password, String phoneNumber, String companyName) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.phoneNumber = phoneNumber;
        this.companyName = companyName;
    }

    public RecruiterRequestDto(String fullName, String email, String password, String phoneNumber, Long companyId, String companyName) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.phoneNumber = phoneNumber;
        this.companyId = companyId;
        this.companyName = companyName;
    }

    public RecruiterRequestDto(String fullName, String email, String password, String phoneNumber, Long companyId, String companyName, String designation) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.phoneNumber = phoneNumber;
        this.companyId = companyId;
        this.companyName = companyName;
        this.designation = designation;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Long companyId) {
        this.companyId = companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }
}
