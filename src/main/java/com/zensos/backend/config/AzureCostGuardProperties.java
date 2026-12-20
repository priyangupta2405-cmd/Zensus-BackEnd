package com.zensos.backend.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "azure.cost-guard")
public class AzureCostGuardProperties {

    private String tenantId = "";
    private String clientId = "";
    private String clientSecret = "";
    private String tokenScope = "https://management.azure.com/.default";
    private BigDecimal fallbackMonthlyBudget = new BigDecimal("100000");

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

    public String getTokenScope() {
        return tokenScope;
    }

    public void setTokenScope(String tokenScope) {
        this.tokenScope = tokenScope;
    }

    public BigDecimal getFallbackMonthlyBudget() {
        return fallbackMonthlyBudget;
    }

    public void setFallbackMonthlyBudget(BigDecimal fallbackMonthlyBudget) {
        this.fallbackMonthlyBudget = fallbackMonthlyBudget;
    }
}