package com.zensos.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ResetPasswordRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email is invalid")
    private String emailId;

    @NotBlank(message = "Verification code is required")
    @Pattern(regexp = "\\d{6}", message = "Enter the 6-digit code")
    private String code;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 72, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Retype password is required")
    private String confirmPassword;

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
