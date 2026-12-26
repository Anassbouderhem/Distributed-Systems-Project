package net.bouderhem.anass.creditservice.repository;

import net.bouderhem.anass.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, String> {
    boolean existsByClientId(String clientId);
}
