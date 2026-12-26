package net.bouderhem.anass.creditservice.services;

import org.springframework.transaction.annotation.Transactional;
import net.bouderhem.anass.creditservice.entities.TelegramLink;
import net.bouderhem.anass.creditservice.entities.TelegramLinkCode;
import net.bouderhem.anass.creditservice.repository.TelegramLinkCodeRepository;
import net.bouderhem.anass.creditservice.repository.TelegramLinkRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional
public class TelegramLinkService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final Duration CODE_VALIDITY = Duration.ofMinutes(10);

    private final SecureRandom random = new SecureRandom();
    private final TelegramLinkRepository links;
    private final TelegramLinkCodeRepository codes;

    public TelegramLinkService(TelegramLinkRepository links, TelegramLinkCodeRepository codes) {
        this.links = links;
        this.codes = codes;
    }

    // Appelé par un client authentifié depuis Angular
    public TelegramLinkCode generateCode(String clientId) {
        codes.deleteByClientId(clientId);   // un seul code actif par client
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return codes.save(new TelegramLinkCode(sb.toString(), clientId, Instant.now().plus(CODE_VALIDITY)));
    }

    // Appelé par le bot : le code est à usage unique
    public boolean redeem(String chatId, String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        Optional<TelegramLinkCode> found = codes.findById(normalized).filter(c -> !c.isExpired());
        if (found.isEmpty()) {
            return false;
        }
        links.save(new TelegramLink(chatId, found.get().getClientId()));
        codes.delete(found.get());
        return true;
    }

    @Transactional(readOnly = true)
    public Optional<String> clientIdOf(String chatId) {
        return links.findById(chatId).map(TelegramLink::getClientId);
    }

    @Transactional(readOnly = true)
    public boolean hasLink(String clientId) {
        return links.existsByClientId(clientId);
    }
}
