package ma.enset.creditservice.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LinkConfirmRequestDTO {
    @NotBlank
    private String code;
    @NotBlank
    private String chatId;
}
