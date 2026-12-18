package ma.enset.creditservice.mappers;

import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.entities.Credit;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class CreditMapper {

    public Credit fromRequestDTO(CreditRequestDTO dto) {
        Credit credit = new Credit();
        BeanUtils.copyProperties(dto, credit);
        return credit;
    }

    public CreditResponseDTO fromEntity(Credit credit) {
        CreditResponseDTO dto = new CreditResponseDTO();
        BeanUtils.copyProperties(credit, dto);
        return dto;
    }
}
