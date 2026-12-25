package net.bouderhem.anass.notificationservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {
    @Id
    @GeneratedValue
    private Long id;
    // unique = true : même si deux messages identiques arrivent en même temps, la base refuse le doublon
    @Column(nullable = false, unique = true)
    private String eventId;
    private String reference;
    @Column(nullable = false)
    private String clientId;
    private String status;
    @Column(length = 500)
    private String message;
    private Instant createdAt;

    public Notification(String eventId, String reference, String clientId, String status, String message) {
        this.eventId = eventId;
        this.reference = reference;
        this.clientId = clientId;
        this.status = status;
        this.message = message;
        this.createdAt = Instant.now();
    }
}