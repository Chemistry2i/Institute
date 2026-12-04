package com.server.TIMS.notifications.domain;

public enum NotificationChannelStatus {
    QUEUE,
    PROCESSING,
    SENT,
    DELIVERED,
    FAILED,
    DEAD_LETTER
}
