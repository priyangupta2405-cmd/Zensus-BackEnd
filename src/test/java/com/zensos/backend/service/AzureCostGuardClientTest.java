package com.zensos.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class AzureCostGuardClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AzureCostGuardClient client = new AzureCostGuardClient(
            RestClient.builder(), null, null, objectMapper);

    @Test
    void forecastParserSeparatesActualAndForecastRows() throws Exception {
        JsonNode response = objectMapper.readTree("""
                {
                  "properties": {
                    "columns": [
                      {"name": "PreTaxCost"},
                      {"name": "UsageDate"},
                      {"name": "CostStatus"},
                      {"name": "Currency"}
                    ],
                    "rows": [
                      [282.50, 20261221, "Actual", "INR"],
                      [5442.38, 20261221, "Forecast", "INR"],
                      [5729.62, 20261222, "Forecast", "INR"]
                    ]
                  }
                }
                """);

        AzureCostGuardClient.ForecastDailyCosts forecast = client.parseForecastCosts(response);

        assertEquals(1, forecast.actualCosts().size());
        assertEquals(LocalDate.of(2026, 12, 21), forecast.actualCosts().get(0).date());
        assertEquals(0, new BigDecimal("282.50").compareTo(forecast.actualCosts().get(0).cost()));
        assertEquals(2, forecast.forecastCosts().size());
        assertEquals(LocalDate.of(2026, 12, 21), forecast.forecastCosts().get(0).date());
        assertEquals(0, new BigDecimal("5442.38").compareTo(forecast.forecastCosts().get(0).cost()));
        assertEquals(LocalDate.of(2026, 12, 22), forecast.forecastCosts().get(1).date());
    }

    @Test
    void forecastParserRequiresCostStatus() throws Exception {
        JsonNode response = objectMapper.readTree("""
                {
                  "properties": {
                    "columns": [
                      {"name": "PreTaxCost"},
                      {"name": "UsageDate"}
                    ],
                    "rows": [[100.0, 20261221]]
                  }
                }
                """);

        assertThrows(CostGuardSyncException.class, () -> client.parseForecastCosts(response));
    }
}
