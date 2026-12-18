package ma.enset.creditservice.repositories;

import ma.enset.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, String> {
    Optional<TelegramLink> findByCustomerId(String customerId);
    Optional<TelegramLink> findByChatId(String chatId);
    void deleteByCustomerId(String customerId);
    void deleteByChatId(String chatId);
}
