package ma.enset.notificationservice.kafka;

import java.time.Instant;
import java.util.Map;

/** Même enveloppe que celle publiée par credit-service. */
public record CreditEvent(
        String eventId,
        String eventType,
        Instant occurredAt,
        String reference,
        Map<String, Object> data
) {}
