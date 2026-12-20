package com.zensos.backend.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "azure.cost-guard")
public class AzureCostGuardProperties {

    private String tokenScope = "https://management.azure.com/.default";
    private BigDecimal fallbackMonthlyBudget = new BigDecimal("100000");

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