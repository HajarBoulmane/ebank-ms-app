package ma.enset.creditservice.events;

import java.time.Instant;
import java.util.Map;

/**
 * Enveloppe commune des événements de crédit.
 * eventId unique : sert à l'idempotence côté notification-service (step suivant).
 */
public record CreditEvent(
        String eventId,
        String eventType,      // CreditCreated | CreditDecided
        Instant occurredAt,
        String reference,      // = clé Kafka
        Map<String, Object> data
) {}
