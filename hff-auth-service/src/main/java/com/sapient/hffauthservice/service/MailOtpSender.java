package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.model.OtpPurpose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Sends OTPs by email. When no SMTP host is configured (local development), the OTP is written
 * to the log instead so the app still works end to end without a mail account.
 */
@Component
public class MailOtpSender implements OtpSender {

    private static final Logger log = LoggerFactory.getLogger(MailOtpSender.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String mailHost;
    private final String from;

    public MailOtpSender(ObjectProvider<JavaMailSender> mailSender,
                         @Value("${spring.mail.host:}") String mailHost,
                         @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.mailHost = mailHost;
        this.from = from;
    }

    @Override
    public void send(String email, String otp, OtpPurpose purpose) {
        String subject = purpose == OtpPurpose.RESET_PASSWORD
                ? "Hungry 4 Food - reset your password"
                : "Hungry 4 Food - verify your email";
        String text = "Your one-time code is " + otp + ". It expires in 5 minutes.\n\n"
                + "If you did not request this, you can ignore this email.";

        JavaMailSender sender = mailSender.getIfAvailable();
        if (!StringUtils.hasText(mailHost) || sender == null) {
            log.warn("[DEV MODE - no MAIL_HOST] OTP for {} ({}): {}", email, purpose, otp);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }
}
