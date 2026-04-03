package com.librario.backend.service;

import com.librario.backend.dto.ApiResponse;
import com.librario.backend.dto.AuthDtos;
import com.librario.backend.exception.BadRequestException;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.EmailOtp;
import com.librario.backend.model.PasswordResetToken;
import com.librario.backend.model.Role;
import com.librario.backend.model.RoleName;
import com.librario.backend.model.User;
import com.librario.backend.repository.EmailOtpRepository;
import com.librario.backend.repository.MemberRepository;
import com.librario.backend.repository.BookRequestRepository;
import com.librario.backend.repository.BorrowRecordRepository;
import com.librario.backend.repository.MembershipPurchaseRepository;
import com.librario.backend.repository.NotificationRepository;
import com.librario.backend.repository.PasswordResetTokenRepository;
import com.librario.backend.repository.PaymentRepository;
import com.librario.backend.repository.ReservationRepository;
import com.librario.backend.repository.RoleRepository;
import com.librario.backend.repository.UserRepository;
import com.librario.backend.security.JwtService;
import com.librario.backend.security.UserPrincipal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmailOtpRepository emailOtpRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final NotificationRepository notificationRepository;
    private final MembershipPurchaseRepository membershipPurchaseRepository;
    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final BookRequestRepository bookRequestRepository;
    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final MembershipService membershipService;

    @org.springframework.beans.factory.annotation.Value("${app.frontend.reset-password-url}")
    private String resetPasswordUrl;

    @Transactional
    public ApiResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BadRequestException("Email is already registered.");
        }

        Set<Role> roles = resolveRoles(request.roles());
        User user = userRepository.save(User.builder()
                .fullName(request.fullName())
                .email(request.email().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .avatarUrl(request.avatarUrl())
                .bio(request.bio())
                .emailVerified(false)
                .approvalPending(false)
                .active(true)
                .roles(roles)
                .build());

        sendOtp(user.getEmail(), user.getFullName(), "REGISTRATION");
        return new ApiResponse("Registration created. Verify the OTP sent to email before logging in.");
    }

    @Transactional
    public ApiResponse verifyRegistrationOtp(AuthDtos.OtpVerificationRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new NotFoundException("User not found"));
        EmailOtp emailOtp = emailOtpRepository
                .findTopByEmailIgnoreCaseAndPurposeAndUsedFalseOrderByIdDesc(request.email(), "REGISTRATION")
                .filter(otp -> otp.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new BadRequestException("OTP is invalid or expired."));

        if (!Objects.equals(emailOtp.getOtp(), request.otp())) {
            throw new BadRequestException("OTP is invalid or expired.");
        }

        emailOtp.setUsed(true);
        user.setEmailVerified(true);
        user.setApprovalPending(false);
        user.setActive(true);
        return new ApiResponse("Email verified. You can now log in and buy a membership plan.");
    }

    @Transactional
    public ApiResponse resendRegistrationOtp(AuthDtos.PasswordResetRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new BadRequestException("This account is already verified.");
        }

        sendOtp(user.getEmail(), user.getFullName(), "REGISTRATION");
        return new ApiResponse("A new OTP has been sent to your email.");
    }

    public AuthDtos.JwtResponse login(AuthDtos.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new NotFoundException("User not found"));
        boolean isMemberOnly = user.getRoles().stream()
                .map(role -> role.getName())
                .allMatch(roleName -> roleName == RoleName.ROLE_MEMBER);

        if (isMemberOnly && !Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new BadRequestException("Verify your email with OTP before logging in.");
        }
        return buildJwtResponse(user);
    }

    @Transactional
    public ApiResponse requestPasswordReset(AuthDtos.PasswordResetRequest request) {
        userRepository.findByEmailIgnoreCase(request.email()).ifPresent(user -> {
            PasswordResetToken token = passwordResetTokenRepository.save(PasswordResetToken.builder()
                    .user(user)
                    .token(UUID.randomUUID().toString())
                    .expiresAt(LocalDateTime.now().plusMinutes(30))
                    .used(false)
                    .build());
            emailService.sendPasswordResetEmail(
                    user.getEmail(),
                    user.getFullName(),
                    resetPasswordUrl,
                    token.getToken()
            );
            notificationService.createNotification(
                    user.getEmail(),
                    "Password reset requested",
                    "Password reset email sent to " + user.getEmail()
            );
        });
        return new ApiResponse("If the account exists, a password reset token has been generated.");
    }

    @Transactional
    public ApiResponse confirmPasswordReset(AuthDtos.PasswordResetConfirmRequest request) {
        PasswordResetToken token = passwordResetTokenRepository.findByTokenAndUsedFalse(request.token())
                .filter(resetToken -> resetToken.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new BadRequestException("Reset token is invalid or expired."));

        token.setUsed(true);
        token.getUser().setPassword(passwordEncoder.encode(request.newPassword()));
        return new ApiResponse("Password reset successful.");
    }

    @Transactional
    public ApiResponse changePassword(AuthDtos.PasswordChangeRequest request) {
        UserPrincipal principal = currentUser();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        return new ApiResponse("Password changed successfully.");
    }

    @Transactional
    public AuthDtos.ProfileResponse createLibrarian(AuthDtos.CreateLibrarianRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BadRequestException("Email is already registered.");
        }

        User user = userRepository.save(User.builder()
                .fullName(request.fullName())
                .email(request.email().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .avatarUrl(request.avatarUrl())
                .bio(request.bio())
                .emailVerified(true)
                .approvalPending(false)
                .active(true)
                .roles(Set.of(getRole(RoleName.ROLE_LIBRARIAN)))
                .build());
        emailService.sendLibrarianWelcomeEmail(user.getEmail(), user.getFullName(), request.password());
        return toProfile(user);
    }

    public java.util.List<AuthDtos.ProfileResponse> pendingApprovals() {
        return userRepository.findByApprovalPendingTrueOrderByCreatedAtAsc().stream()
                .map(this::toProfile)
                .toList();
    }

    @Transactional
    public AuthDtos.ProfileResponse approveMember(Long userId, Long membershipPlanId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (membershipPlanId == null) {
            throw new BadRequestException("Membership plan is required for approval.");
        }
        user.setApprovalPending(false);
        user.setActive(true);
        user.setEmailVerified(true);
        membershipService.createApprovedMember(user, membershipPlanId);
        return toProfile(user);
    }

    public AuthDtos.ProfileResponse myProfile() {
        User user = userRepository.findById(currentUser().getId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        return toProfile(user);
    }

    @Transactional
    public AuthDtos.ProfileResponse updateProfile(AuthDtos.ProfileUpdateRequest request) {
        User user = userRepository.findById(currentUser().getId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setFullName(request.fullName());
        user.setPhone(request.phone());
        user.setBio(request.bio());
        user.setAvatarUrl(request.avatarUrl());
        return toProfile(user);
    }

    @Transactional
    public ApiResponse deleteMyAccount() {
        throw new BadRequestException("For security, account deletion requires your current password. Use POST /api/users/me/delete.");
    }

    @Transactional
    public ApiResponse deleteMyAccountWithPassword(AuthDtos.DeleteAccountRequest request) {
        User user = userRepository.findById(currentUser().getId())
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (user.getEmail().equalsIgnoreCase("admin@librario.com")) {
            throw new BadRequestException("The default system admin account cannot be deleted.");
        }

        if (!"DELETE".equalsIgnoreCase(request.confirm())) {
            throw new BadRequestException("Type DELETE to confirm account removal.");
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        boolean hasHistory = membershipPurchaseRepository.existsByUserId(user.getId())
                || paymentRepository.existsByUserId(user.getId());

        var memberOpt = memberRepository.findByUserId(user.getId());
        if (memberOpt.isPresent()) {
            Long memberId = memberOpt.get().getId();
            hasHistory = hasHistory
                    || borrowRecordRepository.existsByMemberId(memberId)
                    || bookRequestRepository.existsByMemberId(memberId)
                    || reservationRepository.existsByMemberId(memberId);
        }

        // Always clean up tokens/OTPs so the account cannot be reused.
        passwordResetTokenRepository.deleteByUserId(user.getId());
        emailOtpRepository.deleteByEmailIgnoreCase(user.getEmail());

        if (hasHistory) {
            user.setActive(false);
            user.setApprovalPending(false);
            user.setDeletedAt(LocalDateTime.now());
            user.setDeactivationReason("User requested deletion (soft delete, history preserved).");
            user.setFullName("[Deleted User]");
            user.setPhone(null);
            user.setBio(null);
            user.setAvatarUrl(null);
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        } else {
            membershipPurchaseRepository.deleteByUserId(user.getId());
            notificationRepository.deleteByRecipientIgnoreCase(user.getEmail());
            memberRepository.deleteByUserId(user.getId());
            user.getRoles().clear();
            userRepository.delete(user);
        }

        SecurityContextHolder.clearContext();
        return new ApiResponse(hasHistory
                ? "Account deactivated. Your history is preserved for audit/reporting."
                : "Account deleted successfully.");
    }

    private AuthDtos.JwtResponse buildJwtResponse(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());

        String token = jwtService.generateToken(user.getEmail(), Map.of(
                "userId", user.getId(),
                "roles", roles,
                "fullName", user.getFullName()
        ));

        return new AuthDtos.JwtResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getBio(),
                user.getAvatarUrl(),
                roles
        );
    }

    private Set<Role> resolveRoles(Set<String> requestedRoles) {
        if (requestedRoles == null || requestedRoles.isEmpty()) {
            return Set.of(getRole(RoleName.ROLE_MEMBER));
        }

        return requestedRoles.stream()
                .map(String::toUpperCase)
                .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                .map(RoleName::valueOf)
                .map(this::getRole)
                .collect(Collectors.toSet());
    }

    private Role getRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new NotFoundException("Role not found: " + roleName));
    }

    private AuthDtos.ProfileResponse toProfile(User user) {
        return new AuthDtos.ProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getBio(),
                user.getAvatarUrl(),
                user.getEmailVerified(),
                user.getApprovalPending(),
                user.getRoles().stream().map(role -> role.getName().name()).collect(Collectors.toSet())
        );
    }

    private void sendOtp(String email, String fullName, String purpose) {
        EmailOtp otp = emailOtpRepository.save(EmailOtp.builder()
                .email(email.toLowerCase())
                .otp(String.valueOf(100000 + new Random().nextInt(900000)))
                .purpose(purpose)
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .used(false)
                .build());
        emailService.sendRegistrationOtp(email, fullName, otp.getOtp());
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
