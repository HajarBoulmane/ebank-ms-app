package ma.enset.notificationservice.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.kafka.CreditEvent;
import ma.enset.notificationservice.repositories.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /** @return true si une notification a été créée, false si l'événement était déjà traité */
    public boolean handleDecision(CreditEvent event) {
        // 1re barrière d'idempotence : on a déjà vu cet eventId ?
        if (notificationRepository.existsByEventId(event.eventId())) {
            log.warn("Événement {} déjà traité : doublon ignoré", event.eventId());
            return false;
        }
        Map<String, Object> d = event.data();
        String status = String.valueOf(d.get("status"));
        String reason = firstNonNull(d, "decisionReason", "decisionComment", "reason", "decisionNote");

        String verdict = "ACCEPTED".equals(status) ? "acceptée" : "refusée";
        String message = "Votre demande de crédit " + event.reference() + " a été " + verdict
                + (reason != null ? ". Motif : " + reason : ".");

        // 2e barrière : la contrainte UNIQUE(eventId) en base (cas de 2 messages simultanés)
        notificationRepository.saveAndFlush(Notification.builder()
                .id(UUID.randomUUID().toString())
                .eventId(event.eventId())
                .customerId((String) d.get("customerId"))
                .reference(event.reference())
                .status(status)
                .message(message)
                .createdAt(Instant.now())
                .seen(false)
                .build());
        log.info("Notification créée pour la demande {} ({})", event.reference(), status);
        return true;
    }

    public List<Notification> myNotifications(String customerId) {
        return notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public Notification markSeen(String id, String customerId) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable"));
        if (!customerId.equals(n.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette notification ne vous appartient pas");
        }
        n.setSeen(true);
        return n;
    }

    private static String firstNonNull(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v != null && !v.toString().isBlank()) return v.toString();
        }
        return null;
    }
}
