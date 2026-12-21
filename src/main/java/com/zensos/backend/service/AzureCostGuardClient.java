package com.zensos.backend.service;

import com.zensos.backend.config.AzureCostGuardProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class AzureCostGuardClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(AzureCostGuardClient.class);
    private static final String MANAGEMENT_ROOT = "https://management.azure.com/subscriptions/{subscriptionId}";
    private static final String QUERY_PATH =
            "/providers/Microsoft.CostManagement/query?api-version=2026-08-01";
    private static final String FORECAST_PATH =
            "/providers/Microsoft.CostManagement/forecast?api-version=2026-06-01";
    private static final String BUDGET_PATH =
            "/providers/Microsoft.Consumption/budgets?api-version=2024-08-01";
    private static final String CLIENT_TYPE_HEADER = "ClientType";
    private static final String CLIENT_TYPE = "OptInvotion";

    private final RestClient restClient;
    private final AzureMicrosoftTokenClient tokenClient;
    private final AzureCostGuardProperties properties;
    private final ObjectMapper objectMapper;

    public AzureCostGuardClient(
            RestClient.Builder restClientBuilder,
            AzureMicrosoftTokenClient tokenClient,
            AzureCostGuardProperties properties,
            ObjectMapper objectMapper) {
        this.restClient = restClientBuilder.build();
        this.tokenClient = tokenClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public AzureCostGuardData load(
            String subscriptionId,
            LocalDate monthStart,
            LocalDate monthEnd,
            String tenantId,
            String clientId,
            String clientSecret) {
        String accessToken = getAccessToken(tenantId, clientId, clientSecret);
        JsonNode actualResponse = postQuery(subscriptionId, accessToken, monthToDateBody(false));
        JsonNode forecastResponse = postForecast(subscriptionId, accessToken, monthStart, monthEnd);
        ForecastDailyCosts forecastData = parseForecastCosts(forecastResponse);
        JsonNode serviceResponse = postQuery(subscriptionId, accessToken, monthToDateBody(true));
        BigDecimal budget = getBudget(subscriptionId, accessToken);

        return new AzureCostGuardData(
                parseDailyCosts(actualResponse),
            forecastData.actualCosts(),
            forecastData.forecastCosts(),
                parseServiceCosts(serviceResponse),
                budget);
    }

    private String getAccessToken(String tenantId, String clientId, String clientSecret) {
        if (isBlank(tenantId) || isBlank(clientId) || isBlank(clientSecret)) {
            throw new CostGuardSyncException(
                    "Azure Cost Guard credentials are not configured for this organization.");
        }
        Map<String, Object> response = tokenClient.requestClientCredentialsToken(
                tenantId,
                clientId,
                clientSecret,
                properties.getTokenScope());
        if (!Boolean.TRUE.equals(response.get("success")) || isBlank((String) response.get("accessToken"))) {
            String message = String.valueOf(response.getOrDefault("message", "Azure token request failed."));
            throw new CostGuardSyncException(message);
        }
        return ((String) response.get("accessToken")).trim();
    }

    private JsonNode postQuery(String subscriptionId, String accessToken, Map<String, Object> body) {
        return execute(() -> restClient.post()
                .uri(MANAGEMENT_ROOT + QUERY_PATH, subscriptionId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header(CLIENT_TYPE_HEADER, CLIENT_TYPE)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class));
    }

    private JsonNode postForecast(
            String subscriptionId, String accessToken, LocalDate monthStart, LocalDate monthEnd) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "Usage");
        body.put("timeframe", "Custom");
        body.put("timePeriod", Map.of("from", monthStart.toString(), "to", monthEnd.toString()));
        body.put("dataset", dataset("Daily", false));
        body.put("includeActualCost", true);
        body.put("includeFreshPartialCost", true);

        return execute(() -> restClient.post()
                .uri(MANAGEMENT_ROOT + FORECAST_PATH, subscriptionId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header(CLIENT_TYPE_HEADER, CLIENT_TYPE)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class));
    }

    private JsonNode getBudgetResponse(String subscriptionId, String accessToken) {
        return execute(() -> restClient.get()
                .uri(MANAGEMENT_ROOT + BUDGET_PATH, subscriptionId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(String.class));
    }

    private BigDecimal getBudget(String subscriptionId, String accessToken) {
        try {
            JsonNode response = getBudgetResponse(subscriptionId, accessToken);
            JsonNode values = response.path("value");
            if (values.isArray() && !values.isEmpty()) {
                BigDecimal amount = decimal(values.get(0).path("properties").path("amount"));
                if (amount != null) {
                    return amount;
                }
            }
        } catch (CostGuardSyncException ex) {
            if (!ex.getMessage().contains("HTTP 404")) {
                throw ex;
            }
            LOGGER.info("No Azure budget was found for subscription {}; using configured fallback", subscriptionId);
        }
        return properties.getFallbackMonthlyBudget();
    }

    private Map<String, Object> monthToDateBody(boolean groupByService) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "Usage");
        body.put("timeframe", "MonthToDate");
        body.put("dataset", dataset(groupByService ? "None" : "Daily", groupByService));
        return body;
    }

    private Map<String, Object> dataset(String granularity, boolean groupByService) {
        Map<String, Object> dataset = new LinkedHashMap<>();
        dataset.put("granularity", granularity);
        dataset.put("aggregation", Map.of(
                "totalCost", Map.of("name", "PreTaxCost", "function", "Sum")));
        if (groupByService) {
            dataset.put("grouping", List.of(Map.of("type", "Dimension", "name", "ServiceName")));
        }
        return dataset;
    }

    private JsonNode execute(java.util.function.Supplier<String> request) {
        try {
            String body = request.get();
            return objectMapper.readTree(body == null || body.isBlank() ? "{}" : body);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            String message = azureErrorMessage(ex.getResponseBodyAsString(), status);
            LOGGER.warn("Azure Cost Management request failed with HTTP {}", status);
            throw new CostGuardSyncException(message, ex);
        } catch (CostGuardSyncException ex) {
            throw ex;
        } catch (Exception ex) {
            LOGGER.warn("Azure Cost Management request failed", ex);
            throw new CostGuardSyncException("Unable to reach Azure Cost Management.", ex);
        }
    }

    private String azureErrorMessage(String body, int status) {
        if (body != null && !body.isBlank()) {
            try {
                JsonNode message = objectMapper.readTree(body).path("error").path("message");
                if (!message.isMissingNode() && !message.isNull() && !message.asText().isBlank()) {
                    return "Azure Cost Management returned HTTP " + status + ": " + message.asText();
                }
            } catch (Exception ignored) {
                // Use a safe generic message for non-JSON upstream responses.
            }
        }
        return "Azure Cost Management request failed (HTTP " + status + ").";
    }

    private List<DailyCost> parseDailyCosts(JsonNode response) {
        return parseDailyCosts(table(response), -1, null);
    }

    ForecastDailyCosts parseForecastCosts(JsonNode response) {
        Table table = table(response);
        int statusIndex = findColumn(table.columns(), "coststatus");
        if (statusIndex < 0) {
            throw new CostGuardSyncException("Azure Cost Management forecast response did not include CostStatus.");
        }
        return new ForecastDailyCosts(
                parseDailyCosts(table, statusIndex, "Actual"),
                parseDailyCosts(table, statusIndex, "Forecast"));
    }

    private List<DailyCost> parseDailyCosts(Table table, int statusIndex, String requiredStatus) {
        List<DailyCost> result = new ArrayList<>();
        int dateIndex = findColumn(table.columns(), "usagedate", "date", "usagestartdate", "billingdate");
        int costIndex = findColumn(table.columns(), "pretaxcost", "forecastcost", "cost", "totalcost");
        for (JsonNode row : table.rows()) {
            if (!row.isArray() || row.isEmpty()) {
                continue;
            }
            if (statusIndex >= 0
                    && (row.size() <= statusIndex || !requiredStatus.equalsIgnoreCase(row.get(statusIndex).asText().trim()))) {
                continue;
            }
            int resolvedCostIndex = costIndex >= 0 ? costIndex : firstNumericIndex(row);
            int resolvedDateIndex = dateIndex >= 0 ? dateIndex : firstDateIndex(row);
            if (resolvedCostIndex < 0 || resolvedDateIndex < 0) {
                continue;
            }
            LocalDate date = parseDate(row.get(resolvedDateIndex));
            BigDecimal cost = decimal(row.get(resolvedCostIndex));
            if (date != null && cost != null) {
                result.add(new DailyCost(date, cost));
            }
        }
        return result;
    }

    private List<ServiceCost> parseServiceCosts(JsonNode response) {
        List<ServiceCost> result = new ArrayList<>();
        Table table = table(response);
        int serviceIndex = findColumn(table.columns(), "servicename");
        int costIndex = findColumn(table.columns(), "pretaxcost", "cost", "totalcost");
        for (JsonNode row : table.rows()) {
            if (!row.isArray() || row.isEmpty()) {
                continue;
            }
            int resolvedServiceIndex = serviceIndex >= 0 ? serviceIndex : row.size() - 1;
            int resolvedCostIndex = costIndex >= 0 ? costIndex : firstNumericIndex(row);
            if (resolvedServiceIndex < 0 || resolvedCostIndex < 0
                    || resolvedServiceIndex >= row.size() || resolvedCostIndex >= row.size()) {
                continue;
            }
            BigDecimal cost = decimal(row.get(resolvedCostIndex));
            String service = row.get(resolvedServiceIndex).isNull()
                    ? "Unknown service"
                    : row.get(resolvedServiceIndex).asText().trim();
            if (cost != null) {
                result.add(new ServiceCost(service.isBlank() ? "Unknown service" : service, cost));
            }
        }
        return result;
    }

    private Table table(JsonNode response) {
        JsonNode propertiesNode = response.path("properties");
        JsonNode tableNode = propertiesNode.path("tables").isArray() && !propertiesNode.path("tables").isEmpty()
                ? propertiesNode.path("tables").get(0)
                : propertiesNode;
        JsonNode columnsNode = tableNode.path("columns");
        JsonNode rowsNode = tableNode.path("rows");
        List<String> columns = new ArrayList<>();
        if (columnsNode.isArray()) {
            for (JsonNode column : columnsNode) {
                columns.add(column.path("name").asText("").toLowerCase(Locale.ROOT));
            }
        }
        List<JsonNode> rows = new ArrayList<>();
        if (rowsNode.isArray()) {
            for (JsonNode row : rowsNode) {
                rows.add(row);
            }
        }
        return new Table(columns, rows);
    }

    private int findColumn(List<String> columns, String... names) {
        for (String name : names) {
            int index = columns.indexOf(name);
            if (index >= 0) {
                return index;
            }
        }
        return -1;
    }

    private int firstNumericIndex(JsonNode row) {
        for (int i = 0; i < row.size(); i++) {
            if (decimal(row.get(i)) != null && parseDate(row.get(i)) == null) {
                return i;
            }
        }
        return -1;
    }

    private int firstDateIndex(JsonNode row) {
        for (int i = 0; i < row.size(); i++) {
            if (parseDate(row.get(i)) != null) {
                return i;
            }
        }
        return -1;
    }

    private LocalDate parseDate(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText().trim();
        try {
            if (value.matches("\\d{8}")) {
                return LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE);
            }
            if (value.length() >= 10) {
                return LocalDate.parse(value.substring(0, 10));
            }
        } catch (DateTimeParseException ignored) {
            return null;
        }
        return null;
    }

    private BigDecimal decimal(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        try {
            return new BigDecimal(node.asText().trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record AzureCostGuardData(
            List<DailyCost> actualCosts,
            List<DailyCost> forecastActualCosts,
            List<DailyCost> forecastCosts,
            List<ServiceCost> serviceCosts,
            BigDecimal monthlyBudget) {}

        record ForecastDailyCosts(List<DailyCost> actualCosts, List<DailyCost> forecastCosts) {}

    public record DailyCost(LocalDate date, BigDecimal cost) {}

    public record ServiceCost(String serviceName, BigDecimal cost) {}

    private record Table(List<String> columns, List<JsonNode> rows) {}
}