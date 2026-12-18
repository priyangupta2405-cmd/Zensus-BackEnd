package com.zensos.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "pending_registrations")
public class PendingRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", length = 100, nullable = false)
    private String username;

    @Column(name = "\"emailId\"", length = 100, unique = true, nullable = false)
    private String emailId;

    @Column(name = "password", length = 255, nullable = false)
    private String password;

    @Column(name = "\"userType\"", length = 50, nullable = false)
    private String userType;

    @Column(name = "\"organizationName\"", length = 150)
    private String organizationName;

    @Column(name = "\"employeeId\"", length = 100)
    private String employeeId;

    @Column(name = "\"serviceOfInterest\"", length = 50)
    private String serviceOfInterest;

    @Column(name = "\"verificationCodeHash\"", length = 255, nullable = false)
    private String verificationCodeHash;

    @Column(name = "\"verificationExpiresAt\"", nullable = false)
    private LocalDateTime verificationExpiresAt;

    @Column(name = "\"verificationSentAt\"", nullable = false)
    private LocalDateTime verificationSentAt;

    @Column(name = "\"verificationAttempts\"", nullable = false)
    private Integer verificationAttempts = 0;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getUserType() {
        return userType;
    }

    public void setUserType(String userType) {
        this.userType = userType;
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

    public String getServiceOfInterest() {
        return serviceOfInterest;
    }

    public void setServiceOfInterest(String serviceOfInterest) {
        this.serviceOfInterest = serviceOfInterest;
    }

    public String getVerificationCodeHash() {
        return verificationCodeHash;
    }

    public void setVerificationCodeHash(String verificationCodeHash) {
        this.verificationCodeHash = verificationCodeHash;
    }

    public LocalDateTime getVerificationExpiresAt() {
        return verificationExpiresAt;
    }

    public void setVerificationExpiresAt(LocalDateTime verificationExpiresAt) {
        this.verificationExpiresAt = verificationExpiresAt;
    }

    public LocalDateTime getVerificationSentAt() {
        return verificationSentAt;
    }

    public void setVerificationSentAt(LocalDateTime verificationSentAt) {
        this.verificationSentAt = verificationSentAt;
    }

    public Integer getVerificationAttempts() {
        return verificationAttempts;
    }

    public void setVerificationAttempts(Integer verificationAttempts) {
        this.verificationAttempts = verificationAttempts;
    }
}
