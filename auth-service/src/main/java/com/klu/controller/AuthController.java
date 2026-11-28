package com.klu.controller;

import com.klu.entity.User;
import com.klu.service.AuthService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // =========================================================
    // REGISTER - STEP 1
    // SEND OTP
    // =========================================================

    @PostMapping("/register/send-otp")
    public ResponseEntity<?> sendRegistrationOtp(
            @RequestBody RegisterOtpRequest request) {

        try {

            authService.sendRegistrationOtp(
                    request.getPhoneNumber()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message", "OTP sent successfully"
                    )
            );

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // =========================================================
    // REGISTER - STEP 2
    // VERIFY OTP
    // =========================================================

    @PostMapping("/register/verify-otp")
    public ResponseEntity<?> verifyRegistrationOtp(
            @RequestBody VerifyRegisterOtpRequest request) {

        try {

            authService.verifyRegistrationOtp(
                    request.getPhoneNumber(),
                    request.getCode()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "verified", true,
                            "message", "Mobile number verified"
                    )
            );

        } catch (RuntimeException e) {
            return ResponseEntity.ok(Map.of("message", "If the account exists, a reset code was sent"));
        }
    }

    // =========================================================
    // REGISTER - STEP 3
    // CREATE ACCOUNT
    // =========================================================

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody User user) {

        try {

            User savedUser =
                    authService.register(user);

            // Never return password
            savedUser.setPassword(null);

            return ResponseEntity.ok(savedUser);

        } catch (RuntimeException e) {
            return ResponseEntity.ok(Map.of("message", "If the account exists, a reset code was sent"));
        }
    }

    // =========================================================
    // LOGIN
    // MOBILE + PASSWORD ONLY
    // =========================================================

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request) {

        try {

            String token =
                    authService.login(
                            request.getPhoneNumber(),
                            request.getPassword()
                    );

            return ResponseEntity.ok(
                    new LoginResponse(token)
            );

        } catch (RuntimeException e) {

            return ResponseEntity
                    .badRequest()
                    .body(e.getMessage());
        }
    }

    // =========================================================
    // FORGOT PASSWORD - STEP 1
    // SEND OTP
    // =========================================================

    @PostMapping("/forgot-password/send-otp")
    public ResponseEntity<?> sendForgotPasswordOtp(
            @RequestBody ForgotPasswordOtpRequest request) {

        try {

            authService.sendForgotPasswordOtp(
                    request.getEmail()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message", "If the account exists, a reset code was sent"
                    )
            );

        } catch (RuntimeException e) {

            return ResponseEntity.ok(Map.of("message", "If the account exists, a reset code was sent"));
        }
    }

    @PostMapping("/forgot-password/resend-otp")
    public ResponseEntity<?> resendForgotPasswordOtp(@RequestBody ForgotPasswordOtpRequest request) {
        try {
            authService.resendForgotPasswordOtp(request.getEmail());
            return ResponseEntity.ok(Map.of("message", "If the account exists, a reset code was sent"));
        } catch (RuntimeException e) {
            return ResponseEntity.ok(Map.of("message", "If the account is eligible, a reset code will be sent"));
        }
    }

    @PostMapping("/email/send-verification")
    public ResponseEntity<?> sendEmailVerification(@RequestBody EmailVerificationRequest request, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("message", "Authentication required"));
        try {
            authService.sendEmailVerification(principal.getName(), request.getEmail());
            return ResponseEntity.ok(Map.of("message", "Verification code sent"));
        } catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }

    @PostMapping("/email/verify")
    public ResponseEntity<?> verifyEmail(@RequestBody EmailVerificationRequest request, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("message", "Authentication required"));
        try {
            authService.verifyAndAssociateEmail(principal.getName(), request.getCode());
            return ResponseEntity.ok(Map.of("verified", true, "message", "Email verified and associated with account"));
        } catch (RuntimeException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }

    // =========================================================
    // FORGOT PASSWORD - STEP 2
    // VERIFY OTP
    // =========================================================

    @PostMapping("/forgot-password/verify-otp")
    public ResponseEntity<?> verifyForgotPasswordOtp(
            @RequestBody VerifyForgotPasswordOtpRequest request) {

        try {

            String resetToken = authService.verifyForgotPasswordOtp(request.getEmail(), request.getCode());

            return ResponseEntity.ok(
                    Map.of(
                            "verified", true,
                            "message", "Email verified",
                            "resetToken", resetToken
                    )
            );

        } catch (RuntimeException e) {

            return ResponseEntity
                    .badRequest()
                    .body(e.getMessage());
        }
    }

    // =========================================================
    // FORGOT PASSWORD - STEP 3
    // RESET PASSWORD
    // =========================================================

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @RequestBody ResetPasswordRequest request) {

        try {

            authService.resetPassword(
                    request.getResetToken(),
                    request.getNewPassword()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Password reset successfully"
                    )
            );

        } catch (RuntimeException e) {

            return ResponseEntity
                    .badRequest()
                    .body(e.getMessage());
        }
    }
}
