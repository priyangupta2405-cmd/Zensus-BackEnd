package com.zensos.backend.controller;

import com.zensos.backend.dto.AzureSubscriptionsRequest;
import com.zensos.backend.dto.AzureSubscriptionsResponse;
import com.zensos.backend.dto.AzureTestConnectionRequest;
import com.zensos.backend.dto.AzureTestConnectionResponse;
import com.zensos.backend.service.AzureConnectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orgs/azure")
public class AzureConnectionController {

    private final AzureConnectionService azureConnectionService;

    public AzureConnectionController(AzureConnectionService azureConnectionService) {
        this.azureConnectionService = azureConnectionService;
    }

    @PostMapping("/test-connection")
    public ResponseEntity<AzureTestConnectionResponse> testConnection(
            @Valid @RequestBody AzureTestConnectionRequest request) {
        AzureTestConnectionResponse response = azureConnectionService.testConnection(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/subscriptions")
    public ResponseEntity<AzureSubscriptionsResponse> subscriptions(
            @Valid @RequestBody AzureSubscriptionsRequest request) {
        AzureSubscriptionsResponse response = azureConnectionService.listSubscriptions(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/organization")
    public ResponseEntity<AzureSubscriptionsResponse> organization(
            @Valid @RequestBody AzureSubscriptionsRequest request) {
        AzureSubscriptionsResponse response = azureConnectionService.getGraphOrganization(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }
}