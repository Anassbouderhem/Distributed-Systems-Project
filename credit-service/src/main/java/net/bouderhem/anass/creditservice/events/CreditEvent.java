package net.bouderhem.anass.creditservice.events;

import net.bouderhem.anass.creditservice.entities.CreditRequest;

import java.math.BigDecimal;
import java.util.UUID;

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

    public static CreditEvent submitted(CreditRequest c) {
        return new CreditEvent(UUID.randomUUID().toString(), "CREDIT_SUBMITTED", c.getReference(),
                c.getClientId(), c.getAmount(), c.getDurationMonths(), c.getChannel().name(),
                c.getStatus().name(), null, c.getCreatedAt().toString());
    }

    public static CreditEvent decided(CreditRequest c) {
        return new CreditEvent(UUID.randomUUID().toString(), "CREDIT_DECIDED", c.getReference(),
                c.getClientId(), c.getAmount(), c.getDurationMonths(), c.getChannel().name(),
                c.getStatus().name(), c.getDecisionReason(), c.getDecidedAt().toString());
    }
}
