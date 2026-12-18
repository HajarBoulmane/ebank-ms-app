package ma.enset.creditservice.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardDTO {
    private long total;
    private long pending;
    private long accepted;
    private long refused;
    /** Délai moyen dépôt -> décision, en minutes, sur les demandes traitées (null s'il n'y en a pas). */
    private Double averageDecisionDelayMinutes;
    /** Même indicateurs pour les deux canaux : répartition des demandes par canal. */
    private Map<String, Long> byChannel;
}
