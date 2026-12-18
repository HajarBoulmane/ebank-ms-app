package ma.enset.notificationservice.repositories;

import ma.enset.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    boolean existsByEventId(String eventId);
    List<Notification> findByCustomerIdOrderByCreatedAtDesc(String customerId);
}
