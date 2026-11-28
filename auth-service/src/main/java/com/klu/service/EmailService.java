package com.klu.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private final JavaMailSender mailSender;
    private final String from;

    public EmailService(JavaMailSender mailSender,
                        @Value("${spring.mail.username:}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public void sendPasswordResetOtp(String recipient, String otp) {
        if (from == null || from.isBlank()) {
            throw new IllegalStateException("Email service is not configured");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("FARMORA password reset code");
        message.setText("Your FARMORA password reset code is " + otp
                + ". It expires in 5 minutes. If you did not request this, ignore this email.");
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            throw new IllegalStateException("Unable to deliver password reset email", ex);
        }
    }
}
