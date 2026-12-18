package com.zensos.backend.dto;

import java.util.ArrayList;
import java.util.List;

public class OrganizationMembershipResponse {

    private Long organizationId;
    private String organizationName;
    private String role;
    private String status;
    private String employeeId;
    private String tenantId;
    private String clientId;
    private boolean azureConfigured;
    private SubscriptionSummaryResponse subscription;
    private List<ProjectAccessResponse> projects = new ArrayList<>();

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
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

    public boolean isAzureConfigured() {
        return azureConfigured;
    }

    public void setAzureConfigured(boolean azureConfigured) {
        this.azureConfigured = azureConfigured;
    }

    public SubscriptionSummaryResponse getSubscription() {
        return subscription;
    }

    public void setSubscription(SubscriptionSummaryResponse subscription) {
        this.subscription = subscription;
    }

    public List<ProjectAccessResponse> getProjects() {
        return projects;
    }

    public void setProjects(List<ProjectAccessResponse> projects) {
        this.projects = projects;
    }
}
