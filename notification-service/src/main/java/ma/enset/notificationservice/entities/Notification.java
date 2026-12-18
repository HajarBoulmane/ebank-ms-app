package ma.enset.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "notification",
        uniqueConstraints = @UniqueConstraint(name = "uk_notification_event", columnNames = "eventId"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    @Id
    private String id;
    @Column(nullable = false)
    private String eventId;      // identifiant unique de l'événement Kafka -> idempotence
    private String customerId;
    private String reference;
    private String status;       // ACCEPTED | REFUSED
    @Column(length = 500)
    private String message;
    private Instant createdAt;
    private boolean seen;
}
