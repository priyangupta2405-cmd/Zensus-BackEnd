package com.zensos.backend.service;

import com.zensos.backend.dto.AcceptInviteRequest;
import com.zensos.backend.dto.ApiResponse;
import com.zensos.backend.dto.AssignProjectAccessRequest;
import com.zensos.backend.dto.CreateProjectRequest;
import com.zensos.backend.dto.InviteMemberRequest;
import com.zensos.backend.dto.MemberResponse;
import com.zensos.backend.dto.OrgListResponse;
import com.zensos.backend.dto.OrganizationMembershipResponse;
import com.zensos.backend.dto.ProjectAccessResponse;
import com.zensos.backend.dto.SubscriptionSummaryResponse;
import com.zensos.backend.entity.DashboardAccess;
import com.zensos.backend.entity.Organization;
import com.zensos.backend.entity.OrganizationInvite;
import com.zensos.backend.entity.OrganizationSubscription;
import com.zensos.backend.entity.OrganizationUser;
import com.zensos.backend.entity.Project;
import com.zensos.backend.entity.ProjectMember;
import com.zensos.backend.entity.SubscriptionDetails;
import com.zensos.backend.entity.User;
import com.zensos.backend.repository.DashboardAccessRepository;
import com.zensos.backend.repository.OrganizationInviteRepository;
import com.zensos.backend.repository.OrganizationRepository;
import com.zensos.backend.repository.OrganizationSubscriptionRepository;
import com.zensos.backend.repository.OrganizationUserRepository;
import com.zensos.backend.repository.ProjectMemberRepository;
import com.zensos.backend.repository.ProjectRepository;
import com.zensos.backend.repository.SubscriptionDetailsRepository;
import com.zensos.backend.repository.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int INVITE_TTL_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    private final OrganizationRepository organizationRepository;
    private final OrganizationUserRepository organizationUserRepository;
    private final OrganizationSubscriptionRepository organizationSubscriptionRepository;
    private final OrganizationInviteRepository organizationInviteRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final DashboardAccessRepository dashboardAccessRepository;
    private final SubscriptionDetailsRepository subscriptionDetailsRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final VerificationEmailService verificationEmailService;
    private final SecureRandom secureRandom = new SecureRandom();

    public TenantService(
            OrganizationRepository organizationRepository,
            OrganizationUserRepository organizationUserRepository,
            OrganizationSubscriptionRepository organizationSubscriptionRepository,
            OrganizationInviteRepository organizationInviteRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            DashboardAccessRepository dashboardAccessRepository,
            SubscriptionDetailsRepository subscriptionDetailsRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            VerificationEmailService verificationEmailService) {
        this.organizationRepository = organizationRepository;
        this.organizationUserRepository = organizationUserRepository;
        this.organizationSubscriptionRepository = organizationSubscriptionRepository;
        this.organizationInviteRepository = organizationInviteRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.dashboardAccessRepository = dashboardAccessRepository;
        this.subscriptionDetailsRepository = subscriptionDetailsRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.verificationEmailService = verificationEmailService;
    }

    @Transactional
    public Organization provisionOwnerOrganization(
            User owner, String organizationName, String employeeId, SubscriptionDetails plan, LocalDateTime now) {
        Organization organization = new Organization();
        organization.setName(resolveOrganizationName(organizationName, owner));
        organization.setStatus("active");
        organization.setOwnerUserId(owner.getId());
        organization.setCreatedAt(now);
        organization = organizationRepository.save(organization);

        OrganizationUser membership = new OrganizationUser();
        membership.setOrganizationId(organization.getId());
        membership.setUserId(owner.getId());
        membership.setRole("owner");
        membership.setStatus("active");
        membership.setEmployeeId(blankToNull(employeeId));
        membership.setJoinedAt(now);
        organizationUserRepository.save(membership);

        if (plan != null) {
            createSubscription(organization.getId(), plan, now, 1);
        }
        return organization;
    }

    @Transactional
    public void ensurePersonalWorkspace(User user, LocalDateTime now) {
        List<OrganizationUser> memberships =
                organizationUserRepository.findByUserIdAndStatusOrderByJoinedAtAsc(user.getId(), "active");
        if (!memberships.isEmpty()) {
            return;
        }
        SubscriptionDetails trial = subscriptionDetailsRepository.findByCode("TRIAL").orElse(null);
        provisionOwnerOrganization(user, null, null, trial, now);
    }

    @Transactional(readOnly = true)
    public void attachMemberships(User user) {
        List<OrganizationUser> memberships =
                organizationUserRepository.findByUserIdAndStatusOrderByJoinedAtAsc(user.getId(), "active");
        List<OrganizationMembershipResponse> responses = new ArrayList<>();
        for (OrganizationUser membership : memberships) {
            Organization organization = organizationRepository.findById(membership.getOrganizationId()).orElse(null);
            if (organization == null) {
                continue;
            }
            OrganizationMembershipResponse response = new OrganizationMembershipResponse();
            response.setOrganizationId(organization.getId());
            response.setOrganizationName(organization.getName());
            response.setRole(membership.getRole());
            response.setStatus(membership.getStatus());
            response.setEmployeeId(membership.getEmployeeId());
            response.setTenantId(membership.getTenantId());
            response.setClientId(membership.getClientId());
            response.setAzureConfigured(AzureConnectionService.hasStoredAzureCredentials(membership));
            response.setSubscription(toSubscriptionSummary(organization.getId()));
            response.setProjects(projectsForUserInOrg(user.getId(), organization));
            responses.add(response);
        }
        user.setMemberships(responses);
        if (!responses.isEmpty()) {
            OrganizationMembershipResponse primary = responses.get(0);
            user.setPrimaryOrganizationId(primary.getOrganizationId());
            user.setPrimaryOrganizationName(primary.getOrganizationName());
            user.setPrimaryRole(primary.getRole());
            if (primary.getSubscription() != null) {
                user.setSubscriptionType(primary.getSubscription().getPlanCode());
                user.setSubscriptionEndAt(formatDate(primary.getSubscription().getEndedAt()));
                user.setSubscriptionCreatedAt(formatDate(primary.getSubscription().getStartedAt()));
                user.setSubscriptionUpdatedAt(formatDate(primary.getSubscription().getEndedAt()));
            }
        }
    }

    public String loginMessage(User user) {
        List<OrganizationMembershipResponse> memberships = user.getMemberships();
        if (memberships == null || memberships.isEmpty()) {
            return "Login successful";
        }
        boolean anyActive = false;
        boolean anyExpired = false;
        LocalDateTime now = LocalDateTime.now();
        for (OrganizationMembershipResponse membership : memberships) {
            SubscriptionSummaryResponse subscription = membership.getSubscription();
            if (subscription == null) {
                continue;
            }
            LocalDateTime endedAt = subscription.getEndedAt();
            if (endedAt != null && now.isAfter(endedAt)) {
                anyExpired = true;
                continue;
            }
            if ("active".equalsIgnoreCase(subscription.getStatus()) || endedAt == null || !now.isAfter(endedAt)) {
                anyActive = true;
            }
        }
        if (!anyActive && anyExpired) {
            return "Your subscription has ended";
        }
        return "Login successful";
    }

    @Transactional
    public ApiResponse inviteMember(InviteMemberRequest request) {
        User inviter = requireUser(request.getInvitedByEmail());
        if (inviter == null) {
            return ApiResponse.error("Inviter account was not found");
        }
        OrganizationUser inviterMembership = requireAdmin(
                request.getOrganizationId(), inviter.getId());
        if (inviterMembership == null) {
            return ApiResponse.error("Only an organization owner or admin can invite members");
        }
        OrganizationSubscription subscription = organizationSubscriptionRepository
                .findFirstByOrganizationIdOrderByStartedAtDescIdDesc(request.getOrganizationId())
                .orElse(null);
        if (subscription == null) {
            return ApiResponse.error("This organization has no subscription");
        }
        if (isExpired(subscription)) {
            return ApiResponse.error("The organization subscription has ended");
        }
        int seatsAssigned = subscription.getSeatsAssigned() == null ? 0 : subscription.getSeatsAssigned();
        int seatsUsed = subscription.getSeatsUsed() == null ? 0 : subscription.getSeatsUsed();
        if (seatsUsed >= seatsAssigned) {
            return ApiResponse.error("All seats are already used for this subscription");
        }

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String role = normalizeMemberRole(request.getRole());
        User existingMember = userRepository.findByEmailId(email).orElse(null);
        if (existingMember != null
                && organizationUserRepository
                        .findByOrganizationIdAndUserId(request.getOrganizationId(), existingMember.getId())
                        .isPresent()) {
            return ApiResponse.error("That user is already a member of this organization");
        }

        OrganizationInvite invite = organizationInviteRepository
                .findFirstByOrganizationIdAndEmailAndStatusOrderByCreatedAtDescIdDesc(
                        request.getOrganizationId(), email, "pending")
                .orElse(null);
        if (invite != null && invite.getSentAt() != null
                && invite.getSentAt().plusSeconds(RESEND_COOLDOWN_SECONDS).isAfter(LocalDateTime.now())) {
            return ApiResponse.ok("Enter the invite code we already sent to that email");
        }
        if (invite == null) {
            invite = new OrganizationInvite();
            invite.setOrganizationId(request.getOrganizationId());
            invite.setEmail(email);
            invite.setCreatedAt(LocalDateTime.now());
        }
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        invite.setRole(role);
        invite.setTokenHash(passwordEncoder.encode(code));
        invite.setExpiresAt(LocalDateTime.now().plusMinutes(INVITE_TTL_MINUTES));
        invite.setInvitedByUserId(inviter.getId());
        invite.setStatus("pending");
        invite.setSentAt(LocalDateTime.now());
        invite.setAttempts(0);
        organizationInviteRepository.save(invite);
        Organization organization = organizationRepository.findById(request.getOrganizationId()).orElse(null);
        String orgName = organization == null ? "the organization" : organization.getName();
        verificationEmailService.sendInviteCode(email, code, orgName);
        return ApiResponse.ok("Invite code sent to " + email);
    }

    @Transactional
    public ApiResponse acceptInvite(AcceptInviteRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        OrganizationInvite invite = organizationInviteRepository
                .findFirstByEmailAndStatusOrderByCreatedAtDescIdDesc(email, "pending")
                .orElse(null);
        if (invite == null) {
            return ApiResponse.error("No pending invite was found for that email");
        }
        if (invite.getExpiresAt() == null || invite.getExpiresAt().isBefore(LocalDateTime.now())) {
            invite.setStatus("expired");
            organizationInviteRepository.save(invite);
            return ApiResponse.error("That invite code has expired. Ask for a new invite.");
        }
        int attempts = invite.getAttempts() == null ? 0 : invite.getAttempts();
        if (attempts >= MAX_ATTEMPTS) {
            return ApiResponse.error("Too many attempts. Ask for a new invite.");
        }
        if (!passwordEncoder.matches(request.getCode().trim(), invite.getTokenHash())) {
            invite.setAttempts(attempts + 1);
            organizationInviteRepository.save(invite);
            return ApiResponse.error("Incorrect invite code");
        }

        OrganizationSubscription subscription = organizationSubscriptionRepository
                .findFirstByOrganizationIdOrderByStartedAtDescIdDesc(invite.getOrganizationId())
                .orElse(null);
        if (subscription == null) {
            return ApiResponse.error("This organization has no subscription");
        }
        if (isExpired(subscription)) {
            return ApiResponse.error("The organization subscription has ended");
        }
        int seatsAssigned = subscription.getSeatsAssigned() == null ? 0 : subscription.getSeatsAssigned();
        int seatsUsed = subscription.getSeatsUsed() == null ? 0 : subscription.getSeatsUsed();
        if (seatsUsed >= seatsAssigned) {
            return ApiResponse.error("All seats are already used for this subscription");
        }

        User user = userRepository.findByEmailId(email).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (user == null) {
            String username = trimToEmpty(request.getUsername());
            String password = request.getPassword() == null ? "" : request.getPassword();
            String confirm = request.getConfirmPassword() == null ? "" : request.getConfirmPassword();
            if (username.isEmpty()) {
                return ApiResponse.error("Username is required to create the invited account");
            }
            if (password.isEmpty() || confirm.isEmpty()) {
                return ApiResponse.error("Password and retype password are required to create the invited account");
            }
            if (!password.equals(confirm)) {
                return ApiResponse.error("Password and retype password do not match");
            }
            user = new User();
            user.setUsername(username);
            user.setEmailId(email);
            user.setPassword(passwordEncoder.encode(password));
            user.setUserType("Organization");
            user.setIsAdmin(false);
            user.setEmailVerified(true);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            user = userRepository.save(user);
        }

        if (organizationUserRepository.findByOrganizationIdAndUserId(invite.getOrganizationId(), user.getId()).isPresent()) {
            invite.setStatus("accepted");
            organizationInviteRepository.save(invite);
            return ApiResponse.ok("You are already a member of this organization. Please sign in.");
        }

        OrganizationUser membership = new OrganizationUser();
        membership.setOrganizationId(invite.getOrganizationId());
        membership.setUserId(user.getId());
        membership.setRole(normalizeMemberRole(invite.getRole()));
        membership.setStatus("active");
        membership.setEmployeeId(blankToNull(request.getEmployeeId()));
        membership.setJoinedAt(now);
        organizationUserRepository.save(membership);

        subscription.setSeatsUsed(seatsUsed + 1);
        subscription.setUpdatedAt(now);
        organizationSubscriptionRepository.save(subscription);

        invite.setStatus("accepted");
        organizationInviteRepository.save(invite);
        return ApiResponse.ok("Invite accepted. Please sign in.");
    }

    @Transactional(readOnly = true)
    public OrgListResponse listMembers(Long organizationId, String requestedByEmail) {
        User requester = requireUser(requestedByEmail);
        if (requester == null) {
            return OrgListResponse.error("Account was not found");
        }
        if (requireMember(organizationId, requester.getId()) == null) {
            return OrgListResponse.error("You are not a member of this organization");
        }
        OrgListResponse response = OrgListResponse.ok("Members loaded");
        List<MemberResponse> members = new ArrayList<>();
        for (OrganizationUser membership :
                organizationUserRepository.findByOrganizationIdAndStatusOrderByJoinedAtAsc(organizationId, "active")) {
            User member = userRepository.findById(membership.getUserId()).orElse(null);
            if (member == null) {
                continue;
            }
            MemberResponse item = new MemberResponse();
            item.setUserId(member.getId());
            item.setUsername(member.getUsername());
            item.setEmailId(member.getEmailId());
            item.setRole(membership.getRole());
            item.setStatus(membership.getStatus());
            item.setEmployeeId(membership.getEmployeeId());
            item.setTenantId(membership.getTenantId());
            item.setClientId(membership.getClientId());
            members.add(item);
        }
        response.setMembers(members);
        return response;
    }

    @Transactional
    public ApiResponse createProject(CreateProjectRequest request) {
        User requester = requireUser(request.getRequestedByEmail());
        if (requester == null) {
            return ApiResponse.error("Account was not found");
        }
        if (requireAdmin(request.getOrganizationId(), requester.getId()) == null) {
            return ApiResponse.error("Only an organization owner or admin can create projects");
        }
        OrganizationSubscription subscription = organizationSubscriptionRepository
                .findFirstByOrganizationIdOrderByStartedAtDescIdDesc(request.getOrganizationId())
                .orElse(null);
        if (subscription == null || isExpired(subscription)) {
            return ApiResponse.error("An active organization subscription is required");
        }

        LocalDateTime now = LocalDateTime.now();
        Project project = new Project();
        project.setOrganizationId(request.getOrganizationId());
        project.setName(request.getName().trim());
        project.setDescription(blankToNull(request.getDescription()));
        project.setCreatedByUserId(requester.getId());
        project.setStatus("active");
        project.setCreatedAt(now);
        project = projectRepository.save(project);

        grantProjectAccess(project, requester.getId(), "admin", "edit", now);
        return ApiResponse.ok("Project created");
    }

    @Transactional
    public ApiResponse assignProjectAccess(AssignProjectAccessRequest request) {
        User requester = requireUser(request.getRequestedByEmail());
        if (requester == null) {
            return ApiResponse.error("Account was not found");
        }
        Project project = projectRepository.findById(request.getProjectId()).orElse(null);
        if (project == null || !"active".equalsIgnoreCase(project.getStatus())) {
            return ApiResponse.error("Project was not found");
        }
        if (requireAdmin(project.getOrganizationId(), requester.getId()) == null) {
            return ApiResponse.error("Only an organization owner or admin can assign dashboard access");
        }
        User member = requireUser(request.getMemberEmail());
        if (member == null) {
            return ApiResponse.error("Member account was not found");
        }
        if (requireMember(project.getOrganizationId(), member.getId()) == null) {
            return ApiResponse.error("That person must join the organization before project access is granted");
        }
        grantProjectAccess(
                project,
                member.getId(),
                normalizeMemberRole(request.getRole()),
                normalizePermission(request.getPermission()),
                LocalDateTime.now());
        return ApiResponse.ok("Dashboard access granted");
    }

    @Transactional(readOnly = true)
    public OrgListResponse listProjects(Long organizationId, String requestedByEmail) {
        User requester = requireUser(requestedByEmail);
        if (requester == null) {
            return OrgListResponse.error("Account was not found");
        }
        Organization organization = organizationRepository.findById(organizationId).orElse(null);
        if (organization == null) {
            return OrgListResponse.error("Organization was not found");
        }
        if (requireMember(organizationId, requester.getId()) == null) {
            return OrgListResponse.error("You are not a member of this organization");
        }
        OrgListResponse response = OrgListResponse.ok("Projects loaded");
        response.setProjects(projectsForUserInOrg(requester.getId(), organization));
        if (isOwnerOrAdmin(organizationId, requester.getId())) {
            List<ProjectAccessResponse> all = new ArrayList<>();
            for (Project project : projectRepository.findByOrganizationIdAndStatusOrderByCreatedAtDesc(organizationId, "active")) {
                ProjectAccessResponse item = new ProjectAccessResponse();
                item.setProjectId(project.getId());
                item.setOrganizationId(organization.getId());
                item.setOrganizationName(organization.getName());
                item.setName(project.getName());
                item.setDescription(project.getDescription());
                DashboardAccess access = dashboardAccessRepository
                        .findByProjectIdAndUserId(project.getId(), requester.getId())
                        .orElse(null);
                item.setPermission(access == null ? "manage" : access.getPermission());
                item.setRole(access == null ? "admin" : "member");
                all.add(item);
            }
            response.setProjects(all);
        }
        return response;
    }

    private void createSubscription(Long organizationId, SubscriptionDetails plan, LocalDateTime now, int seatsUsed) {
        OrganizationSubscription subscription = new OrganizationSubscription();
        subscription.setOrganizationId(organizationId);
        subscription.setPlanId(plan.getId());
        subscription.setStatus("active");
        subscription.setStartedAt(now);
        int days = plan.getDurationDays() == null ? 0 : plan.getDurationDays();
        subscription.setEndedAt(now.plusDays(days));
        subscription.setSeatsAssigned(plan.getMaxUsers() == null ? 1 : plan.getMaxUsers());
        subscription.setSeatsUsed(seatsUsed);
        subscription.setCreatedAt(now);
        subscription.setUpdatedAt(now);
        organizationSubscriptionRepository.save(subscription);
    }

    private SubscriptionSummaryResponse toSubscriptionSummary(Long organizationId) {
        OrganizationSubscription subscription = organizationSubscriptionRepository
                .findFirstByOrganizationIdOrderByStartedAtDescIdDesc(organizationId)
                .orElse(null);
        if (subscription == null) {
            return null;
        }
        if (isExpired(subscription) && !"expired".equalsIgnoreCase(subscription.getStatus())) {
            subscription.setStatus("expired");
        }
        SubscriptionDetails plan = subscriptionDetailsRepository.findById(subscription.getPlanId()).orElse(null);
        SubscriptionSummaryResponse summary = new SubscriptionSummaryResponse();
        summary.setPlanCode(plan == null ? "" : plan.getCode());
        summary.setPlanName(plan == null ? "" : plan.getName());
        summary.setStatus(isExpired(subscription) ? "expired" : subscription.getStatus());
        summary.setStartedAt(subscription.getStartedAt());
        summary.setEndedAt(subscription.getEndedAt());
        summary.setSeatsAssigned(subscription.getSeatsAssigned());
        summary.setSeatsUsed(subscription.getSeatsUsed());
        return summary;
    }

    private List<ProjectAccessResponse> projectsForUserInOrg(Long userId, Organization organization) {
        List<ProjectAccessResponse> projects = new ArrayList<>();
        for (DashboardAccess access : dashboardAccessRepository.findByUserIdOrderByGrantedAtDesc(userId)) {
            if (!organization.getId().equals(access.getOrganizationId())) {
                continue;
            }
            Project project = projectRepository.findById(access.getProjectId()).orElse(null);
            if (project == null || !"active".equalsIgnoreCase(project.getStatus())) {
                continue;
            }
            ProjectMember member = projectMemberRepository
                    .findByProjectIdAndUserId(project.getId(), userId)
                    .orElse(null);
            ProjectAccessResponse item = new ProjectAccessResponse();
            item.setProjectId(project.getId());
            item.setOrganizationId(organization.getId());
            item.setOrganizationName(organization.getName());
            item.setName(project.getName());
            item.setDescription(project.getDescription());
            item.setPermission(access.getPermission());
            item.setRole(member == null ? "member" : member.getRole());
            projects.add(item);
        }
        return projects;
    }

    private void grantProjectAccess(Project project, Long userId, String role, String permission, LocalDateTime now) {
        ProjectMember member = projectMemberRepository
                .findByProjectIdAndUserId(project.getId(), userId)
                .orElseGet(ProjectMember::new);
        member.setProjectId(project.getId());
        member.setUserId(userId);
        member.setRole(role);
        member.setStatus("active");
        projectMemberRepository.save(member);

        DashboardAccess access = dashboardAccessRepository
                .findByProjectIdAndUserId(project.getId(), userId)
                .orElseGet(DashboardAccess::new);
        access.setOrganizationId(project.getOrganizationId());
        access.setProjectId(project.getId());
        access.setUserId(userId);
        access.setPermission(permission);
        if (access.getGrantedAt() == null) {
            access.setGrantedAt(now);
        }
        dashboardAccessRepository.save(access);
    }

    private User requireUser(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return userRepository.findByEmailId(email.trim().toLowerCase(Locale.ROOT)).orElse(null);
    }

    private OrganizationUser requireMember(Long organizationId, Long userId) {
        return organizationUserRepository
                .findByOrganizationIdAndUserId(organizationId, userId)
                .filter(membership -> "active".equalsIgnoreCase(membership.getStatus()))
                .orElse(null);
    }

    private OrganizationUser requireAdmin(Long organizationId, Long userId) {
        OrganizationUser membership = requireMember(organizationId, userId);
        if (membership == null) {
            return null;
        }
        String role = membership.getRole() == null ? "" : membership.getRole().toLowerCase(Locale.ROOT);
        if ("owner".equals(role) || "admin".equals(role)) {
            return membership;
        }
        return null;
    }

    private boolean isOwnerOrAdmin(Long organizationId, Long userId) {
        return requireAdmin(organizationId, userId) != null;
    }

    private boolean isExpired(OrganizationSubscription subscription) {
        return subscription.getEndedAt() != null && LocalDateTime.now().isAfter(subscription.getEndedAt());
    }

    private String resolveOrganizationName(String organizationName, User owner) {
        String trimmed = trimToEmpty(organizationName);
        if (!trimmed.isEmpty()) {
            return trimmed;
        }
        String username = trimToEmpty(owner.getUsername());
        if (!username.isEmpty()) {
            return username + " workspace";
        }
        return owner.getEmailId() + " workspace";
    }

    private String normalizeMemberRole(String role) {
        String value = trimToEmpty(role).toLowerCase(Locale.ROOT);
        return switch (value) {
            case "owner", "admin", "viewer" -> value;
            default -> "member";
        };
    }

    private String normalizePermission(String permission) {
        String value = trimToEmpty(permission).toLowerCase(Locale.ROOT);
        return "edit".equals(value) ? "edit" : "view";
    }

    private String formatDate(LocalDateTime value) {
        return value == null ? "" : FORMATTER.format(value);
    }

    private String blankToNull(String value) {
        String trimmed = trimToEmpty(value);
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
