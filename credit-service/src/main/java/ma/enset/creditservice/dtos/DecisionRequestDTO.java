package ma.enset.creditservice.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.creditservice.enums.CreditStatus;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DecisionRequestDTO {
    // ACCEPTED ou REFUSED
    @NotNull
    private CreditStatus decision;
    // Motif obligatoire (accepter comme refuser)
    @NotBlank
    private String reason;
    // TODO (step Keycloak) : supprimé, le conseiller viendra du token JWT
    private String decidedBy;
}
