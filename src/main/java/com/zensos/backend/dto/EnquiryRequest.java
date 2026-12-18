package com.zensos.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EnquiryRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 120, message = "Full name is too long")
    private String fullName;

    @Size(max = 150, message = "Company is too long")
    private String company;

    @NotBlank(message = "Business email is required")
    @Email(message = "Business email is invalid")
    @Size(max = 150, message = "Business email is too long")
    private String email;

    @Size(max = 30, message = "Phone is too long")
    private String phone;

    @NotBlank(message = "Service of interest is required")
    @Size(max = 80, message = "Service of interest is too long")
    private String serviceOfInterest;

    @Size(max = 2000, message = "Message is too long")
    private String message;

    @Email(message = "Submitted by email is invalid")
    @Size(max = 100, message = "Submitted by email is too long")
    private String submittedBy;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getServiceOfInterest() {
        return serviceOfInterest;
    }

    public void setServiceOfInterest(String serviceOfInterest) {
        this.serviceOfInterest = serviceOfInterest;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSubmittedBy() {
        return submittedBy;
    }

    public void setSubmittedBy(String submittedBy) {
        this.submittedBy = submittedBy;
    }
}
