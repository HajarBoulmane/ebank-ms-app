package ma.enset.creditservice.repositories;

import ma.enset.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    void deleteByCustomerIdAndUsedFalse(String customerId);
}
