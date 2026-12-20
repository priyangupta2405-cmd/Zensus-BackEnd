package com.zensos.backend.service;

import com.zensos.backend.dto.AzureSubscriptionsRequest;
import com.zensos.backend.dto.AzureSubscriptionsResponse;
import com.zensos.backend.dto.AzureTestConnectionRequest;
import com.zensos.backend.dto.AzureTestConnectionResponse;
import com.zensos.backend.entity.OrganizationUser;
import com.zensos.backend.entity.User;
import com.zensos.backend.repository.OrganizationUserRepository;
import com.zensos.backend.repository.UserRepository;
import com.zensos.backend.security.SecretProtectionService;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AzureConnectionService {

    private final UserRepository userRepository;
    private final OrganizationUserRepository organizationUserRepository;
    private final AzureMicrosoftTokenClient azureMicrosoftTokenClient;
    private final AzureManagementClient azureManagementClient;
    private final AzureGraphClient azureGraphClient;
    private final SecretProtectionService secretProtectionService;
    private final TenantService tenantService;

    public AzureConnectionService(
            UserRepository userRepository,
            OrganizationUserRepository organizationUserRepository,
            AzureMicrosoftTokenClient azureMicrosoftTokenClient,
            AzureManagementClient azureManagementClient,
            AzureGraphClient azureGraphClient,
            SecretProtectionService secretProtectionService,
            TenantService tenantService) {
        this.userRepository = userRepository;
        this.organizationUserRepository = organizationUserRepository;
        this.azureMicrosoftTokenClient = azureMicrosoftTokenClient;
        this.azureManagementClient = azureManagementClient;
        this.azureGraphClient = azureGraphClient;
        this.secretProtectionService = secretProtectionService;
        this.tenantService = tenantService;
    }

    @Transactional
    public AzureTestConnectionResponse testConnection(AzureTestConnectionRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            return AzureTestConnectionResponse.error("User account was not found");
        }
        OrganizationUser membership = organizationUserRepository
                .findByOrganizationIdAndUserId(request.getOrganizationId(), user.getId())
                .orElse(null);
        if (membership == null || !"active".equalsIgnoreCase(membership.getStatus())) {
            return AzureTestConnectionResponse.error("You are not an active member of this organization");
        }

        boolean saveOnSuccess = false;
        String tenantId;
        String clientId;
        String clientSecret;

        if (request.isUseStoredCredentials()) {
            if (!hasStoredAzureCredentials(membership)) {
                return AzureTestConnectionResponse.error(
                        "Azure credentials are not configured. Enter Tenant ID, Client ID, and Client Secret.");
            }
            tenantId = membership.getTenantId();
            clientId = membership.getClientId();
            clientSecret = secretProtectionService.decrypt(membership.getClientSecret());
        } else {
            tenantId = trimToNull(request.getTenantId());
            clientId = trimToNull(request.getClientId());
            clientSecret = trimToNull(request.getClientSecret());
            if (tenantId == null) {
                return AzureTestConnectionResponse.error("Tenant ID is required");
            }
            if (clientId == null) {
                return AzureTestConnectionResponse.error("Client ID is required");
            }
            if (clientSecret == null) {
                return AzureTestConnectionResponse.error("Client Secret is required");
            }
            saveOnSuccess = true;
        }

        Map<String, Object> tokenResult =
                azureMicrosoftTokenClient.requestClientCredentialsToken(tenantId, clientId, clientSecret);
        boolean success = Boolean.TRUE.equals(tokenResult.get("success"));
        if (!success) {
            Object message = tokenResult.get("message");
            return AzureTestConnectionResponse.error(message == null ? "Azure connection failed" : message.toString());
        }

        if (saveOnSuccess) {
            membership.setTenantId(tenantId);
            membership.setClientId(clientId);
            membership.setClientSecret(secretProtectionService.encrypt(clientSecret));
            organizationUserRepository.save(membership);
        }

        tenantService.attachMemberships(user);
        String accessToken = tokenResult.get("accessToken") == null ? "" : tokenResult.get("accessToken").toString();
        String message = tokenResult.get("message") == null
                ? "Azure connection established successfully."
                : tokenResult.get("message").toString();
        return AzureTestConnectionResponse.ok(message, accessToken, user);
    }

    @Transactional(readOnly = true)
    public AzureSubscriptionsResponse listSubscriptions(AzureSubscriptionsRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            return AzureSubscriptionsResponse.error("User account was not found");
        }
        OrganizationUser membership = organizationUserRepository
                .findByOrganizationIdAndUserId(request.getOrganizationId(), user.getId())
                .orElse(null);
        if (membership == null || !"active".equalsIgnoreCase(membership.getStatus())) {
            return AzureSubscriptionsResponse.error("You are not an active member of this organization");
        }
        String accessToken = request.getAccessToken();
        if (request.isUseStoredCredentials()) {
            if (!hasStoredAzureCredentials(membership)) {
                return AzureSubscriptionsResponse.error("Azure credentials are not configured.");
            }
            Map<String, Object> tokenResult = azureMicrosoftTokenClient.requestClientCredentialsToken(
                    membership.getTenantId(),
                    membership.getClientId(),
                    secretProtectionService.decrypt(membership.getClientSecret()),
                    AzureMicrosoftTokenClient.MANAGEMENT_SCOPE);
            if (!Boolean.TRUE.equals(tokenResult.get("success"))) {
                Object message = tokenResult.get("message");
                return AzureSubscriptionsResponse.error(
                        message == null ? "Unable to refresh Azure Management token" : message.toString());
            }
            accessToken = tokenResult.get("accessToken") == null
                    ? ""
                    : tokenResult.get("accessToken").toString();
        } else if (accessToken == null || accessToken.isBlank()) {
            return AzureSubscriptionsResponse.error("Access token is required");
        }

        Map<String, Object> azureResult = azureManagementClient.listSubscriptions(accessToken);
        boolean success = Boolean.TRUE.equals(azureResult.get("success"));
        if (!success) {
            Object message = azureResult.get("message");
            return AzureSubscriptionsResponse.error(message == null ? "Azure request failed" : message.toString());
        }
        String resultJson = azureResult.get("resultJson") == null ? "{}" : azureResult.get("resultJson").toString();
        String message = azureResult.get("message") == null ? "Subscriptions loaded." : azureResult.get("message").toString();
        return AzureSubscriptionsResponse.ok(message, resultJson);
    }

    @Transactional(readOnly = true)
    public AzureSubscriptionsResponse getGraphOrganization(AzureSubscriptionsRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            return AzureSubscriptionsResponse.error("User account was not found");
        }
        OrganizationUser membership = organizationUserRepository
                .findByOrganizationIdAndUserId(request.getOrganizationId(), user.getId())
                .orElse(null);
        if (membership == null || !"active".equalsIgnoreCase(membership.getStatus())) {
            return AzureSubscriptionsResponse.error("You are not an active member of this organization");
        }
        String accessToken = request.getAccessToken();
        if (request.isUseStoredCredentials()) {
            if (!hasStoredAzureCredentials(membership)) {
                return AzureSubscriptionsResponse.error("Azure credentials are not configured.");
            }
            Map<String, Object> tokenResult = azureMicrosoftTokenClient.requestClientCredentialsToken(
                    membership.getTenantId(),
                    membership.getClientId(),
                    secretProtectionService.decrypt(membership.getClientSecret()));
            if (!Boolean.TRUE.equals(tokenResult.get("success"))) {
                Object message = tokenResult.get("message");
                return AzureSubscriptionsResponse.error(
                        message == null ? "Unable to refresh Azure token" : message.toString());
            }
            accessToken = tokenResult.get("accessToken") == null ? "" : tokenResult.get("accessToken").toString();
        } else if (accessToken == null || accessToken.isBlank()) {
            return AzureSubscriptionsResponse.error("Access token is required");
        }
        Map<String, Object> graphResult = azureGraphClient.getOrganization(accessToken);
        boolean success = Boolean.TRUE.equals(graphResult.get("success"));
        if (!success) {
            Object message = graphResult.get("message");
            return AzureSubscriptionsResponse.error(message == null ? "Graph request failed" : message.toString());
        }
        String resultJson = graphResult.get("resultJson") == null ? "{}" : graphResult.get("resultJson").toString();
        String message =
                graphResult.get("message") == null ? "Organization loaded." : graphResult.get("message").toString();
        return AzureSubscriptionsResponse.ok(message, resultJson);
    }

    static boolean hasStoredAzureCredentials(OrganizationUser membership) {
        return isNotBlank(membership.getTenantId())
                && isNotBlank(membership.getClientId())
                && isNotBlank(membership.getClientSecret());
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}