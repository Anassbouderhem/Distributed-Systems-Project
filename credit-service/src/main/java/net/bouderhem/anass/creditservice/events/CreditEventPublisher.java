package net.bouderhem.anass.creditservice.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Component
public class CreditEventPublisher {
    public static final String SUBMITTED_TOPIC = "credit.submitted";
    public static final String DECIDED_TOPIC = "credit.decided";

    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;

    public CreditEventPublisher(KafkaTemplate<String, String> kafka, JsonMapper mapper) {
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {
        String topic = "CREDIT_SUBMITTED".equals(event.type()) ? SUBMITTED_TOPIC : DECIDED_TOPIC;
        try {
            kafka.send(topic, event.reference(), mapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Echec de publication {} pour {}", event.type(), event.reference(), error);
                        } else {
                            log.info("Evenement {} publie pour {}", event.type(), event.reference());
                        }
                    });
        } catch (Exception e) {
            log.error("Evenement {} non publie pour {}", event.type(), event.reference(), e);
        }
    }
}
