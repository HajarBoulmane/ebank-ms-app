package ma.enset.creditservice.services;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.entities.Credit;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.exceptions.CreditNotFoundException;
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
}
