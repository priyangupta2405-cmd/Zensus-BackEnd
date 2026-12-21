package com.zensos.backend.service;

import com.zensos.backend.entity.OrganizationUser;
import com.zensos.backend.entity.ReportSnapshot;
import com.zensos.backend.entity.User;
import com.zensos.backend.repository.OrganizationUserRepository;
import com.zensos.backend.repository.ReportSnapshotRepository;
import com.zensos.backend.repository.UserRepository;
import com.zensos.backend.security.SecretProtectionService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.util.StringUtils;

@Service
public class CostGuardService {

    private static final String REPORT_CATEGORY = "COST_GUARD";
    private static final String REPORT_TYPE = "COST_GUARD_SUMMARY";
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final int MONEY_SCALE = 2;

    private final AzureCostGuardClient azureClient;
    private final ReportSnapshotRepository snapshotRepository;
    private final OrganizationUserRepository organizationUserRepository;
    private final UserRepository userRepository;
    private final SecretProtectionService secretProtectionService;
    private final MongoTemplate mongoTemplate;
    private final ConcurrentMap<String, Object> snapshotLocks = new ConcurrentHashMap<>();

    public CostGuardService(
            AzureCostGuardClient azureClient,
            ReportSnapshotRepository snapshotRepository,
            OrganizationUserRepository organizationUserRepository,
            UserRepository userRepository,
            SecretProtectionService secretProtectionService,
            MongoTemplate mongoTemplate) {
        this.azureClient = azureClient;
        this.snapshotRepository = snapshotRepository;
        this.organizationUserRepository = organizationUserRepository;
        this.userRepository = userRepository;
        this.secretProtectionService = secretProtectionService;
        this.mongoTemplate = mongoTemplate;
    }

    public ReportSnapshot sync(Long organizationId, String email, String subscriptionId) {
        if (!StringUtils.hasText(subscriptionId)) {
            throw new CostGuardSyncException("subscriptionId is required.");
        }
        OrganizationUser membership = findActiveMembership(organizationId, email);
        String tenantId = requireCredential(membership.getTenantId(), "Tenant ID");
        String clientId = requireCredential(membership.getClientId(), "Client ID");
        String storedSecret = requireCredential(membership.getClientSecret(), "Client Secret");
        String clientSecret = secretProtectionService.decrypt(storedSecret);
        if (!StringUtils.hasText(clientSecret)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Azure Client Secret is not configured.");
        }

        Long mysqlTenantId = membership.getOrganizationId();
        String normalizedSubscriptionId = subscriptionId.trim();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        YearMonth currentMonth = YearMonth.from(today);
        AzureCostGuardClient.AzureCostGuardData azureData = azureClient.load(
                normalizedSubscriptionId,
                currentMonth.atDay(1),
                currentMonth.atEndOfMonth(),
                tenantId,
                clientId,
                clientSecret);

        Aggregates aggregates = aggregate(azureData, today, currentMonth);
        Instant syncedAt = Instant.now();
        ReportSnapshot snapshot = createSnapshot(mysqlTenantId, normalizedSubscriptionId, aggregates, syncedAt);
        String lockKey = mysqlTenantId + ":" + normalizedSubscriptionId;
        Object lock = snapshotLocks.computeIfAbsent(lockKey, ignored -> new Object());
        synchronized (lock) {
            Query reportIdentity = Query.query(Criteria.where("mysqlTenantId")
                    .is(mysqlTenantId)
                    .and("subscriptionId")
                    .is(normalizedSubscriptionId)
                    .and("reportCategory")
                    .is(REPORT_CATEGORY));
            Update update = new Update()
                    .set("mysqlTenantId", snapshot.getMysqlTenantId())
                    .set("subscriptionId", snapshot.getSubscriptionId())
                    .set("reportCategory", snapshot.getReportCategory())
                    .set("reportType", snapshot.getReportType())
                    .set("currency", snapshot.getCurrency())
                    .set("summary", snapshot.getSummary())
                    .set("topServices", snapshot.getTopServices())
                    .set("isLatest", true)
                    .set("status", snapshot.getStatus())
                    .set("syncedAt", snapshot.getSyncedAt());
            ReportSnapshot saved = mongoTemplate.findAndModify(
                    reportIdentity,
                    update,
                    FindAndModifyOptions.options().upsert(true).returnNew(true),
                    ReportSnapshot.class);

            if (saved == null) {
                throw new IllegalStateException("Cost Guard report upsert did not return a snapshot.");
            }

            Query olderSnapshots = Query.query(Criteria.where("mysqlTenantId")
                    .is(mysqlTenantId)
                    .and("subscriptionId")
                    .is(normalizedSubscriptionId)
                    .and("reportCategory")
                    .is(REPORT_CATEGORY)
                    .and("_id")
                    .ne(saved.getId()));
            mongoTemplate.remove(olderSnapshots, ReportSnapshot.class);
            return saved;
        }
    }

    public Optional<ReportSnapshot> getLatest(Long organizationId, String email, String subscriptionId) {
        OrganizationUser membership = findActiveMembership(organizationId, email);
        return snapshotRepository.findFirstByMysqlTenantIdAndSubscriptionIdAndReportCategoryAndIsLatestTrue(
                membership.getOrganizationId(), subscriptionId.trim(), REPORT_CATEGORY);
    }

    private OrganizationUser findActiveMembership(Long organizationId, String email) {
        if (organizationId == null || organizationId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId must be a positive number.");
        }
        if (!StringUtils.hasText(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email is required.");
        }
        User user = userRepository.findByEmailId(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Active membership was not found."));
        OrganizationUser membership = organizationUserRepository
                .findByOrganizationIdAndUserId(organizationId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Active membership was not found."));
        if (!"active".equalsIgnoreCase(membership.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Active membership was not found.");
        }
        return membership;
    }

    private String requireCredential(String value, String label) {
        if (!StringUtils.hasText(value)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Azure credentials are incomplete. " + label + " is not configured.");
        }
        return value.trim();
    }

    Aggregates aggregate(
            AzureCostGuardClient.AzureCostGuardData data, LocalDate today, YearMonth currentMonth) {
        TreeMap<LocalDate, BigDecimal> actualByDate = new TreeMap<>();
        BigDecimal mtdCost = ZERO;
        for (AzureCostGuardClient.DailyCost row : data.actualCosts()) {
            mtdCost = mtdCost.add(row.cost());
            actualByDate.merge(row.date(), row.cost(), BigDecimal::add);
        }

        List<AzureCostGuardClient.DailyCost> forecastActuals = data.forecastActualCosts().stream()
                .sorted(Comparator.comparing(AzureCostGuardClient.DailyCost::date))
                .toList();
        long completedDays = forecastActuals.stream()
                .map(AzureCostGuardClient.DailyCost::date)
                .distinct()
                .count();
        BigDecimal averageDaily = completedDays == 0
                ? ZERO
                : mtdCost.divide(BigDecimal.valueOf(completedDays), 8, RoundingMode.HALF_UP);

        List<AzureCostGuardClient.DailyCost> lastSevenActuals = forecastActuals.stream()
                .skip(Math.max(0, forecastActuals.size() - 7L))
                .toList();
        BigDecimal lastSevenAverage = lastSevenActuals.isEmpty()
                ? ZERO
                : lastSevenActuals.stream()
                        .map(AzureCostGuardClient.DailyCost::cost)
                        .reduce(ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(lastSevenActuals.size()), 8, RoundingMode.HALF_UP);

        BigDecimal completedActualTotal = forecastActuals.stream()
                .filter(row -> !row.date().equals(today))
                .map(AzureCostGuardClient.DailyCost::cost)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal azureForecast = completedActualTotal;
        for (AzureCostGuardClient.DailyCost row : data.forecastCosts()) {
            if (!row.date().isBefore(today) && !row.date().isAfter(currentMonth.atEndOfMonth())) {
                azureForecast = azureForecast.add(row.cost());
            }
        }

        BigDecimal yesterdaySpend = actualByDate.getOrDefault(today.minusDays(1), ZERO);
        int daysRemaining = currentMonth.lengthOfMonth() - today.getDayOfMonth() + 1;
        BigDecimal baselineForecast = mtdCost.add(
            averageDaily.multiply(BigDecimal.valueOf(daysRemaining)));
        BigDecimal recentTrendForecast = mtdCost.add(
            lastSevenAverage.multiply(BigDecimal.valueOf(daysRemaining)));
        BigDecimal zenAiOpsPrediction = baselineForecast.multiply(new BigDecimal("0.30"))
                .add(recentTrendForecast.multiply(new BigDecimal("0.70")));
        BigDecimal monthlyBudget = data.monthlyBudget() == null ? ZERO : data.monthlyBudget();
        BigDecimal predictedOverrun = zenAiOpsPrediction.subtract(monthlyBudget);
        BigDecimal trendPercent = averageDaily.compareTo(ZERO) == 0
                ? ZERO
                : lastSevenAverage.subtract(averageDaily)
                        .divide(averageDaily, 8, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100));

        Map<String, BigDecimal> serviceTotals = new LinkedHashMap<>();
        for (AzureCostGuardClient.ServiceCost serviceCost : data.serviceCosts()) {
            serviceTotals.merge(serviceCost.serviceName(), serviceCost.cost(), BigDecimal::add);
        }
        List<Map.Entry<String, BigDecimal>> sortedServices = serviceTotals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        String riskStatus;
        if (predictedOverrun.compareTo(ZERO) > 0) {
            riskStatus = "HIGH_RISK";
        } else if (monthlyBudget.compareTo(ZERO) > 0
                && monthlyBudget.subtract(zenAiOpsPrediction).compareTo(monthlyBudget.multiply(new BigDecimal("0.05"))) <= 0) {
            riskStatus = "WATCH";
        } else {
            riskStatus = "NORMAL";
        }
        String trendDirection = trendPercent.compareTo(new BigDecimal("5")) > 0
                ? "UP"
            : trendPercent.compareTo(new BigDecimal("-5")) < 0 ? "DOWN" : "STABLE";
        return new Aggregates(
                mtdCost,
                yesterdaySpend,
                azureForecast,
                zenAiOpsPrediction,
                monthlyBudget,
                predictedOverrun,
                riskStatus,
                trendPercent,
                trendDirection,
                sortedServices);
    }

    private ReportSnapshot createSnapshot(
            Long mysqlTenantId, String subscriptionId, Aggregates aggregates, Instant syncedAt) {
        ReportSnapshot.Summary summary = new ReportSnapshot.Summary();
        summary.setMtdCost(money(aggregates.mtdCost()));
        summary.setYesterdaySpend(money(aggregates.yesterdaySpend()));
        summary.setAzureForecast(money(aggregates.azureForecast()));
        summary.setZenAiOpsPrediction(money(aggregates.zenAiOpsPrediction()));
        summary.setMonthlyBudget(money(aggregates.monthlyBudget()));
        summary.setPredictedOverrun(money(aggregates.predictedOverrun()));
        summary.setRiskStatus(aggregates.riskStatus());
        summary.setTrend7DayPercent(percent(aggregates.trendPercent()));
        summary.setTrendDirection(aggregates.trendDirection());

        List<ReportSnapshot.TopService> topServices = topServices(aggregates);
        ReportSnapshot.TopService topService = topServices.isEmpty() ? null : topServices.get(0);
        String topServiceName = topService == null ? "Azure spend" : topService.getServiceName();
        BigDecimal topServiceCost = topService == null ? aggregates.mtdCost() : topService.getCost();
        summary.setTopDriverService(topServiceName);
        summary.setRecommendedAction(recommendedAction(topServiceName, topServiceCost));
        summary.setTrendSummary(trendSummary(aggregates.trendPercent()));
        summary.setRiskMessage(riskMessage(aggregates.predictedOverrun()));

        ReportSnapshot snapshot = new ReportSnapshot();
        snapshot.setMysqlTenantId(mysqlTenantId);
        snapshot.setSubscriptionId(subscriptionId);
        snapshot.setReportCategory(REPORT_CATEGORY);
        snapshot.setReportType(REPORT_TYPE);
        snapshot.setCurrency("INR");
        snapshot.setSummary(summary);
        snapshot.setTopServices(topServices);
        snapshot.setLatest(false);
        snapshot.setStatus("VALIDATED");
        snapshot.setSyncedAt(syncedAt);
        return snapshot;
    }

    private List<ReportSnapshot.TopService> topServices(Aggregates aggregates) {
        List<ReportSnapshot.TopService> result = new ArrayList<>();
        List<Map.Entry<String, BigDecimal>> sorted = aggregates.sortedServices();
        int topCount = Math.min(4, sorted.size());
        for (int i = 0; i < topCount; i++) {
            Map.Entry<String, BigDecimal> entry = sorted.get(i);
            result.add(new ReportSnapshot.TopService(
                    entry.getKey(), money(entry.getValue()), percent(share(entry.getValue(), aggregates.mtdCost()))));
        }
        if (sorted.size() > 4) {
            BigDecimal otherCost = sorted.subList(4, sorted.size()).stream()
                    .map(Map.Entry::getValue)
                    .reduce(ZERO, BigDecimal::add);
            result.add(new ReportSnapshot.TopService(
                    "Other services", money(otherCost), percent(share(otherCost, aggregates.mtdCost()))));
        }
        return result;
    }

    private BigDecimal share(BigDecimal cost, BigDecimal mtdCost) {
        if (mtdCost.compareTo(ZERO) == 0) {
            return ZERO;
        }
        return cost.divide(mtdCost, 8, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal percent(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    static String recommendedAction(String topServiceName, BigDecimal topServiceCost) {
        return String.format(
                "Review %s utilization. At %s month-to-date, %s is the single largest driver of the projected overrun and the first place to look for right-sizing or scaling savings.",
                topServiceName,
                formatInr(topServiceCost),
                topServiceName);
    }

    static String trendSummary(BigDecimal trendPercent) {
        if (trendPercent.compareTo(new BigDecimal("5")) > 0) {
            return "Daily spend is running above the trailing 7-day average, putting upward pressure on the month-end projection.";
        }
        if (trendPercent.compareTo(new BigDecimal("-5")) < 0) {
            return "Daily spend is running below the trailing 7-day average, easing pressure on the month-end projection.";
        }
        return "Daily spend is stable relative to the trailing 7-day average.";
    }

    static String riskMessage(BigDecimal predictedOverrun) {
        return predictedOverrun.compareTo(ZERO) > 0
                ? "Current trajectory is projected to close the month " + formatInr(predictedOverrun) + " over budget."
                : "Current trajectory is projected to stay within the monthly budget.";
    }

    static String formatInr(BigDecimal value) {
        DecimalFormat formatter = new DecimalFormat(
                "#,##,##0",
                DecimalFormatSymbols.getInstance(Locale.forLanguageTag("en-IN")));
        return "₹" + formatter.format(value.setScale(0, RoundingMode.HALF_UP));
    }

    record Aggregates(
            BigDecimal mtdCost,
            BigDecimal yesterdaySpend,
            BigDecimal azureForecast,
            BigDecimal zenAiOpsPrediction,
            BigDecimal monthlyBudget,
            BigDecimal predictedOverrun,
            String riskStatus,
            BigDecimal trendPercent,
            String trendDirection,
            List<Map.Entry<String, BigDecimal>> sortedServices) {}
}