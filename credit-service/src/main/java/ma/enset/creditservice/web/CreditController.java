package ma.enset.creditservice.web;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.dtos.DecisionRequestDTO;
import ma.enset.creditservice.services.CreditService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/credits")
@AllArgsConstructor
public class CreditController {
    private CreditService creditService;

    // Le client est celui du token JWT : on ignore tout customerId envoyé dans le body
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditResponseDTO submit(@Valid @RequestBody CreditRequestDTO creditRequestDTO,
                                    Authentication auth) {
        creditRequestDTO.setCustomerId(auth.getName());
        return creditService.submit(creditRequestDTO);
    }

    // CLIENT : toujours "mes demandes" (le paramètre est ignoré)
    // ADVISOR : ?customerId=xxx pour filtrer, sans paramètre => toutes
    @GetMapping
    public List<CreditResponseDTO> getAll(@RequestParam(required = false) String customerId,
                                          Authentication auth) {
        if (isClient(auth)) {
            return creditService.getByCustomer(auth.getName());
        }
        if (customerId != null && !customerId.isBlank()) {
            return creditService.getByCustomer(customerId);
        }
        return creditService.getAll();
    }

    // CLIENT : uniquement sa propre demande, sinon 403
    @GetMapping("/{reference}")
    public CreditResponseDTO getByReference(@PathVariable String reference, Authentication auth) {
        CreditResponseDTO credit = creditService.getByReference(reference);
        if (isClient(auth) && !auth.getName().equals(credit.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette demande ne vous appartient pas");
        }
        return credit;
    }

    // Réservé au conseiller (règle dans SecurityConfig) ; decidedBy = conseiller du token
    @PutMapping("/{reference}/decision")
    public CreditResponseDTO decide(@PathVariable String reference,
                                    @Valid @RequestBody DecisionRequestDTO decisionRequestDTO,
                                    Authentication auth) {
        decisionRequestDTO.setDecidedBy(auth.getName());
        return creditService.decide(reference, decisionRequestDTO);
    }

    private boolean isClient(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"));
    }
}
