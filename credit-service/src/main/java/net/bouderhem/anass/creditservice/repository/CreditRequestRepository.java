package net.bouderhem.anass.creditservice.repository;

import net.bouderhem.anass.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, String> {
    List<CreditRequest> findByClientIdOrderByCreatedAtDesc(String clientId);
    List<CreditRequest> findByCreatedAtBetween(Instant from, Instant to);
}
