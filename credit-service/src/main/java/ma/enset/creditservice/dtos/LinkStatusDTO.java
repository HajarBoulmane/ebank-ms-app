package ma.enset.creditservice.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LinkStatusDTO {
    private boolean linked;
    private Instant linkedAt;
}
