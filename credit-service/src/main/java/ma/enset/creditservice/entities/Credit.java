package ma.enset.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Credit {
    @Id
    private String id;
    @Column(unique = true)
    private String reference;
    private String customerId;
    private BigDecimal amount;
    private int durationMonths;
    @Enumerated(EnumType.STRING)
    private CreditStatus status;
    @Enumerated(EnumType.STRING)
    private Channel channel;
    private String decisionReason;
    private String decidedBy;
    private Instant createdAt;
    private Instant decidedAt;
}
