package ma.enset.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Un compte Telegram (chatId) <-> un client E-Bank, dans les deux sens. */
@Entity
@Table(name = "telegram_link")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelegramLink {
    @Id
    private String id;
    @Column(nullable = false, unique = true)
    private String customerId;
    @Column(nullable = false, unique = true)
    private String chatId;
    private Instant linkedAt;
}
