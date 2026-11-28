package com.klu.service;

import com.klu.entity.User;
import com.klu.repository.UserRepository;
import com.klu.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServicePasswordResetTests {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JwtService jwt = mock(JwtService.class);
    private final TwilioService twilio = mock(TwilioService.class);
    private final EmailService email = mock(EmailService.class);
    private final TestClock clock = new TestClock(Instant.parse("2026-01-01T00:00:00Z"));
    private final User user = new User();
    private AuthService service;

    @BeforeEach void setUp() {
        user.setId(7L); user.setEmail("farmer@example.com"); user.setPhoneNumber("9876543210"); user.setEmailVerified(true);
        when(users.findByEmailIgnoreCase("farmer@example.com")).thenReturn(Optional.of(user));
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(users.findByPhoneNumber("9876543210")).thenReturn(Optional.of(user));
        when(encoder.encode(any())).thenReturn("bcrypt-hash");
        service = new AuthService(users, encoder, jwt, twilio, email, clock);
    }

    private String issueOtp() throws Exception {
        service.sendForgotPasswordOtp("farmer@example.com");
        var captor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(email).sendPasswordResetOtp(eq("farmer@example.com"), captor.capture());
        return captor.getValue();
    }

    @Test void generatesSixDigitOtpAndAllowsSingleVerification() throws Exception {
        String otp = issueOtp();
        assertTrue(otp.matches("\\d{6}"));
        assertNotNull(service.verifyForgotPasswordOtp("farmer@example.com", otp));
        assertThrows(RuntimeException.class, () -> service.verifyForgotPasswordOtp("farmer@example.com", otp));
    }

    @Test void otpExpiresAfterFiveMinutes() throws Exception {
        String otp = issueOtp(); clock.advanceSeconds(301);
        assertThrows(RuntimeException.class, () -> service.verifyForgotPasswordOtp("farmer@example.com", otp));
    }

    @Test void resendHasSixtySecondCooldown() throws Exception {
        issueOtp();
        assertThrows(RuntimeException.class, () -> service.resendForgotPasswordOtp("farmer@example.com"));
        clock.advanceSeconds(60);
        assertDoesNotThrow(() -> service.resendForgotPasswordOtp("farmer@example.com"));
        verify(email, times(2)).sendPasswordResetOtp(eq("farmer@example.com"), anyString());
    }

    @Test void limitsOtpVerificationToFiveAttempts() throws Exception {
        String otp = issueOtp();
        for (int i = 0; i < 5; i++) assertThrows(RuntimeException.class, () -> service.verifyForgotPasswordOtp("farmer@example.com", "wrong"));
        assertThrows(RuntimeException.class, () -> service.verifyForgotPasswordOtp("farmer@example.com", otp));
    }

    @Test void resetTokenExpiresAndCannotBeUsedAgain() throws Exception {
        String token = service.verifyForgotPasswordOtp("farmer@example.com", issueOtp());
        clock.advanceSeconds(601);
        assertThrows(RuntimeException.class, () -> service.resetPassword(token, "Newpass1!"));
        assertThrows(RuntimeException.class, () -> service.resetPassword(token, "Newpass1!"));
    }

    @Test void resetTokenIsSingleUseAndRequired() throws Exception {
        assertThrows(RuntimeException.class, () -> service.resetPassword(null, "Newpass1!"));
        String token = service.verifyForgotPasswordOtp("farmer@example.com", issueOtp());
        service.resetPassword(token, "Newpass1!");
        assertEquals("bcrypt-hash", user.getPassword());
        assertThrows(RuntimeException.class, () -> service.resetPassword(token, "Newpass1!"));
    }

    @Test void authenticatedUserCanAssociateAndVerifyEmail() throws Exception {
        service.sendEmailVerification("9876543210", "new@example.com");
        var captor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(email).sendPasswordResetOtp(eq("new@example.com"), captor.capture());
        service.verifyAndAssociateEmail("9876543210", captor.getValue());
        assertEquals("new@example.com", user.getEmail());
        assertTrue(user.isEmailVerified());
        verify(users).save(user);
    }

    private static final class TestClock extends Clock {
        private final AtomicReference<Instant> instant;
        TestClock(Instant initial) { instant = new AtomicReference<>(initial); }
        void advanceSeconds(long seconds) { instant.updateAndGet(value -> value.plusSeconds(seconds)); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant.get(); }
    }
}
