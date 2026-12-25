package net.bouderhem.anass.notificationservice.repository;

import net.bouderhem.anass.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findByClientIdOrderByCreatedAtDesc(String clientId);
}
