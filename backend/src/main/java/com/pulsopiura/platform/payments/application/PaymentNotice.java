package com.pulsopiura.platform.payments.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PaymentNotice(
        UUID id,
        String targetType,
        UUID targetId,
        UUID proofId,
        String action,
        int observationCount,
        Instant occurredAt,
        boolean read) {
    public record Inbox(List<PaymentNotice> items, long unread) {}
}
