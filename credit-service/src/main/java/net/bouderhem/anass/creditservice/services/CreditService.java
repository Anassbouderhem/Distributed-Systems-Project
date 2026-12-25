package net.bouderhem.anass.creditservice.services;

import org.springframework.transaction.annotation.Transactional;
import net.bouderhem.anass.creditservice.dto.CreditForm;
import net.bouderhem.anass.creditservice.dto.CreditStats;
import net.bouderhem.anass.creditservice.dto.DecisionForm;
import net.bouderhem.anass.creditservice.entities.CreditRequest;
import net.bouderhem.anass.creditservice.enums.Channel;
import net.bouderhem.anass.creditservice.enums.CreditStatus;
import net.bouderhem.anass.creditservice.events.CreditEvent;
import net.bouderhem.anass.creditservice.repository.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional
public class CreditService {
    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher events;

    public CreditService(CreditRequestRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    public CreditRequest create(String clientId, CreditForm form, Channel channel) {
        CreditRequest saved = repository.save(
                new CreditRequest(clientId, form.amount(), form.durationMonths(), channel));
        events.publishEvent(CreditEvent.submitted(saved));
        return saved;
    }

    public CreditRequest decide(String reference, DecisionForm form, String advisorId) {
        CreditRequest credit = find(reference);
        credit.decide(form.accepted(), form.reason(), advisorId);
        events.publishEvent(CreditEvent.decided(credit));
        return credit;
    }

    public List<CreditRequest> findMine(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    public CreditRequest findMine(String clientId, String reference) {
        CreditRequest credit = find(reference);
        if (!credit.getClientId().equals(clientId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès interdit");
        }
        return credit;
    }

    public List<CreditRequest> findAll() {
        return repository.findAll();
    }

    private CreditRequest find(String reference) {
        return repository.findById(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    @Transactional()
    public CreditStats stats(LocalDate from, LocalDate to) {
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from == null ? null : from.atStartOfDay(zone).toInstant();
        Instant end = to == null ? null : to.plusDays(1).atStartOfDay(zone).toInstant();

        List<CreditRequest> list = repository.findAll().stream()
                .filter(c -> start == null || !c.getCreatedAt().isBefore(start))
                .filter(c -> end == null || c.getCreatedAt().isBefore(end))
                .toList();

        long pending = list.stream().filter(c -> c.getStatus() == CreditStatus.EN_ATTENTE).count();
        long accepted = list.stream().filter(c -> c.getStatus() == CreditStatus.ACCEPTEE).count();
        long refused = list.stream().filter(c -> c.getStatus() == CreditStatus.REFUSEE).count();

        var average = list.stream()
                .filter(c -> c.getDecidedAt() != null)
                .mapToDouble(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toMillis() / 1000.0)
                .average();

        return new CreditStats(pending, accepted, refused,
                average.isPresent() ? average.getAsDouble() : null);
    }
}