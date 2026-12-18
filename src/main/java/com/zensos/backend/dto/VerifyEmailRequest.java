package com.zensos.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class VerifyEmailRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email is invalid")
    private String emailId;

    @NotBlank(message = "Verification code is required")
    @Pattern(regexp = "\\d{6}", message = "Enter the 6-digit code")
    private String code;

    public String getEmailId() {
        return emailId;
    }

    public void setEmailId(String emailId) {
        this.emailId = emailId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
