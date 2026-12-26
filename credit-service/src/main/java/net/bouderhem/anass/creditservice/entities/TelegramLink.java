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
public class TelegramLink {
    @Id
    private String chatId;
    @Column(nullable = false)
    private String clientId;      // "sub" du token Keycloak
    private Instant linkedAt;

    public TelegramLink(String chatId, String clientId) {
        this.chatId = chatId;
        this.clientId = clientId;
        this.linkedAt = Instant.now();
    }
}