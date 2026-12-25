package net.bouderhem.anass.creditservice.controllers;

import jakarta.validation.Valid;
import net.bouderhem.anass.creditservice.dto.CreditForm;
import net.bouderhem.anass.creditservice.dto.CreditStats;
import net.bouderhem.anass.creditservice.dto.DecisionForm;
import net.bouderhem.anass.creditservice.entities.CreditRequest;
import net.bouderhem.anass.creditservice.enums.Channel;
import net.bouderhem.anass.creditservice.services.CreditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credits")
public class CreditRestController {
    private final CreditService service;

    public CreditRestController(CreditService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest create(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody CreditForm form) {
        return service.create(jwt.getSubject(), form, Channel.ANGULAR);
    }

    @GetMapping("/me")
    public List<CreditRequest> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.findMine(jwt.getSubject());
    }

    @GetMapping("/me/{reference}")
    public CreditRequest mine(@AuthenticationPrincipal Jwt jwt,
                              @PathVariable String reference) {
        return service.findMine(jwt.getSubject(), reference);
    }

    @GetMapping
    public List<CreditRequest> all() {
        return service.findAll();
    }

    @PutMapping("/{reference}/decision")
    public CreditRequest decide(@AuthenticationPrincipal Jwt jwt,
                                @PathVariable String reference,
                                @Valid @RequestBody DecisionForm form) {
        return service.decide(reference, form, jwt.getSubject());
    }

    @GetMapping("/stats")
    public CreditStats stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.stats(from, to);
    }
}