package ma.enset.creditservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import ma.enset.creditservice.entities.Credit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
public class CreditEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String createdTopic;
    private final String decidedTopic;

    public CreditEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                ObjectMapper objectMapper,
                                @Value("${credit.topics.created}") String createdTopic,
                                @Value("${credit.topics.decided}") String decidedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.createdTopic = createdTopic;
        this.decidedTopic = decidedTopic;
    }

    public void publishCreated(Credit credit) {
        publish(createdTopic, "CreditCreated", credit);
    }

    public void publishDecided(Credit credit) {
        publish(decidedTopic, "CreditDecided", credit);
    }

    private void publish(String topic, String type, Credit credit) {
        // On construit le message tout de suite (état de la demande à cet instant)...
        String json;
        try {
            Map<String, Object> data = objectMapper.convertValue(credit, new com.fasterxml.jackson.core.type.TypeReference<>() {});
            CreditEvent event = new CreditEvent(UUID.randomUUID().toString(), type, Instant.now(), credit.getReference(), data);
            json = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            log.error("Sérialisation impossible de l'événement {}", type, e);
            return;
        }
        String key = credit.getReference();

        // ... mais on ne l'envoie qu'APRÈS le commit en base (exigence du sujet)
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(topic, key, json);
                }
            });
        } else {
            send(topic, key, json);
        }
    }

    private void send(String topic, String key, String json) {
        try {
            kafkaTemplate.send(topic, key, json).whenComplete((res, ex) -> {
                if (ex != null) log.error("Échec d'envoi Kafka topic={} key={}", topic, key, ex);
                else log.info("Événement publié topic={} key={} partition={}", topic, key, res.getRecordMetadata().partition());
            });
        } catch (Exception e) {
            // Kafka indisponible : la demande reste enregistrée, on log l'erreur
            log.error("Kafka indisponible, événement non publié topic={} key={}", topic, key, e);
        }
    }
}
