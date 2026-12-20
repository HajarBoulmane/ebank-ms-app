package ma.enset.creditservice.services;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.dtos.DecisionRequestDTO;
import ma.enset.creditservice.entities.Credit;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.events.CreditEventPublisher;
import ma.enset.creditservice.exceptions.CreditAlreadyProcessedException;
import ma.enset.creditservice.exceptions.CreditNotFoundException;
import ma.enset.creditservice.exceptions.InvalidDecisionException;
import ma.enset.creditservice.mappers.CreditMapper;
import ma.enset.creditservice.repositories.CreditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@AllArgsConstructor
public class CreditServiceImpl implements CreditService {
    private CreditRepository creditRepository;
    private CreditMapper creditMapper;
    private CreditEventPublisher eventPublisher;

    @Override
    public CreditResponseDTO submit(CreditRequestDTO creditRequestDTO) {
        Credit credit = creditMapper.fromRequestDTO(creditRequestDTO);
        credit.setId(UUID.randomUUID().toString());
        credit.setReference("CR-" + Year.now().getValue() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        credit.setStatus(CreditStatus.PENDING);
        if (credit.getChannel() == null) {
            credit.setChannel(Channel.ANGULAR);
        }
        credit.setCreatedAt(Instant.now());
        Credit saved = creditRepository.save(credit);
        eventPublisher.publishCreated(saved);
        return creditMapper.fromEntity(saved);
    }

    @Override
    public CreditResponseDTO getByReference(String reference) {
        Credit credit = creditRepository.findByReference(reference)
                .orElseThrow(() -> new CreditNotFoundException(reference));
        return creditMapper.fromEntity(credit);
    }

    @Override
    public List<CreditResponseDTO> getAll() {
        return creditRepository.findAll().stream()
                .map(creditMapper::fromEntity)
                .toList();
    }

    @Override
    public List<CreditResponseDTO> getByCustomer(String customerId) {
        return creditRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(creditMapper::fromEntity)
                .toList();
    }

    @Override
    public CreditResponseDTO decide(String reference, DecisionRequestDTO decisionRequestDTO) {
        if (decisionRequestDTO.getDecision() != CreditStatus.ACCEPTED
                && decisionRequestDTO.getDecision() != CreditStatus.REFUSED) {
            throw new InvalidDecisionException();
        }
        Credit credit = creditRepository.findByReference(reference)
                .orElseThrow(() -> new CreditNotFoundException(reference));
        // Une demande traitée conserve sa décision
        if (credit.getStatus() != CreditStatus.PENDING) {
            throw new CreditAlreadyProcessedException(reference);
        }
        credit.setStatus(decisionRequestDTO.getDecision());
        credit.setDecisionReason(decisionRequestDTO.getReason());
        credit.setDecidedBy(decisionRequestDTO.getDecidedBy());
        credit.setDecidedAt(Instant.now());
        Credit saved = creditRepository.save(credit);
        eventPublisher.publishDecided(saved);
        return creditMapper.fromEntity(saved);
    }
}
