package com.zensos.backend.service;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class AzureManagementClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(AzureManagementClient.class);
    private static final String SUBSCRIPTIONS_URL =
            "https://management.azure.com/subscriptions?api-version=2022-12-01";

    private final RestClient restClient;

    public AzureManagementClient(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public Map<String, Object> listSubscriptions(String accessToken) {
        String token = accessToken == null ? "" : accessToken.trim();
        if (token.isEmpty()) {
            return errorResult("Access token is required");
        }
        try {
            String body = restClient
                    .get()
                    .uri(SUBSCRIPTIONS_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .body(String.class);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("message", "Subscriptions loaded from Azure.");
            result.put("resultJson", body == null ? "{}" : body);
            return result;
        } catch (RestClientResponseException ex) {
            LOGGER.warn("Azure subscriptions request failed (HTTP {})", ex.getStatusCode().value());
            String message = ex.getResponseBodyAsString();
            if (message == null || message.isBlank()) {
                message = "Azure subscriptions request failed (HTTP " + ex.getStatusCode().value() + ").";
            }
            return errorResult(message.trim());
        } catch (Exception ex) {
            LOGGER.warn("Azure subscriptions request failed");
            return errorResult("Unable to reach Azure Management API.");
        }
    }

    private Map<String, Object> errorResult(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", message);
        result.put("resultJson", null);
        return result;
    }
}