package ma.enset.creditservice.web;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.DashboardDTO;
import ma.enset.creditservice.services.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard")
@AllArgsConstructor
public class DashboardController {

    private DashboardService dashboardService;

    // Réservé au conseiller (règle dans SecurityConfig)
    // Exemple : /api/dashboard?from=2026-12-01&to=2026-12-31
    @GetMapping
    public DashboardDTO getDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' doit être antérieur ou égal à 'to'");
        }
        return dashboardService.getDashboard(from, to);
    }
}
