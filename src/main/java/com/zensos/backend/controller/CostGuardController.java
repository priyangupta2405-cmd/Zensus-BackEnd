package com.zensos.backend.controller;

import com.zensos.backend.entity.ReportSnapshot;
import com.zensos.backend.service.CostGuardService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/reports/cost-guard")
public class CostGuardController {

    private final CostGuardService costGuardService;

    public CostGuardController(CostGuardService costGuardService) {
        this.costGuardService = costGuardService;
    }

    @GetMapping
    public ResponseEntity<ReportSnapshot> getLatest(
            @RequestParam @Positive Long organizationId,
            @RequestParam @NotBlank String email,
            @RequestParam @NotBlank String subscriptionId) {
        return ResponseEntity.of(costGuardService.getLatest(organizationId, email, subscriptionId));
    }

    @PostMapping("/sync")
    public ReportSnapshot sync(
            @RequestParam @Positive Long organizationId,
            @RequestParam @NotBlank String email,
            @RequestParam @NotBlank String subscriptionId) {
        return costGuardService.sync(organizationId, email, subscriptionId);
    }
}