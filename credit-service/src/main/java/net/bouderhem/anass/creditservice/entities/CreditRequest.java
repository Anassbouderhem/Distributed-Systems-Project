package net.bouderhem.anass.creditservice.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.bouderhem.anass.creditservice.enums.Channel;
import net.bouderhem.anass.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditRequest {
    @Id
    private String reference;
    @Column(nullable = false)
    private String clientId;          // "sub" du token Keycloak
    @Column(nullable = false)
    private BigDecimal amount;
    private int durationMonths;
    @Enumerated(EnumType.STRING)
    private CreditStatus status;
    @Enumerated(EnumType.STRING)
    private Channel channel;
    private Instant createdAt;
    private Instant decidedAt;
    private String decidedBy;
    private String decisionReason;
    @Version
    private Long version;             // empêche deux décisions simultanées

    public CreditRequest(String clientId, BigDecimal amount, int durationMonths, Channel channel) {
        this.reference = "CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.clientId = clientId;
        this.amount = amount;
        this.durationMonths = durationMonths;
        this.channel = channel;
        this.status = CreditStatus.EN_ATTENTE;
        this.createdAt = Instant.now();
    }

    public void decide(boolean accepted, String reason, String advisorId) {
        if (status != CreditStatus.EN_ATTENTE) {
            throw new IllegalStateException("Demande déjà traitée : " + reference);
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Le motif est obligatoire");
        }
        this.status = accepted ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE;
        this.decisionReason = reason;
        this.decidedBy = advisorId;
        this.decidedAt = Instant.now();
    }
}