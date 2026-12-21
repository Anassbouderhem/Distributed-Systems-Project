package net.bouderhem.anass.creditservice.controllers;

import jakarta.validation.Valid;
import net.bouderhem.anass.creditservice.dto.CreditForm;
import net.bouderhem.anass.creditservice.dto.DecisionForm;
import net.bouderhem.anass.creditservice.entities.CreditRequest;
import net.bouderhem.anass.creditservice.enums.Channel;
import net.bouderhem.anass.creditservice.services.CreditService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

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
    public CreditRequest create(@RequestHeader("X-User-Id") String userId,
                                @Valid @RequestBody CreditForm form) {
        return service.create(userId, form, Channel.ANGULAR);
    }

    @GetMapping("/me")
    public List<CreditRequest> mine(@RequestHeader("X-User-Id") String userId) {
        return service.findMine(userId);
    }

    @GetMapping("/me/{reference}")
    public CreditRequest mine(@RequestHeader("X-User-Id") String userId,
                              @PathVariable String reference) {
        return service.findMine(userId, reference);
    }

    @GetMapping
    public List<CreditRequest> all() {
        return service.findAll();
    }

    @PutMapping("/{reference}/decision")
    public CreditRequest decide(@RequestHeader("X-User-Id") String userId,
                                @PathVariable String reference,
                                @Valid @RequestBody DecisionForm form) {
        return service.decide(reference, form, userId);
    }
}
