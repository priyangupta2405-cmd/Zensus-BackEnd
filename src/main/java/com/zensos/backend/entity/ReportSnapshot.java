package com.zensos.backend.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "report_snapshots")
@CompoundIndex(
        name = "tenant_subscription_category_latest_idx",
        def = "{'mysqlTenantId': 1, 'subscriptionId': 1, 'reportCategory': 1, 'isLatest': 1}")
public class ReportSnapshot {

    @Id
    private ObjectId id;
    private Long mysqlTenantId;
    private String subscriptionId;
    private String reportCategory;
    private String reportType;
    private String currency;
    private Summary summary;
    private List<TopService> topServices = new ArrayList<>();
    private boolean isLatest;
    private String status;
    private Instant syncedAt;

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public Long getMysqlTenantId() { return mysqlTenantId; }
    public void setMysqlTenantId(Long mysqlTenantId) { this.mysqlTenantId = mysqlTenantId; }
    public String getSubscriptionId() { return subscriptionId; }
    public void setSubscriptionId(String subscriptionId) { this.subscriptionId = subscriptionId; }
    public String getReportCategory() { return reportCategory; }
    public void setReportCategory(String reportCategory) { this.reportCategory = reportCategory; }
    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Summary getSummary() { return summary; }
    public void setSummary(Summary summary) { this.summary = summary; }
    public List<TopService> getTopServices() { return topServices; }
    public void setTopServices(List<TopService> topServices) {
        this.topServices = topServices == null ? new ArrayList<>() : topServices;
    }
    @JsonProperty("isLatest")
    public boolean isLatest() { return isLatest; }
    public void setLatest(boolean latest) { isLatest = latest; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getSyncedAt() { return syncedAt; }
    public void setSyncedAt(Instant syncedAt) { this.syncedAt = syncedAt; }

    public static class Summary {
        private BigDecimal mtdCost;
        private BigDecimal yesterdaySpend;
        private BigDecimal azureForecast;
        private BigDecimal zenAiOpsPrediction;
        private BigDecimal monthlyBudget;
        private BigDecimal predictedOverrun;
        private String riskStatus;
        private BigDecimal trend7DayPercent;
        private String trendDirection;
        private String trendSummary;
        private String riskMessage;
        private String topDriverService;
        private String recommendedAction;

        public BigDecimal getMtdCost() { return mtdCost; }
        public void setMtdCost(BigDecimal mtdCost) { this.mtdCost = mtdCost; }
        public BigDecimal getYesterdaySpend() { return yesterdaySpend; }
        public void setYesterdaySpend(BigDecimal yesterdaySpend) { this.yesterdaySpend = yesterdaySpend; }
        public BigDecimal getAzureForecast() { return azureForecast; }
        public void setAzureForecast(BigDecimal azureForecast) { this.azureForecast = azureForecast; }
        public BigDecimal getZenAiOpsPrediction() { return zenAiOpsPrediction; }
        public void setZenAiOpsPrediction(BigDecimal zenAiOpsPrediction) { this.zenAiOpsPrediction = zenAiOpsPrediction; }
        public BigDecimal getMonthlyBudget() { return monthlyBudget; }
        public void setMonthlyBudget(BigDecimal monthlyBudget) { this.monthlyBudget = monthlyBudget; }
        public BigDecimal getPredictedOverrun() { return predictedOverrun; }
        public void setPredictedOverrun(BigDecimal predictedOverrun) { this.predictedOverrun = predictedOverrun; }
        public String getRiskStatus() { return riskStatus; }
        public void setRiskStatus(String riskStatus) { this.riskStatus = riskStatus; }
        public BigDecimal getTrend7DayPercent() { return trend7DayPercent; }
        public void setTrend7DayPercent(BigDecimal trend7DayPercent) { this.trend7DayPercent = trend7DayPercent; }
        public String getTrendDirection() { return trendDirection; }
        public void setTrendDirection(String trendDirection) { this.trendDirection = trendDirection; }
        public String getTrendSummary() { return trendSummary; }
        public void setTrendSummary(String trendSummary) { this.trendSummary = trendSummary; }
        public String getRiskMessage() { return riskMessage; }
        public void setRiskMessage(String riskMessage) { this.riskMessage = riskMessage; }
        public String getTopDriverService() { return topDriverService; }
        public void setTopDriverService(String topDriverService) { this.topDriverService = topDriverService; }
        public String getRecommendedAction() { return recommendedAction; }
        public void setRecommendedAction(String recommendedAction) { this.recommendedAction = recommendedAction; }
    }

    public static class TopService {
        private String serviceName;
        private BigDecimal cost;
        private BigDecimal sharePercent;

        public TopService() {}
        public TopService(String serviceName, BigDecimal cost, BigDecimal sharePercent) {
            this.serviceName = serviceName;
            this.cost = cost;
            this.sharePercent = sharePercent;
        }
        public String getServiceName() { return serviceName; }
        public void setServiceName(String serviceName) { this.serviceName = serviceName; }
        public BigDecimal getCost() { return cost; }
        public void setCost(BigDecimal cost) { this.cost = cost; }
        public BigDecimal getSharePercent() { return sharePercent; }
        public void setSharePercent(BigDecimal sharePercent) { this.sharePercent = sharePercent; }
    }
}