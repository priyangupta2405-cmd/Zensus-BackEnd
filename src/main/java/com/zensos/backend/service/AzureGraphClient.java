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
public class AzureGraphClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(AzureGraphClient.class);
    private static final String ORGANIZATION_URL =
            "https://graph.microsoft.com/v1.0/organization"
                    + "?$select=id,displayName,verifiedDomains,country,countryLetterCode,state,city,street,postalCode";

    private final RestClient restClient;

    public AzureGraphClient(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public Map<String, Object> getOrganization(String accessToken) {
        String token = accessToken == null ? "" : accessToken.trim();
        if (token.isEmpty()) {
            return errorResult("Access token is required");
        }
        try {
            String body = restClient
                    .get()
                    .uri(ORGANIZATION_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .body(String.class);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("message", "Organization loaded from Microsoft Graph.");
            result.put("resultJson", body == null ? "{}" : body);
            return result;
        } catch (RestClientResponseException ex) {
            LOGGER.warn("Microsoft Graph organization request failed (HTTP {})", ex.getStatusCode().value());
            String message = ex.getResponseBodyAsString();
            if (message == null || message.isBlank()) {
                message = "Microsoft Graph organization request failed (HTTP " + ex.getStatusCode().value() + ").";
            }
            return errorResult(message.trim());
        } catch (Exception ex) {
            LOGGER.warn("Microsoft Graph organization request failed");
            return errorResult("Unable to reach Microsoft Graph.");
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