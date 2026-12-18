package ma.enset.creditservice.services;

import ma.enset.creditservice.dtos.DashboardDTO;

import java.time.LocalDate;

public interface DashboardService {
    /** from / to : période de DÉPÔT, bornes incluses, optionnelles. */
    DashboardDTO getDashboard(LocalDate from, LocalDate to);
}
