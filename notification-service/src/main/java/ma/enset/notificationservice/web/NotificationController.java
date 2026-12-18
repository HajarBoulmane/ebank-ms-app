package ma.enset.notificationservice.web;

import lombok.RequiredArgsConstructor;
import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.services.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    // L'identité vient du JWT (preferred_username), plus du paramètre de l'URL
    @GetMapping
    public List<Notification> myNotifications(Authentication auth) {
        return notificationService.myNotifications(auth.getName());
    }

    @PutMapping("/{id}/seen")
    public Notification markSeen(@PathVariable String id, Authentication auth) {
        return notificationService.markSeen(id, auth.getName());
    }
}
