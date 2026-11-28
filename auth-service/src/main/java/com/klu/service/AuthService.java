package com.klu.service;

import com.klu.entity.User;
import com.klu.repository.UserRepository;
import com.klu.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Instant;
import java.time.Clock;
import java.security.SecureRandom;
import java.util.UUID;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TwilioService twilioService;
    private final EmailService emailService;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentMap<String, EmailOtp> emailOtps = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, ResetToken> resetTokens = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, EmailVerification> emailVerifications = new ConcurrentHashMap<>();
    private static final long OTP_TTL_SECONDS = 300;
    private static final long RESEND_COOLDOWN_SECONDS = 60;
    private static final long RESET_TOKEN_TTL_SECONDS = 600;
    private static final int MAX_OTP_ATTEMPTS = 5;

    // =========================================================
    // VERIFIED MOBILE NUMBERS
    // =========================================================

    private final Set<String> verifiedRegistrationPhones =
            ConcurrentHashMap.newKeySet();


    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TwilioService twilioService,
            EmailService emailService,
            Clock clock) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.twilioService = twilioService;
        this.emailService = emailService;
        this.clock = clock;
    }

    // =========================================================
    // REGISTER - STEP 1
    // SEND OTP
    // =========================================================

    public void sendRegistrationOtp(String phoneNumber) {

        if (phoneNumber == null ||
                phoneNumber.trim().isEmpty()) {

            throw new RuntimeException(
                    "Mobile number is required"
            );
        }

        phoneNumber = phoneNumber.trim();

        if (userRepository.existsByPhoneNumber(phoneNumber)) {

            throw new RuntimeException(
                    "User with this mobile number already exists"
            );
        }

        String status =
                twilioService.sendOtp(phoneNumber);

        if (!"pending".equalsIgnoreCase(status)) {

            throw new RuntimeException(
                    "Unable to send OTP"
            );
        }
    }

    // =========================================================
    // REGISTER - STEP 2
    // VERIFY OTP
    // =========================================================

    public void verifyRegistrationOtp(
            String phoneNumber,
            String code) {

        if (phoneNumber == null ||
                phoneNumber.trim().isEmpty()) {

            throw new RuntimeException(
                    "Mobile number is required"
            );
        }

        if (code == null ||
                code.trim().isEmpty()) {

            throw new RuntimeException(
                    "OTP is required"
            );
        }

        phoneNumber = phoneNumber.trim();
        code = code.trim();

        String status =
                twilioService.verifyOtp(
                        phoneNumber,
                        code
                );

        if (!"approved".equalsIgnoreCase(status)) {

            throw new RuntimeException(
                    "Invalid OTP"
            );
        }

        // Mark this mobile number as verified
        verifiedRegistrationPhones.add(phoneNumber);
    }

    // =========================================================
    // REGISTER - STEP 3
    // CREATE ACCOUNT
    // =========================================================

    public User register(User user) {

        if (user == null) {
            throw new RuntimeException(
                    "User data is required"
            );
        }

        if (user.getPhoneNumber() == null ||
                user.getPhoneNumber().trim().isEmpty()) {

            throw new RuntimeException(
                    "Mobile number is required"
            );
        }

        String phoneNumber =
                user.getPhoneNumber().trim();

        user.setPhoneNumber(phoneNumber);

        // Check OTP verification
        if (!verifiedRegistrationPhones.contains(phoneNumber)) {

            throw new RuntimeException(
                    "Mobile number must be verified before registration"
            );
        }

        // Check strong password
        if (!isStrongPassword(user.getPassword())) {

            throw new RuntimeException(
                    "Password must be at least 6 characters and contain " +
                    "one uppercase letter, one number, and one special character."
            );
        }

        // Check duplicate user
        if (userRepository.existsByPhoneNumber(phoneNumber)) {

            throw new RuntimeException(
                    "User with this mobile number already exists"
            );
        }

        // BCrypt password
        user.setPassword(
                passwordEncoder.encode(
                        user.getPassword()
                )
        );

        user.setRole("FARMER");
        if (user.getEmail() != null) {
            String email = user.getEmail().trim().toLowerCase();
            if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || userRepository.findByEmailIgnoreCase(email).isPresent())
                throw new RuntimeException("A valid, unused email address is required");
            user.setEmail(email);
            user.setEmailVerified(false);
        }

        user.setCreatedAt(
                LocalDateTime.now()
        );

        User savedUser =
                userRepository.save(user);

        // Prevent OTP verification reuse
        verifiedRegistrationPhones.remove(phoneNumber);

        return savedUser;
    }

    // =========================================================
    // LOGIN
    // MOBILE + PASSWORD ONLY
    // NO OTP
    // =========================================================

    public String login(
            String phoneNumber,
            String password) {

        if (phoneNumber == null ||
                password == null) {

            throw new RuntimeException(
                    "Invalid mobile number or password"
            );
        }

        phoneNumber = phoneNumber.trim();

        User user =
                userRepository
                        .findByPhoneNumber(phoneNumber)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid mobile number or password"
                                )
                        );

        if (!passwordEncoder.matches(
                password,
                user.getPassword())) {

            throw new RuntimeException(
                    "Invalid mobile number or password"
            );
        }

        return jwtService.generateToken(
                user.getPhoneNumber(),
                user.getRole()
        );
    }

    // =========================================================
    // FORGOT PASSWORD - STEP 1
    // SEND OTP
    // =========================================================

    public String sendForgotPasswordOtp(String email) { return sendEmailOtp(email, false); }

    public String resendForgotPasswordOtp(String email) { return sendEmailOtp(email, true); }

    private synchronized String sendEmailOtp(String email, boolean resend) {
        if (email == null || email.isBlank() || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new RuntimeException("A valid email address is required");
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new RuntimeException("No account found with this email address"));
        if (!user.isEmailVerified()) throw new RuntimeException("Email address is not verified");
        Instant now = Instant.now(clock);
        EmailOtp previous = emailOtps.get(normalizedEmail);
        if (previous != null && now.isBefore(previous.lastSent.plusSeconds(RESEND_COOLDOWN_SECONDS)))
            throw new RuntimeException("Please wait before requesting another code");
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
        EmailOtp challenge = new EmailOtp(user.getId(), hash(otp), now.plusSeconds(OTP_TTL_SECONDS), now);
        emailOtps.put(normalizedEmail, challenge);
        try { emailService.sendPasswordResetOtp(user.getEmail(), otp); }
        catch (RuntimeException ex) { emailOtps.remove(normalizedEmail, challenge); throw new RuntimeException("Unable to send reset email. Please try again later"); }
        return normalizedEmail;
    }

    public void sendEmailVerification(String phoneNumber, String email) {
        User user = userRepository.findByPhoneNumber(phoneNumber).orElseThrow(() -> new RuntimeException("Account not found"));
        if (email == null || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new RuntimeException("A valid email address is required");
        String normalized = email.trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(normalized).ifPresent(existing -> { if (!existing.getId().equals(user.getId())) throw new RuntimeException("Email address is unavailable"); });
        EmailVerification old = emailVerifications.get(phoneNumber);
        Instant now = Instant.now(clock);
        if (old != null && now.isBefore(old.sentAt.plusSeconds(RESEND_COOLDOWN_SECONDS))) throw new RuntimeException("Please wait before requesting another code");
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
        EmailVerification challenge = new EmailVerification(normalized, hash(otp), now.plusSeconds(OTP_TTL_SECONDS), now);
        emailVerifications.put(phoneNumber, challenge);
        try { emailService.sendPasswordResetOtp(normalized, otp); }
        catch (RuntimeException e) { emailVerifications.remove(phoneNumber, challenge); throw new RuntimeException("Unable to send verification email"); }
    }

    public void verifyAndAssociateEmail(String phoneNumber, String code) {
        EmailVerification challenge = emailVerifications.get(phoneNumber);
        if (challenge == null) throw new RuntimeException("Invalid or expired verification code");
        synchronized (challenge) {
            if (Instant.now(clock).isAfter(challenge.expiresAt) || challenge.attempts >= MAX_OTP_ATTEMPTS) { emailVerifications.remove(phoneNumber, challenge); throw new RuntimeException("Invalid or expired verification code"); }
            challenge.attempts++;
            if (code == null || !constantTimeEquals(challenge.codeHash, hash(code.trim()))) throw new RuntimeException("Invalid verification code");
            User user = userRepository.findByPhoneNumber(phoneNumber).orElseThrow(() -> new RuntimeException("Account not found"));
            user.setEmail(challenge.email);
            user.setEmailVerified(true);
            userRepository.save(user);
            emailVerifications.remove(phoneNumber, challenge);
        }
    }

    // =========================================================
    // FORGOT PASSWORD - STEP 2
    // VERIFY OTP
    // =========================================================

    public String verifyForgotPasswordOtp(String email, String code) {
        String key = email == null ? "" : email.trim().toLowerCase();
        EmailOtp challenge = emailOtps.get(key);
        if (challenge == null) throw new RuntimeException("Invalid or expired OTP");
        synchronized (challenge) {
            if (Instant.now(clock).isAfter(challenge.expiresAt)) { emailOtps.remove(key, challenge); throw new RuntimeException("Invalid or expired OTP"); }
            if (challenge.attempts >= MAX_OTP_ATTEMPTS) { emailOtps.remove(key, challenge); throw new RuntimeException("OTP attempt limit exceeded"); }
            challenge.attempts++;
            if (code == null || !constantTimeEquals(challenge.codeHash, hash(code.trim())))
                throw new RuntimeException("Invalid OTP");
            emailOtps.remove(key, challenge);
            String token = UUID.randomUUID().toString() + UUID.randomUUID();
            resetTokens.put(hash(token), new ResetToken(challenge.userId, Instant.now(clock).plusSeconds(RESET_TOKEN_TTL_SECONDS)));
            return token;
        }
    }

    // =========================================================
    // STRONG PASSWORD VALIDATION
    // =========================================================

    private boolean isStrongPassword(
            String password) {

        if (password == null ||
                password.length() < 6) {

            return false;
        }

        boolean hasUppercase =
                password.matches(".*[A-Z].*");

        boolean hasNumber =
                password.matches(".*\\d.*");

        boolean hasSpecial =
                password.matches(
                        ".*[^A-Za-z0-9].*"
                );

        return hasUppercase &&
                hasNumber &&
                hasSpecial;
    }

    // =========================================================
    // FORGOT PASSWORD - STEP 3
    // RESET PASSWORD
    // =========================================================

    public void resetPassword(String resetToken, String newPassword) {
        if (resetToken == null || resetToken.isBlank()) throw new RuntimeException("A valid reset token is required");

        if (!isStrongPassword(newPassword)) {

            throw new RuntimeException(
                    "Password must be at least 6 characters and contain " +
                    "one uppercase letter, one number, and one special character."
            );
        }

        String tokenHash = hash(resetToken.trim());
        ResetToken token = resetTokens.remove(tokenHash);
        if (token == null || Instant.now(clock).isAfter(token.expiresAt)) throw new RuntimeException("Invalid or expired reset token");
        User user = userRepository.findById(token.userId).orElseThrow(() -> new RuntimeException("User not found"));

        // BCrypt hash
        user.setPassword(
                passwordEncoder.encode(
                        newPassword
                )
        );

        userRepository.save(user);

    }

    private String hash(String value) {
        try { return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private boolean constantTimeEquals(String left, String right) {
        return java.security.MessageDigest.isEqual(left.getBytes(java.nio.charset.StandardCharsets.UTF_8), right.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    private static final class EmailOtp {
        final Long userId; final String codeHash; final Instant expiresAt; final Instant lastSent; int attempts;
        EmailOtp(Long userId, String codeHash, Instant expiresAt, Instant lastSent) { this.userId=userId; this.codeHash=codeHash; this.expiresAt=expiresAt; this.lastSent=lastSent; }
    }
    private static final class ResetToken {
        final Long userId; final Instant expiresAt;
        ResetToken(Long userId, Instant expiresAt) { this.userId=userId; this.expiresAt=expiresAt; }
    }
    private static final class EmailVerification {
        final String email; final String codeHash; final Instant expiresAt; final Instant sentAt; int attempts;
        EmailVerification(String email, String codeHash, Instant expiresAt, Instant sentAt) { this.email=email; this.codeHash=codeHash; this.expiresAt=expiresAt; this.sentAt=sentAt; }
    }
}
