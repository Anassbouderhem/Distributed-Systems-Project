package net.bouderhem.anass.creditservice.repository;

import net.bouderhem.anass.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    void deleteByClientId(String clientId);
}
