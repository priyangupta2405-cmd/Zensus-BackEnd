package com.zensos.backend.service;

import com.zensos.backend.dto.ApiResponse;
import com.zensos.backend.dto.ForgotPasswordRequest;
import com.zensos.backend.dto.GoogleAuthRequest;
import com.zensos.backend.dto.LoginRequest;
import com.zensos.backend.dto.LogoutRequest;
import com.zensos.backend.dto.ResendCodeRequest;
import com.zensos.backend.dto.ResetPasswordRequest;
import com.zensos.backend.dto.SignupRequest;
import com.zensos.backend.dto.VerifyEmailRequest;
import com.zensos.backend.entity.LoginHistory;
import com.zensos.backend.entity.PasswordReset;
import com.zensos.backend.entity.PendingRegistration;
import com.zensos.backend.entity.SubscriptionDetails;
import com.zensos.backend.entity.User;
import com.zensos.backend.repository.LoginHistoryRepository;
import com.zensos.backend.repository.PasswordResetRepository;
import com.zensos.backend.repository.PendingRegistrationRepository;
import com.zensos.backend.repository.SubscriptionDetailsRepository;
import com.zensos.backend.repository.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PendingRegistrationRepository pendingRegistrationRepository;
    private final PasswordResetRepository passwordResetRepository;
    private final SubscriptionDetailsRepository subscriptionDetailsRepository;
    private final TenantService tenantService;
    private static final int CODE_TTL_MINUTES = 10;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 5;

    private final PasswordEncoder passwordEncoder;
    private final GoogleTokenVerifier googleTokenVerifier;
    private final VerificationEmailService verificationEmailService;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            LoginHistoryRepository loginHistoryRepository,
            PendingRegistrationRepository pendingRegistrationRepository,
            PasswordResetRepository passwordResetRepository,
            SubscriptionDetailsRepository subscriptionDetailsRepository,
            TenantService tenantService,
            PasswordEncoder passwordEncoder,
            GoogleTokenVerifier googleTokenVerifier,
            VerificationEmailService verificationEmailService) {
        this.userRepository = userRepository;
        this.loginHistoryRepository = loginHistoryRepository;
        this.pendingRegistrationRepository = pendingRegistrationRepository;
        this.passwordResetRepository = passwordResetRepository;
        this.subscriptionDetailsRepository = subscriptionDetailsRepository;
        this.tenantService = tenantService;
        this.passwordEncoder = passwordEncoder;
        this.googleTokenVerifier = googleTokenVerifier;
        this.verificationEmailService = verificationEmailService;
    }

    @Transactional
    public ApiResponse signup(SignupRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            return ApiResponse.error("Password and retype password do not match");
        }
        String email = request.getEmailId().trim().toLowerCase();
        User existing = userRepository.findByEmailId(email).orElse(null);
        if (existing != null) {
            if (!Boolean.FALSE.equals(existing.getEmailVerified())) {
                return ApiResponse.error("Email already registered, please sign in");
            }
            if (isCoolingDown(existing.getVerificationSentAt())) {
                return ApiResponse.ok("Enter the verification code we already sent to your email");
            }
            return issueCode(existing, false);
        }

        String userType = request.getUserType().trim();
        if (!userType.equals("Individual") && !userType.equals("Organization")) {
            return ApiResponse.error("userType must be Individual or Organization");
        }
        String serviceOfInterest = request.getServiceOfInterest().trim();
        SubscriptionDetails selectedService = subscriptionDetailsRepository
                .findFirstByNameAndActiveTrue(serviceOfInterest)
                .orElse(null);
        if (selectedService == null) {
            return ApiResponse.error("Choose a service from the list");
        }

        String organizationName = trimToEmpty(request.getOrganizationName());
        String employeeId = trimToEmpty(request.getEmployeeId());
        if (userType.equals("Organization")) {
            if (organizationName.isEmpty()) {
                return ApiResponse.error("Organization name is required");
            }
            if (employeeId.isEmpty()) {
                return ApiResponse.error("Employee ID is required");
            }
        }

        PendingRegistration pending = pendingRegistrationRepository.findByEmailId(email).orElse(null);
        if (pending != null && isCoolingDown(pending.getVerificationSentAt())) {
            return ApiResponse.ok("Enter the verification code we already sent to your email");
        }
        if (pending == null) {
            pending = new PendingRegistration();
            pending.setEmailId(email);
        }
        pending.setUsername(request.getUsername().trim());
        pending.setPassword(passwordEncoder.encode(request.getPassword()));
        pending.setUserType(userType);
        pending.setServiceOfInterest(selectedService.getName());
        pending.setOrganizationName(userType.equals("Organization") ? organizationName : null);
        pending.setEmployeeId(userType.equals("Organization") ? employeeId : null);
        return issuePendingCode(pending);
    }

    @Transactional
    public ApiResponse login(LoginRequest request) {
        String email = request.getEmailId().trim().toLowerCase();
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            if (pendingRegistrationRepository.findByEmailId(email).isPresent()) {
                return ApiResponse.error("Verify your email before signing in");
            }
            return ApiResponse.error("User does not exist, please sign up");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ApiResponse.error("Invalid password");
        }
        if (Boolean.FALSE.equals(user.getEmailVerified())) {
            return ApiResponse.error("Verify your email before signing in");
        }
        recordLogin(user);
        tenantService.ensurePersonalWorkspace(user, LocalDateTime.now());
        tenantService.attachMemberships(user);
        return ApiResponse.ok(tenantService.loginMessage(user), user);
    }

    @Transactional
    public ApiResponse googleSignIn(GoogleAuthRequest request) {
        GoogleIdentity identity;
        try {
            identity = googleTokenVerifier.read(request.getIdToken());
        } catch (InvalidGoogleTokenException ex) {
            return ApiResponse.error(ex.getMessage());
        }

        User user = userRepository.findByEmailId(identity.email()).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (user == null) {
            User newUser = new User();
            newUser.setUsername(identity.name());
            newUser.setEmailId(identity.email());
            newUser.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            newUser.setUserType("Individual");
            newUser.setIsAdmin(false);
            newUser.setEmailVerified(true);
            stampNewUser(newUser, now);
            user = userRepository.save(newUser);
            SubscriptionDetails trial = subscriptionDetailsRepository.findByCode("TRIAL").orElse(null);
            tenantService.provisionOwnerOrganization(user, null, null, trial, now);
            pendingRegistrationRepository.deleteByEmailId(identity.email());
        } else if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            user.setEmailVerified(true);
            clearVerification(user);
            touchUser(user);
            userRepository.save(user);
            pendingRegistrationRepository.deleteByEmailId(identity.email());
            tenantService.ensurePersonalWorkspace(user, now);
        } else {
            tenantService.ensurePersonalWorkspace(user, now);
        }

        recordLogin(user);
        tenantService.attachMemberships(user);
        return ApiResponse.ok(tenantService.loginMessage(user), user);
    }

    @Transactional
    public ApiResponse verifyEmail(VerifyEmailRequest request) {
        String email = request.getEmailId().trim().toLowerCase();
        PendingRegistration pending = pendingRegistrationRepository.findByEmailId(email).orElse(null);
        if (pending != null) {
            return completePendingRegistration(pending, request.getCode().trim());
        }
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            return ApiResponse.error("User does not exist, please sign up");
        }
        if (!Boolean.FALSE.equals(user.getEmailVerified())) {
            return ApiResponse.ok("Email already verified. Please sign in.");
        }
        if (user.getVerificationCodeHash() == null
                || user.getVerificationExpiresAt() == null
                || user.getVerificationExpiresAt().isBefore(LocalDateTime.now())) {
            return ApiResponse.error("That code has expired. Request a new one.");
        }
        int attempts = user.getVerificationAttempts() == null ? 0 : user.getVerificationAttempts();
        if (attempts >= MAX_ATTEMPTS) {
            return ApiResponse.error("Too many attempts. Request a new code.");
        }
        if (!passwordEncoder.matches(request.getCode().trim(), user.getVerificationCodeHash())) {
            user.setVerificationAttempts(attempts + 1);
            userRepository.save(user);
            return ApiResponse.error("Incorrect verification code");
        }
        user.setEmailVerified(true);
        clearVerification(user);
        touchUser(user);
        userRepository.save(user);
        return ApiResponse.ok("Email verified. Please sign in.");
    }

    @Transactional
    public ApiResponse resendCode(ResendCodeRequest request) {
        String email = request.getEmailId().trim().toLowerCase();
        PendingRegistration pending = pendingRegistrationRepository.findByEmailId(email).orElse(null);
        if (pending != null) {
            if (isCoolingDown(pending.getVerificationSentAt())) {
                return ApiResponse.error("Please wait a minute before requesting another code.");
            }
            return issuePendingCode(pending);
        }
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            return ApiResponse.error("User does not exist, please sign up");
        }
        if (!Boolean.FALSE.equals(user.getEmailVerified())) {
            return ApiResponse.error("Email is already verified. Please sign in.");
        }
        return issueCode(user, true);
    }

    @Transactional
    public ApiResponse forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmailId().trim().toLowerCase();
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            if (pendingRegistrationRepository.findByEmailId(email).isPresent()) {
                return ApiResponse.error("Finish verifying your email before resetting the password");
            }
            return ApiResponse.error("User does not exist, please sign up");
        }
        if (Boolean.FALSE.equals(user.getEmailVerified())) {
            return ApiResponse.error("Verify your email before resetting the password");
        }
        PasswordReset reset = passwordResetRepository.findByEmailId(email).orElse(null);
        if (reset != null && isCoolingDown(reset.getSentAt())) {
            return ApiResponse.ok("Enter the reset code we already sent to your email");
        }
        if (reset == null) {
            reset = new PasswordReset();
            reset.setEmailId(email);
        }
        return issueResetCode(reset);
    }

    @Transactional
    public ApiResponse resetPassword(ResetPasswordRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            return ApiResponse.error("Password and retype password do not match");
        }
        String email = request.getEmailId().trim().toLowerCase();
        User user = userRepository.findByEmailId(email).orElse(null);
        if (user == null) {
            return ApiResponse.error("User does not exist, please sign up");
        }
        PasswordReset reset = passwordResetRepository.findByEmailId(email).orElse(null);
        if (reset == null || reset.getExpiresAt() == null || reset.getExpiresAt().isBefore(LocalDateTime.now())) {
            return ApiResponse.error("That code has expired. Request a new one.");
        }
        int attempts = reset.getAttempts() == null ? 0 : reset.getAttempts();
        if (attempts >= MAX_ATTEMPTS) {
            return ApiResponse.error("Too many attempts. Request a new code.");
        }
        if (!passwordEncoder.matches(request.getCode().trim(), reset.getCodeHash())) {
            reset.setAttempts(attempts + 1);
            passwordResetRepository.save(reset);
            return ApiResponse.error("Incorrect verification code");
        }
        if (passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ApiResponse.error("Choose a password you have not used before");
        }
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        touchUser(user);
        userRepository.save(user);
        passwordResetRepository.delete(reset);
        return ApiResponse.ok("Password updated. Please sign in.");
    }

    @Transactional
    public ApiResponse resendResetCode(ForgotPasswordRequest request) {
        String email = request.getEmailId().trim().toLowerCase();
        PasswordReset reset = passwordResetRepository.findByEmailId(email).orElse(null);
        if (reset == null || userRepository.findByEmailId(email).isEmpty()) {
            return ApiResponse.error("Request a password reset code first");
        }
        if (isCoolingDown(reset.getSentAt())) {
            return ApiResponse.error("Please wait a minute before requesting another code.");
        }
        return issueResetCode(reset);
    }

    @Transactional
    public ApiResponse logout(LogoutRequest request) {
        String email = request.getEmailId().trim().toLowerCase();
        LoginHistory session = loginHistoryRepository
                .findFirstByEmailIdAndLogoutTimeIsNullOrderByLoginTimeDescIdDesc(email)
                .orElse(null);
        if (session == null) {
            return ApiResponse.error("No active login session");
        }
        session.setLogoutTime(LocalDateTime.now());
        loginHistoryRepository.save(session);
        return ApiResponse.ok("Logout successful");
    }

    private void recordLogin(User user) {
        LoginHistory history = new LoginHistory();
        history.setUsername(user.getUsername());
        history.setEmailId(user.getEmailId());
        history.setLoginTime(LocalDateTime.now());
        loginHistoryRepository.save(history);
    }

    private ApiResponse completePendingRegistration(PendingRegistration pending, String code) {
        if (userRepository.existsByEmailId(pending.getEmailId())) {
            pendingRegistrationRepository.delete(pending);
            return ApiResponse.ok("Email already verified. Please sign in.");
        }
        if (pending.getVerificationExpiresAt() == null
                || pending.getVerificationExpiresAt().isBefore(LocalDateTime.now())) {
            return ApiResponse.error("That code has expired. Request a new one.");
        }
        int attempts = pending.getVerificationAttempts() == null ? 0 : pending.getVerificationAttempts();
        if (attempts >= MAX_ATTEMPTS) {
            return ApiResponse.error("Too many attempts. Request a new code.");
        }
        if (!passwordEncoder.matches(code, pending.getVerificationCodeHash())) {
            pending.setVerificationAttempts(attempts + 1);
            pendingRegistrationRepository.save(pending);
            return ApiResponse.error("Incorrect verification code");
        }

        LocalDateTime created = LocalDateTime.now();
        User user = new User();
        user.setUsername(pending.getUsername());
        user.setEmailId(pending.getEmailId());
        user.setPassword(pending.getPassword());
        user.setUserType(pending.getUserType());
        user.setServiceOfInterest(pending.getServiceOfInterest());
        user.setIsAdmin(false);
        user.setEmailVerified(true);
        stampNewUser(user, created);
        user = userRepository.save(user);

        SubscriptionDetails plan = null;
        String selectedService = pending.getServiceOfInterest();
        if (selectedService != null && !selectedService.isBlank()) {
            plan = subscriptionDetailsRepository.findFirstByName(selectedService.trim()).orElse(null);
            if (plan == null) {
                return ApiResponse.error("The selected service is no longer available");
            }
        }
        tenantService.provisionOwnerOrganization(
                user,
                pending.getOrganizationName(),
                pending.getEmployeeId(),
                plan,
                created);

        pendingRegistrationRepository.delete(pending);
        return ApiResponse.ok("Email verified. Please sign in.");
    }

    private ApiResponse issueResetCode(PasswordReset reset) {
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        reset.setCodeHash(passwordEncoder.encode(code));
        reset.setExpiresAt(LocalDateTime.now().plusMinutes(CODE_TTL_MINUTES));
        reset.setSentAt(LocalDateTime.now());
        reset.setAttempts(0);
        passwordResetRepository.save(reset);
        verificationEmailService.sendPasswordResetCode(reset.getEmailId(), code);
        return ApiResponse.ok("Password reset code sent to your email");
    }

    private ApiResponse issuePendingCode(PendingRegistration pending) {
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        pending.setVerificationCodeHash(passwordEncoder.encode(code));
        pending.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(CODE_TTL_MINUTES));
        pending.setVerificationSentAt(LocalDateTime.now());
        pending.setVerificationAttempts(0);
        pendingRegistrationRepository.save(pending);
        verificationEmailService.sendCode(pending.getEmailId(), code);
        return ApiResponse.ok("Verification code sent to your email");
    }

    private boolean isCoolingDown(LocalDateTime sentAt) {
        return sentAt != null && sentAt.plusSeconds(RESEND_COOLDOWN_SECONDS).isAfter(LocalDateTime.now());
    }

    private ApiResponse issueCode(User user, boolean respectCooldown) {
        if (respectCooldown && isCoolingDown(user.getVerificationSentAt())) {
            return ApiResponse.error("Please wait a minute before requesting another code.");
        }
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        user.setVerificationCodeHash(passwordEncoder.encode(code));
        user.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(CODE_TTL_MINUTES));
        user.setVerificationSentAt(LocalDateTime.now());
        user.setVerificationAttempts(0);
        userRepository.save(user);
        verificationEmailService.sendCode(user.getEmailId(), code);
        return ApiResponse.ok("Verification code sent to your email");
    }

    private void stampNewUser(User user, LocalDateTime now) {
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
    }

    private void touchUser(User user) {
        user.setUpdatedAt(LocalDateTime.now());
    }

    private void clearVerification(User user) {
        user.setVerificationCodeHash(null);
        user.setVerificationExpiresAt(null);
        user.setVerificationSentAt(null);
        user.setVerificationAttempts(0);
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
