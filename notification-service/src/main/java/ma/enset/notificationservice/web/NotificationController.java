package ma.enset.notificationservice.web;

import lombok.RequiredArgsConstructor;
import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.services.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    // Pour l'instant customerId en paramètre. Au step Keycloak : identité du JWT.
    @GetMapping
    public List<Notification> myNotifications(@RequestParam String customerId) {
        return notificationService.myNotifications(customerId);
    }

    @PutMapping("/{id}/seen")
    public Notification markSeen(@PathVariable String id) {
        return notificationService.markSeen(id);
    }
}
