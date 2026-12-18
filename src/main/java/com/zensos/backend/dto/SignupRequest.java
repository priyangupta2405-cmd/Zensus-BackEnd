package com.zensos.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SignupRequest {

    @NotBlank(message = "Name is required")
    @JsonAlias("name")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email is invalid")
    private String emailId;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 72, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Retype password is required")
    private String confirmPassword;

    @NotBlank(message = "User type is required")
    private String userType;

    @NotBlank(message = "Service of interest is required")
    @Size(max = 50, message = "Service of interest is too long")
    private String serviceOfInterest;

    @Size(max = 150, message = "Organization name is too long")
    private String organizationName;

    @Size(max = 100, message = "Employee ID is too long")
    private String employeeId;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmailId() {
        return emailId;
    }

    public void setEmailId(String emailId) {
        this.emailId = emailId;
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

    public String getUserType() {
        return userType;
    }

    public void setUserType(String userType) {
        this.userType = userType;
    }

    public String getServiceOfInterest() {
        return serviceOfInterest;
    }

    public void setServiceOfInterest(String serviceOfInterest) {
        this.serviceOfInterest = serviceOfInterest;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }
}
