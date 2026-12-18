package com.zensos.backend.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.zensos.backend.dto.OrganizationMembershipResponse;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", length = 100)
    private String username;

    @Column(name = "\"emailId\"", length = 100, unique = true, nullable = false)
    private String emailId;

    @JsonIgnore
    @Column(name = "password", length = 255, nullable = false)
    private String password;

    @Column(name = "\"userType\"", length = 50)
    private String userType;

    @Column(name = "\"serviceOfInterest\"", length = 50)
    private String serviceOfInterest;

    @JsonProperty("isAdmin")
    @Column(name = "\"isAdmin\"")
    private Boolean isAdmin = false;

    @Column(name = "\"emailVerified\"")
    private Boolean emailVerified = false;

    @JsonIgnore
    @Column(name = "\"verificationCodeHash\"", length = 255)
    private String verificationCodeHash;

    @JsonIgnore
    @Column(name = "\"verificationExpiresAt\"")
    private LocalDateTime verificationExpiresAt;

    @JsonIgnore
    @Column(name = "\"verificationSentAt\"")
    private LocalDateTime verificationSentAt;

    @JsonIgnore
    @Column(name = "\"verificationAttempts\"")
    private Integer verificationAttempts = 0;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "\"createdAt\"", nullable = false)
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "\"updatedAt\"", nullable = false)
    private LocalDateTime updatedAt;

    @Transient
    private List<OrganizationMembershipResponse> memberships = new ArrayList<>();

    @Transient
    private Long primaryOrganizationId;

    @Transient
    private String primaryOrganizationName;

    @Transient
    private String primaryRole;

    @Transient
    private String subscriptionType = "";

    @Transient
    private String subscriptionCreatedAt = "";

    @Transient
    private String subscriptionUpdatedAt = "";

    @Transient
    private String subscriptionEndAt = "";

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

    public String getServiceOfInterest() {
        return serviceOfInterest;
    }

    public void setServiceOfInterest(String serviceOfInterest) {
        this.serviceOfInterest = serviceOfInterest;
    }

    public Boolean getIsAdmin() {
        return isAdmin;
    }

    public void setIsAdmin(Boolean isAdmin) {
        this.isAdmin = isAdmin;
    }

    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(Boolean emailVerified) {
        this.emailVerified = emailVerified;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public List<OrganizationMembershipResponse> getMemberships() {
        return memberships;
    }

    public void setMemberships(List<OrganizationMembershipResponse> memberships) {
        this.memberships = memberships == null ? new ArrayList<>() : memberships;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public Long getPrimaryOrganizationId() {
        return primaryOrganizationId;
    }

    public void setPrimaryOrganizationId(Long primaryOrganizationId) {
        this.primaryOrganizationId = primaryOrganizationId;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getPrimaryOrganizationName() {
        return primaryOrganizationName;
    }

    public void setPrimaryOrganizationName(String primaryOrganizationName) {
        this.primaryOrganizationName = primaryOrganizationName;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getPrimaryRole() {
        return primaryRole;
    }

    public void setPrimaryRole(String primaryRole) {
        this.primaryRole = primaryRole;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getSubscriptionType() {
        return subscriptionType;
    }

    public void setSubscriptionType(String subscriptionType) {
        this.subscriptionType = subscriptionType == null ? "" : subscriptionType;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getSubscriptionCreatedAt() {
        return subscriptionCreatedAt;
    }

    public void setSubscriptionCreatedAt(String subscriptionCreatedAt) {
        this.subscriptionCreatedAt = subscriptionCreatedAt == null ? "" : subscriptionCreatedAt;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getSubscriptionUpdatedAt() {
        return subscriptionUpdatedAt;
    }

    public void setSubscriptionUpdatedAt(String subscriptionUpdatedAt) {
        this.subscriptionUpdatedAt = subscriptionUpdatedAt == null ? "" : subscriptionUpdatedAt;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getSubscriptionEndAt() {
        return subscriptionEndAt;
    }

    public void setSubscriptionEndAt(String subscriptionEndAt) {
        this.subscriptionEndAt = subscriptionEndAt == null ? "" : subscriptionEndAt;
    }
}
