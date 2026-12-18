package ma.enset.creditservice.web;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.dtos.DecisionRequestDTO;
import ma.enset.creditservice.services.CreditService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/credits")
@AllArgsConstructor
public class CreditController {
    private CreditService creditService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditResponseDTO submit(@Valid @RequestBody CreditRequestDTO creditRequestDTO) {
        return creditService.submit(creditRequestDTO);
    }

    // ?customerId=xxx => "mes demandes" ; sans paramètre => toutes (conseiller)
    @GetMapping
    public List<CreditResponseDTO> getAll(@RequestParam(required = false) String customerId) {
        if (customerId != null && !customerId.isBlank()) {
            return creditService.getByCustomer(customerId);
        }
        return creditService.getAll();
    }

    @GetMapping("/{reference}")
    public CreditResponseDTO getByReference(@PathVariable String reference) {
        return creditService.getByReference(reference);
    }

    @PutMapping("/{reference}/decision")
    public CreditResponseDTO decide(@PathVariable String reference,
                                    @Valid @RequestBody DecisionRequestDTO decisionRequestDTO) {
        return creditService.decide(reference, decisionRequestDTO);
    }
}
