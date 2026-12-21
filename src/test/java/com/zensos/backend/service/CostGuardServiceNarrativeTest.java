package com.zensos.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CostGuardServiceNarrativeTest {

    @Test
    void recommendedActionUsesTopServiceAndIndianGroupedCost() {
        assertEquals(
                "Review Storage utilization. At ₹63,056 month-to-date, Storage is the single largest driver of the projected overrun and the first place to look for right-sizing or scaling savings.",
                CostGuardService.recommendedAction("Storage", new BigDecimal("63056.49")));
    }

    @Test
    void trendSummaryUsesFivePercentDirectionThresholds() {
        assertEquals(
                "Daily spend is running above the trailing 7-day average, putting upward pressure on the month-end projection.",
                CostGuardService.trendSummary(new BigDecimal("5.01")));
        assertEquals(
                "Daily spend is running below the trailing 7-day average, easing pressure on the month-end projection.",
                CostGuardService.trendSummary(new BigDecimal("-5.01")));
        assertEquals(
                "Daily spend is stable relative to the trailing 7-day average.",
                CostGuardService.trendSummary(new BigDecimal("2.00")));
    }

    @Test
    void riskMessageReportsOverrunOrWithinBudget() {
        assertEquals(
                "Current trajectory is projected to close the month ₹47,735 over budget.",
                CostGuardService.riskMessage(new BigDecimal("47735.40")));
        assertEquals(
                "Current trajectory is projected to stay within the monthly budget.",
                CostGuardService.riskMessage(new BigDecimal("-1.00")));
    }
}
