package com.medicare.auth;

import com.medicare.config.MedicareProperties;
import com.medicare.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class SmtpPasswordResetMailDispatcher implements PasswordResetMailDispatcher {

    private static final Logger log = LoggerFactory.getLogger(SmtpPasswordResetMailDispatcher.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final MedicareProperties properties;
    private final Environment environment;

    public SmtpPasswordResetMailDispatcher(ObjectProvider<JavaMailSender> mailSenderProvider,
                                           MedicareProperties properties,
                                           Environment environment) {
        this.mailSenderProvider = mailSenderProvider;
        this.properties = properties;
        this.environment = environment;
    }

    @Override
    public void dispatchResetCode(User user, String formattedResetCode, Instant expiresAt) {
        if (environment.acceptsProfiles(Profiles.of("dev"))) {
            log.info("[DEV-ONLY] Password reset code generated for user={} code={} expiresAt={}",
                    user.getEmail(), formattedResetCode, expiresAt);
        }

        if (properties.mail() == null || !properties.mail().enabled()) {
            return;
        }

        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            log.warn("medicare.mail.enabled is true but JavaMailSender bean is unavailable");
            return;
        }

        boolean isArabic = "ar".equalsIgnoreCase(user.getPreferredLanguage());
        String baseResetUrl = properties.passwordReset() != null && properties.passwordReset().frontendResetUrl() != null
                ? properties.passwordReset().frontendResetUrl()
                : "http://localhost:5173/reset-password";
        String resetLink = baseResetUrl + "?code=" + formattedResetCode;

        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(properties.mail().from() != null ? properties.mail().from() : "no-reply@medicare.local");
        msg.setTo(user.getEmail());
        if (isArabic) {
            msg.setSubject("MediCare - رمز استعادة كلمة المرور");
            msg.setText("مرحباً " + user.getFullName() + ",\n\n"
                    + "لقد طلبت استعادة كلمة المرور لحسابك في MediCare.\n"
                    + "رمز الاستعادة الخاص بك: " + formattedResetCode + "\n"
                    + "أو عبر الرابط التالي: " + resetLink + "\n\n"
                    + "ينتهي هذا الرمز خلال 30 دقيقة. إذا لم تطلب هذا الإجراء، يرجى تجاهل الرسالة.");
        } else {
            msg.setSubject("MediCare - Password Reset Code");
            msg.setText("Hello " + user.getFullName() + ",\n\n"
                    + "You requested a password reset for your MediCare account.\n"
                    + "Your reset code: " + formattedResetCode + "\n"
                    + "Or open: " + resetLink + "\n\n"
                    + "This code expires in 30 minutes. If you did not request this, please ignore this email.");
        }

        try {
            sender.send(msg);
        } catch (MailException ex) {
            log.warn("Failed to send password reset email to userId={}: {}", user.getId(), ex.getMessage());
        }
    }
}
