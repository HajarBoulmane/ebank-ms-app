package ma.enset.creditservice.repositories;

import ma.enset.creditservice.entities.Credit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRepository extends JpaRepository<Credit, String> {
    Optional<Credit> findByReference(String reference);
    List<Credit> findByCustomerIdOrderByCreatedAtDesc(String customerId);
}
