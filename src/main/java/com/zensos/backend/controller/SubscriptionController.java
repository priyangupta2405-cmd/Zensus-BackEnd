package com.zensos.backend.controller;

import com.zensos.backend.dto.SubscriptionNamesResponse;
import com.zensos.backend.entity.SubscriptionDetails;
import com.zensos.backend.repository.SubscriptionDetailsRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionDetailsRepository subscriptionDetailsRepository;

    public SubscriptionController(SubscriptionDetailsRepository subscriptionDetailsRepository) {
        this.subscriptionDetailsRepository = subscriptionDetailsRepository;
    }

    @GetMapping
    public SubscriptionNamesResponse list() {
        List<String> names = subscriptionDetailsRepository.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(SubscriptionDetails::getName)
                .toList();
        return new SubscriptionNamesResponse(names);
    }
}