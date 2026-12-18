package ma.enset.creditservice.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditResponseDTO {
    private String reference;
    private String customerId;
    private BigDecimal amount;
    private int durationMonths;
    private CreditStatus status;
    private Channel channel;
    private String decisionReason;
    private String decidedBy;
    private Instant createdAt;
    private Instant decidedAt;
}
