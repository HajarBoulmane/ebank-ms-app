package ma.enset.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Code à usage unique, généré pour un client authentifié, valable quelques minutes. */
@Entity
@Table(name = "telegram_link_code")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLinkCode {
    @Id
    private String code;
    @Column(nullable = false)
    private String customerId;
    @Column(nullable = false)
    private Instant expiresAt;
    private boolean used;
}
