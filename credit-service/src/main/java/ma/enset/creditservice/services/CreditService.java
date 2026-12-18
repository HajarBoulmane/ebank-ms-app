package ma.enset.creditservice.services;

import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;

import java.util.List;

public interface CreditService {
    CreditResponseDTO submit(CreditRequestDTO creditRequestDTO);
    CreditResponseDTO getByReference(String reference);
    List<CreditResponseDTO> getAll();
}
