package com.zensos.backend.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GoogleTokenVerifier {

    private static final String TOKEN_INFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private final ObjectMapper objectMapper;
    private final Set<String> allowedAudiences;
    private final HttpClient httpClient;

    public GoogleTokenVerifier(
            ObjectMapper objectMapper,
            @Value("${app.google.client-ids:}") String clientIds) {
        this.objectMapper = objectMapper;
        this.allowedAudiences = Arrays.stream(clientIds.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toSet());
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public GoogleIdentity read(String idToken) {
        String token = idToken == null ? "" : idToken.trim();
        if (token.isEmpty() || token.length() > 8000) {
            throw new InvalidGoogleTokenException("Google token is invalid");
        }

        JsonNode payload = fetchPayload(token);
        if (payload.hasNonNull("error")) {
            throw new InvalidGoogleTokenException("Google token is invalid");
        }

        String issuer = text(payload, "iss");
        if (!issuer.equals("accounts.google.com") && !issuer.equals("https://accounts.google.com")) {
            throw new InvalidGoogleTokenException("Google token is invalid");
        }

        if (!allowedAudiences.isEmpty() && !allowedAudiences.contains(text(payload, "aud"))) {
            throw new InvalidGoogleTokenException("Google token is invalid");
        }

        if (!isEmailVerified(payload)) {
            throw new InvalidGoogleTokenException("Google account email is not verified");
        }

        String email = text(payload, "email").trim().toLowerCase();
        if (email.isEmpty() || !email.contains("@") || email.length() > 100) {
            throw new InvalidGoogleTokenException("Google account did not include an email");
        }

        return new GoogleIdentity(email, displayName(payload, email));
    }

    private JsonNode fetchPayload(String token) {
        String encoded = URLEncoder.encode(token, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(TOKEN_INFO_URL + encoded))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new InvalidGoogleTokenException("Google token is invalid");
            }
            return objectMapper.readTree(response.body());
        } catch (InvalidGoogleTokenException ex) {
            throw ex;
        } catch (JacksonException ex) {
            throw new InvalidGoogleTokenException("Google token is invalid");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new InvalidGoogleTokenException("Unable to verify the Google token");
        } catch (IOException ex) {
            throw new InvalidGoogleTokenException("Unable to verify the Google token");
        }
    }

    private String displayName(JsonNode payload, String email) {
        String name = text(payload, "name");
        if (name.isBlank()) {
            name = text(payload, "given_name");
        }
        if (name.isBlank()) {
            name = email.substring(0, email.indexOf('@'));
        }
        name = name.trim();
        if (name.isEmpty()) {
            name = "User";
        }
        return name.length() > 100 ? name.substring(0, 100) : name;
    }

    private boolean isEmailVerified(JsonNode payload) {
        JsonNode verified = payload.get("email_verified");
        if (verified == null || verified.isNull()) {
            return false;
        }
        if (verified.isBoolean()) {
            return verified.asBoolean();
        }
        return "true".equalsIgnoreCase(verified.asText());
    }

    private String text(JsonNode payload, String field) {
        JsonNode node = payload.get(field);
        if (node == null || node.isNull()) {
            return "";
        }
        return node.asText("");
    }
}
