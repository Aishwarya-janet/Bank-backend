package com.bank.bank_backend.service;

import com.bank.bank_backend.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends emails in the background (@Async). A mail failure is only logged: it must never
 * undo a password request or (later) a loan decision that already succeeded.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties props;

    public MailService(JavaMailSender mailSender, AppProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    @Async
    public void sendPasswordReset(String to, String resetLink) {
        send(to, "Reset your TrustBank password",
                "Hello,\n\nWe received a request to reset your TrustBank password.\n"
                + "Open this link within " + props.resetTokenMinutes() + " minutes:\n" + resetLink + "\n\n"
                + "If you did not ask for this, you can ignore this email.\n\nTrustBank");
    }

    private void send(String to, String subject, String body) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(props.mailFrom());
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
        } catch (MailException e) {
            log.warn("Could not send email to {}: {}", to, e.getMessage());
        }
    }
}