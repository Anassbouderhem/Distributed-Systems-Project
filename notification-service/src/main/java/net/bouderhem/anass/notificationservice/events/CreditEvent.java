package net.bouderhem.anass.notificationservice.events;

import java.math.BigDecimal;

public record CreditEvent(
        String eventId,
        String type,
        String reference,
        String clientId,
        BigDecimal amount,
        int durationMonths,
        String channel,
        String status,
        String reason,
        String occurredAt) {
}
