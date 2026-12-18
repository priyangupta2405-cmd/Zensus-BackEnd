package com.zensos.backend.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class AzureMicrosoftTokenClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(AzureMicrosoftTokenClient.class);
    public static final String GRAPH_SCOPE = "https://graph.microsoft.com/.default";
    public static final String MANAGEMENT_SCOPE = "https://management.azure.com/.default";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AzureMicrosoftTokenClient(RestClient.Builder restClientBuilder, ObjectMapper objectMapper) {
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> requestClientCredentialsToken(String tenantId, String clientId, String clientSecret) {
        return requestClientCredentialsToken(tenantId, clientId, clientSecret, GRAPH_SCOPE);
    }

    public Map<String, Object> requestClientCredentialsToken(
            String tenantId, String clientId, String clientSecret, String scope) {
        String sanitizedTenant = tenantId == null ? "" : tenantId.trim();
        if (sanitizedTenant.isEmpty()) {
            return errorResult("Tenant ID is required");
        }
        String url = "https://login.microsoftonline.com/" + sanitizedTenant + "/oauth2/v2.0/token";

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId == null ? "" : clientId.trim());
        form.add("scope", scope == null || scope.isBlank() ? GRAPH_SCOPE : scope);
        form.add("client_secret", clientSecret == null ? "" : clientSecret);
        form.add("grant_type", "client_credentials");

        try {
            String body = restClient
                    .post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            return parseSuccess(body);
        } catch (RestClientResponseException ex) {
            LOGGER.warn(
                    "Azure token request failed for tenant {} (HTTP {})",
                    sanitizedTenant,
                    ex.getStatusCode().value());
            return parseMicrosoftError(ex.getResponseBodyAsString(), ex.getStatusCode().value());
        } catch (Exception ex) {
            LOGGER.warn("Azure token request failed for tenant {}", sanitizedTenant);
            return errorResult("Unable to reach Microsoft login. Check your network and tenant ID.");
        }
    }

    private Map<String, Object> parseSuccess(String body) {
        try {
            JsonNode json = objectMapper.readTree(body == null ? "{}" : body);
            JsonNode tokenNode = json.path("access_token");
            String accessToken = tokenNode.isMissingNode() || tokenNode.isNull() ? null : tokenNode.asText();
            if (accessToken == null || accessToken.isBlank()) {
                return errorResult("Microsoft token response did not include an access token.");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("message", "Azure connection established successfully.");
            result.put("accessToken", accessToken);
            return result;
        } catch (Exception ex) {
            return errorResult("Unexpected Microsoft token response.");
        }
    }

    private Map<String, Object> parseMicrosoftError(String body, int statusCode) {
        String message = "Microsoft token request failed (HTTP " + statusCode + ").";
        try {
            JsonNode json = objectMapper.readTree(body == null ? "{}" : body);
            JsonNode descriptionNode = json.path("error_description");
            JsonNode errorNode = json.path("error");
            String description =
                    descriptionNode.isMissingNode() || descriptionNode.isNull() ? null : descriptionNode.asText();
            String error = errorNode.isMissingNode() || errorNode.isNull() ? null : errorNode.asText();
            if (description != null && !description.isBlank()) {
                message = description.trim();
            } else if (error != null && !error.isBlank()) {
                message = error.trim();
            }
        } catch (Exception ignored) {
            // keep generic message
        }
        return errorResult(message);
    }

    private Map<String, Object> errorResult(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", message);
        result.put("accessToken", null);
        return result;
    }
}