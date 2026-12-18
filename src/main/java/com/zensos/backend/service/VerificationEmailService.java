package com.zensos.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class VerificationEmailService {

    private final JavaMailSender mailSender;
    private final String fromAddress;

	public VerificationEmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress == null ? "" : fromAddress.trim();
    }

    public void sendCode(String email, String code) {
        send(
                email,
                "Your ZensusTech verification code",
                "Your ZensusTech verification code is " + code + ".\n\n"
                        + "It expires in 10 minutes. If you did not create an account, you can ignore this email.");
    }

    public void sendPasswordResetCode(String email, String code) {
        send(
                email,
                "Your ZensusTech password reset code",
                "Your ZensusTech password reset code is " + code + ".\n\n"
                        + "It expires in 10 minutes. If you did not ask to reset your password, you can ignore this email.");
    }

    public void sendInviteCode(String email, String code, String organizationName) {
        send(
                email,
                "Your ZensusTech organization invite",
                "You were invited to join " + organizationName + " on ZensusTech.\n\n"
                        + "Your invite code is " + code + ".\n\n"
                        + "It expires in 10 minutes. Open Accept invite in the app and enter this code.");
    }

    private void send(String email, String subject, String body) {
        if (fromAddress.isEmpty()) {
            throw new EmailDeliveryException(
                    "Email is not configured. Set spring.mail.username and spring.mail.password.");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            throw new EmailDeliveryException(
                    "Unable to send the verification email. Check the mail settings and try again.");
        }
    }
}
