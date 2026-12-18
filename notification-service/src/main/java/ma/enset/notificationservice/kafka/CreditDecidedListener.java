package ma.enset.notificationservice.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.notificationservice.services.NotificationService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreditDecidedListener {

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "${credit.topics.decided}", groupId = "notification-service")
    public void onCreditDecided(String payload) {
        CreditEvent event;
        try {
            event = objectMapper.readValue(payload, CreditEvent.class);
        } catch (JsonProcessingException e) {
            log.error("Message illisible, ignoré : {}", payload, e);
            return;
        }
        if (!"CreditDecided".equals(event.eventType())) {
            log.warn("Type d'événement inattendu {} : ignoré", event.eventType());
            return;
        }
        try {
            notificationService.handleDecision(event);
        } catch (DataIntegrityViolationException e) {
            // contrainte UNIQUE(eventId) violée : un autre thread a déjà créé la notification
            log.warn("Événement {} déjà traité (contrainte unique) : doublon ignoré", event.eventId());
        }
    }
}
