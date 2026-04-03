package com.librario.backend.controller;

import com.librario.backend.dto.ApiResponse;
import com.librario.backend.dto.AuthDtos;
import com.librario.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/register/verify-otp")
    public ApiResponse verifyRegistrationOtp(@Valid @RequestBody AuthDtos.OtpVerificationRequest request) {
        return authService.verifyRegistrationOtp(request);
    }

    @PostMapping("/register/resend-otp")
    public ApiResponse resendRegistrationOtp(@Valid @RequestBody AuthDtos.PasswordResetRequest request) {
        return authService.resendRegistrationOtp(request);
    }

    @PostMapping("/login")
    public AuthDtos.JwtResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/password-reset/request")
    public ApiResponse requestPasswordReset(@Valid @RequestBody AuthDtos.PasswordResetRequest request) {
        return authService.requestPasswordReset(request);
    }

    @PostMapping("/password-reset/confirm")
    public ApiResponse confirmPasswordReset(@Valid @RequestBody AuthDtos.PasswordResetConfirmRequest request) {
        return authService.confirmPasswordReset(request);
    }

    @PostMapping("/password-change")
    public ApiResponse changePassword(@Valid @RequestBody AuthDtos.PasswordChangeRequest request) {
        return authService.changePassword(request);
    }
}
