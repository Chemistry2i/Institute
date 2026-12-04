package com.server.TIMS.notifications.application;

import com.server.TIMS.notifications.domain.NotificationChannel;

public interface NotificationProvider {
    NotificationChannel channel();
    String send(String recipient, String subject, String body);
    boolean isConfigured();
}
