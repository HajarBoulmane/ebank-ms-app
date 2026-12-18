package ma.enset.creditservice.services;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.entities.Credit;
import ma.enset.creditservice.repositories.CreditRepository;
import ma.enset.creditservice.dtos.DashboardDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@AllArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private CreditRepository creditRepository;

    @Override
    public DashboardDTO getDashboard(LocalDate from, LocalDate to) {
        Instant start = from != null ? from.atStartOfDay(ZoneId.systemDefault()).toInstant() : null;
        Instant end = to != null ? to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant() : null;   // borne exclusive = lendemain 00:00

        // filtre sur la date de dépôt (les 2 canaux sont dans la même table)
        List<Credit> credits = creditRepository.findAll().stream()
                .filter(c -> c.getCreatedAt() != null)
                .filter(c -> start == null || !c.getCreatedAt().isBefore(start))
                .filter(c -> end == null || c.getCreatedAt().isBefore(end))
                .toList();

        long pending = credits.stream().filter(c -> "PENDING".equals(c.getStatus().name())).count();
        long accepted = credits.stream().filter(c -> "ACCEPTED".equals(c.getStatus().name())).count();
        long refused = credits.stream().filter(c -> "REFUSED".equals(c.getStatus().name())).count();

        // délai moyen dépôt -> décision, uniquement pour les demandes traitées
        OptionalDouble avgSeconds = credits.stream()
                .filter(c -> !"PENDING".equals(c.getStatus().name()) && c.getDecidedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toSeconds())
                .average();
        Double avgMinutes = avgSeconds.isPresent()
                ? Math.round(avgSeconds.getAsDouble() / 60.0 * 100.0) / 100.0
                : null;

        Map<String, Long> byChannel = credits.stream().collect(Collectors.groupingBy(
                c -> c.getChannel() == null ? "UNKNOWN" : c.getChannel().name(),
                TreeMap::new, Collectors.counting()));

        return new DashboardDTO(credits.size(), pending, accepted, refused, avgMinutes, byChannel);
    }
}
