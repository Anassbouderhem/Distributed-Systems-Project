package net.bouderhem.anass.notificationservice.services;

import net.bouderhem.anass.notificationservice.entities.Notification;
import net.bouderhem.anass.notificationservice.events.CreditEvent;
import net.bouderhem.anass.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public void handleDecision(CreditEvent event) {
        if (repository.existsByEventId(event.eventId())) {
            log.info("Evenement {} deja traite, aucune notification creee", event.eventId());
            return;
        }
        boolean accepted = "ACCEPTEE".equals(event.status());
        String message = "Votre demande " + event.reference() + " de " + event.amount().toPlainString()
                + " MAD a été " + (accepted ? "acceptée" : "refusée")
                + ". Motif : " + event.reason();
        try {
            repository.save(new Notification(event.eventId(), event.reference(),
                    event.clientId(), event.status(), message));
            log.info("Notification creee pour {} (evenement {})", event.reference(), event.eventId());
        } catch (DataIntegrityViolationException e) {
            log.info("Evenement {} deja traite (traitement concurrent)", event.eventId());
        }
    }

    public List<Notification> findMine(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }
}