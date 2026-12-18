package com.zensos.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AzureSubscriptionsRequest {

    @NotBlank
    @Email
    private String email;

    @NotNull
    private Long organizationId;

    private String accessToken;

    private boolean useStoredCredentials;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public boolean isUseStoredCredentials() {
        return useStoredCredentials;
    }

    public void setUseStoredCredentials(boolean useStoredCredentials) {
        this.useStoredCredentials = useStoredCredentials;
    }
}