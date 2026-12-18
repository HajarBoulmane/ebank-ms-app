package ma.enset.creditservice;

import ma.enset.creditservice.entities.Credit;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.repositories.CreditRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@SpringBootApplication
public class CreditServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner start(CreditRepository creditRepository) {
        return args -> {
            creditRepository.save(Credit.builder()
                    .id(UUID.randomUUID().toString())
                    .reference("CR-SEED-0001")
                    .customerId("customer-1")
                    .amount(new BigDecimal("50000"))
                    .durationMonths(24)
                    .status(CreditStatus.PENDING)
                    .channel(Channel.ANGULAR)
                    .createdAt(Instant.now().minus(2, ChronoUnit.DAYS))
                    .build());

            creditRepository.save(Credit.builder()
                    .id(UUID.randomUUID().toString())
                    .reference("CR-SEED-0002")
                    .customerId("customer-1")
                    .amount(new BigDecimal("120000"))
                    .durationMonths(60)
                    .status(CreditStatus.PENDING)
                    .channel(Channel.TELEGRAM)
                    .createdAt(Instant.now().minus(1, ChronoUnit.DAYS))
                    .build());

            creditRepository.save(Credit.builder()
                    .id(UUID.randomUUID().toString())
                    .reference("CR-SEED-0003")
                    .customerId("customer-2")
                    .amount(new BigDecimal("30000"))
                    .durationMonths(12)
                    .status(CreditStatus.ACCEPTED)
                    .channel(Channel.ANGULAR)
                    .decisionReason("Dossier complet")
                    .decidedBy("advisor-1")
                    .createdAt(Instant.now().minus(5, ChronoUnit.DAYS))
                    .decidedAt(Instant.now().minus(4, ChronoUnit.DAYS))
                    .build());
        };
    }
}
