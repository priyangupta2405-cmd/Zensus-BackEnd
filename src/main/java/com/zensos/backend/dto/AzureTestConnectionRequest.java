package com.zensos.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AzureTestConnectionRequest {

    @NotBlank
    @Email
    private String email;

    @NotNull
    private Long organizationId;

    private String tenantId;

    private String clientId;

    private String clientSecret;

    /** When true, load tenant/client/secret from organization_users (decrypted server-side). */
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

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public boolean isUseStoredCredentials() {
        return useStoredCredentials;
    }

    public void setUseStoredCredentials(boolean useStoredCredentials) {
        this.useStoredCredentials = useStoredCredentials;
    }
}