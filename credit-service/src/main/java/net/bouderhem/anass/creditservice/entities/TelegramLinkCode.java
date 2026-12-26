package net.bouderhem.anass.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TelegramLinkCode {
    @Id
    private String code;
    @Column(nullable = false)
    private String clientId;
    private Instant expiresAt;

    public TelegramLinkCode(String code, String clientId, Instant expiresAt) {
        this.code = code;
        this.clientId = clientId;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }
}