package com.zensos.backend.controller;

import com.zensos.backend.dto.AcceptInviteRequest;
import com.zensos.backend.dto.ApiResponse;
import com.zensos.backend.dto.AssignProjectAccessRequest;
import com.zensos.backend.dto.CreateProjectRequest;
import com.zensos.backend.dto.InviteMemberRequest;
import com.zensos.backend.dto.OrgListResponse;
import com.zensos.backend.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orgs")
public class OrganizationController {

    private final TenantService tenantService;

    public OrganizationController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping("/invites")
    public ResponseEntity<ApiResponse> invite(@Valid @RequestBody InviteMemberRequest request) {
        ApiResponse response = tenantService.inviteMember(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/invites/accept")
    public ResponseEntity<ApiResponse> acceptInvite(@Valid @RequestBody AcceptInviteRequest request) {
        ApiResponse response = tenantService.acceptInvite(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/{organizationId}/members")
    public ResponseEntity<OrgListResponse> members(
            @PathVariable Long organizationId, @RequestParam String email) {
        OrgListResponse response = tenantService.listMembers(organizationId, email);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/projects")
    public ResponseEntity<ApiResponse> createProject(@Valid @RequestBody CreateProjectRequest request) {
        ApiResponse response = tenantService.createProject(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/projects/access")
    public ResponseEntity<ApiResponse> assignAccess(@Valid @RequestBody AssignProjectAccessRequest request) {
        ApiResponse response = tenantService.assignProjectAccess(request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/{organizationId}/projects")
    public ResponseEntity<OrgListResponse> projects(
            @PathVariable Long organizationId, @RequestParam String email) {
        OrgListResponse response = tenantService.listProjects(organizationId, email);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }
}
