package net.bouderhem.anass.creditservice.controllers;

import net.bouderhem.anass.creditservice.dto.LinkCodeResponse;
import net.bouderhem.anass.creditservice.dto.LinkStatusResponse;
import net.bouderhem.anass.creditservice.entities.TelegramLinkCode;
import net.bouderhem.anass.creditservice.services.TelegramLinkService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/credits/telegram")
public class TelegramLinkRestController {
    private final TelegramLinkService service;

    public TelegramLinkRestController(TelegramLinkService service) {
        this.service = service;
    }

    @PostMapping("/link-code")
    public LinkCodeResponse linkCode(@AuthenticationPrincipal Jwt jwt) {
        TelegramLinkCode code = service.generateCode(jwt.getSubject());
        return new LinkCodeResponse(code.getCode(), code.getExpiresAt());
    }

    @GetMapping("/status")
    public LinkStatusResponse status(@AuthenticationPrincipal Jwt jwt) {
        return new LinkStatusResponse(service.hasLink(jwt.getSubject()));
    }
}
