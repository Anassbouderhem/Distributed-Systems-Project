package net.bouderhem.anass.notificationservice.controllers;

import net.bouderhem.anass.notificationservice.entities.Notification;
import net.bouderhem.anass.notificationservice.services.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationRestController {
    private final NotificationService service;

    public NotificationRestController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.findMine(jwt.getSubject());
    }
}
