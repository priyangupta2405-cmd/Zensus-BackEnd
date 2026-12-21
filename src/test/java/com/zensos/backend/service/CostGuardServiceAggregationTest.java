package com.zensos.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class CostGuardServiceAggregationTest {

    @Test
    void predictionUsesCompletedDayAverageAndAddsOnlyRemainingTodaySpend() {
        CostGuardService service = new CostGuardService(null, null, null, null, null, null);
        LocalDate today = LocalDate.of(2026, 12, 21);
        AzureCostGuardClient.AzureCostGuardData data = new AzureCostGuardClient.AzureCostGuardData(
                List.of(
                        new AzureCostGuardClient.DailyCost(LocalDate.of(2026, 12, 19), new BigDecimal("100")),
                        new AzureCostGuardClient.DailyCost(LocalDate.of(2026, 12, 20), new BigDecimal("200")),
                        new AzureCostGuardClient.DailyCost(today, new BigDecimal("50"))),
                List.of(
                        new AzureCostGuardClient.DailyCost(LocalDate.of(2026, 12, 19), new BigDecimal("100")),
                        new AzureCostGuardClient.DailyCost(LocalDate.of(2026, 12, 20), new BigDecimal("200")),
                        new AzureCostGuardClient.DailyCost(today, new BigDecimal("50"))),
                List.of(
                        new AzureCostGuardClient.DailyCost(today, new BigDecimal("75")),
                        new AzureCostGuardClient.DailyCost(today.plusDays(1), new BigDecimal("125"))),
                List.of(),
                new BigDecimal("1000"));

        CostGuardService.Aggregates result = service.aggregate(data, today, YearMonth.of(2026, 12));

        // MTD 350 / 3 Actual dates gives 116.66666667 per day; 11 days remain including today.
        // The script's baseline and recent forecasts are both 350 + (116.66666667 * 11).
        assertEquals(0, new BigDecimal("1633.33333337").compareTo(result.zenAiOpsPrediction()));
        assertEquals("STABLE", result.trendDirection());
        // Completed actuals 300 + today's and tomorrow's forecast rows.
        assertEquals(0, new BigDecimal("500").compareTo(result.azureForecast()));
    }
}
