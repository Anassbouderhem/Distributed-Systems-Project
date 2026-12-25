package net.bouderhem.anass.creditservice.config;

import net.bouderhem.anass.creditservice.events.CreditEventPublisher;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopics {
    @Bean
    NewTopic submittedTopic() {
        return TopicBuilder.name(CreditEventPublisher.SUBMITTED_TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic decidedTopic() {
        return TopicBuilder.name(CreditEventPublisher.DECIDED_TOPIC).partitions(3).replicas(1).build();
    }
}
