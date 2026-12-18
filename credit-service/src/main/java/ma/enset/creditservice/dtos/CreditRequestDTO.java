package ma.enset.creditservice.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.creditservice.enums.Channel;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditRequestDTO {
    // TODO (step Keycloak) : supprimé, le client viendra du token JWT
    @NotBlank
    private String customerId;
    @NotNull
    @Positive
    private BigDecimal amount;
    @Min(1)
    @Max(360)
    private int durationMonths;
    private Channel channel;
}
