package com.server.TIMS.notifications.application;

import com.server.TIMS.notifications.domain.NotificationChannel;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Component
public class EmailNotificationSender implements NotificationProvider {
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String fromAddress;
    private final String host;
    private BrandedEmailTemplateRenderer templateRenderer;

    public EmailNotificationSender(ObjectProvider<JavaMailSender> mailSenders,
                                  @Value("${app.mail.from:no-reply@tims.local}") String fromAddress,
                                  @Value("${spring.mail.host:}") String host) {
        this.mailSenders = mailSenders;
        this.fromAddress = fromAddress;
        this.host = host;
    }

    @Autowired(required = false)
    public void setTemplateRenderer(BrandedEmailTemplateRenderer templateRenderer) {
        this.templateRenderer = templateRenderer;
    }

    public String send(String recipient, String subject, String body) {
        JavaMailSender sender = mailSenders.getIfAvailable();
        if (sender == null) {
            throw new NotificationDeliveryException("SMTP email delivery is not configured", false);
        }
        try {
            if (templateRenderer != null) {
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
                helper.setFrom(fromAddress);
                helper.setTo(recipient);
                helper.setSubject(subject);
                helper.setText(body, templateRenderer.renderHtml(subject, body));
                sender.send(message);
            } else {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromAddress);
                message.setTo(recipient);
                message.setSubject(subject);
                message.setText(body);
                sender.send(message);
            }
            return null;
        } catch (MessagingException | MailException exception) {
            throw new NotificationDeliveryException("SMTP rejected the notification", true, exception);
        }
    }

    public boolean isConfigured() {
        return !host.isBlank() && mailSenders.getIfAvailable() != null;
    }

    public void testConnection() {
        JavaMailSender configuredSender = mailSenders.getIfAvailable();
        if (!isConfigured()) {
            throw new NotificationDeliveryException("SMTP is not configured", false);
        }
        if (!(configuredSender instanceof JavaMailSenderImpl configured)) {
            throw new NotificationDeliveryException("The configured mail sender does not support a safe connection probe", false);
        }

        JavaMailSenderImpl probe = new JavaMailSenderImpl();
        probe.setHost(configured.getHost());
        probe.setPort(configured.getPort());
        probe.setUsername(configured.getUsername());
        probe.setPassword(configured.getPassword());
        probe.setProtocol(configured.getProtocol());
        Properties properties = new Properties();
        properties.putAll(configured.getJavaMailProperties());
        String protocol = configured.getProtocol() == null ? "smtp" : configured.getProtocol();
        String timeoutPrefix = "mail." + protocol + ".";
        properties.setProperty(timeoutPrefix + "connectiontimeout", "5000");
        properties.setProperty(timeoutPrefix + "timeout", "5000");
        properties.setProperty(timeoutPrefix + "writetimeout", "5000");
        probe.setJavaMailProperties(properties);

        try {
            probe.testConnection();
        } catch (MessagingException | MailException exception) {
            throw new NotificationDeliveryException("SMTP connection or authentication failed", true, exception);
        }
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }
}
