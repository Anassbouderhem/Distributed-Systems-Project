package net.bouderhem.anass.notificationservice.events;

import net.bouderhem.anass.notificationservice.services.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class DecisionConsumer {
    private static final Logger log = LoggerFactory.getLogger(DecisionConsumer.class);
    private final NotificationService service;
    private final JsonMapper mapper;

    public DecisionConsumer(NotificationService service, JsonMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "credit.decided")
    public void onDecision(String payload) {
        CreditEvent event;
        try {
            event = mapper.readValue(payload, CreditEvent.class);
        } catch (Exception e) {
            log.error("Message illisible ignore : {}", payload, e);
            return;
        }
        service.handleDecision(event);
    }
}