package net.bouderhem.anass.creditservice.mcp;

import jakarta.validation.Validator;
import net.bouderhem.anass.creditservice.dto.CreditForm;
import net.bouderhem.anass.creditservice.entities.CreditRequest;
import net.bouderhem.anass.creditservice.enums.Channel;
import net.bouderhem.anass.creditservice.services.CreditService;
import net.bouderhem.anass.creditservice.services.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class TelegramMcpTools {
    private static final String RULES = "Montant entre 1 000 et 1 000 000 MAD, durée entre 6 et 360 mois.";

    private final TelegramLinkService links;
    private final CreditService credits;
    private final Validator validator;

    public TelegramMcpTools(TelegramLinkService links, CreditService credits, Validator validator) {
        this.links = links;
        this.credits = credits;
        this.validator = validator;
    }

    @McpTool(name = "internal_link_telegram",
            description = "INTERNE bot Telegram : associe un chat Telegram à un client avec un code à usage unique. Retourne OK ou INVALID_CODE.")
    public String link(@McpToolParam(description = "Identifiant du chat Telegram") String chatId,
                       @McpToolParam(description = "Code à usage unique") String code) {
        return links.redeem(chatId, code) ? "OK" : "INVALID_CODE";
    }

    @McpTool(name = "internal_telegram_status",
            description = "INTERNE bot Telegram : indique si un chat est associé à un client. Retourne LINKED ou NOT_LINKED.")
    public String status(@McpToolParam(description = "Identifiant du chat Telegram") String chatId) {
        return links.clientIdOf(chatId).isPresent() ? "LINKED" : "NOT_LINKED";
    }

    @McpTool(name = "internal_check_credit",
            description = "INTERNE bot Telegram : valide un montant et une durée sans rien enregistrer. Retourne OK ou INVALID:message.")
    public String check(@McpToolParam(description = "Montant en MAD") double amount,
                        @McpToolParam(description = "Durée en mois") int durationMonths) {
        return isValid(amount, durationMonths) ? "OK" : "INVALID:" + RULES;
    }

    @McpTool(name = "internal_submit_credit",
            description = "INTERNE bot Telegram : enregistre une demande de crédit APRÈS confirmation explicite du client. Retourne OK:référence, NOT_LINKED ou INVALID:message.")
    public String submit(@McpToolParam(description = "Identifiant du chat Telegram") String chatId,
                         @McpToolParam(description = "Montant en MAD") double amount,
                         @McpToolParam(description = "Durée en mois") int durationMonths) {
        Optional<String> clientId = links.clientIdOf(chatId);
        if (clientId.isEmpty()) {
            return "NOT_LINKED";
        }
        if (!isValid(amount, durationMonths)) {
            return "INVALID:" + RULES;
        }
        // Même méthode de service que le canal Angular : mêmes règles, mêmes événements Kafka
        CreditRequest saved = credits.create(clientId.get(), toForm(amount, durationMonths), Channel.TELEGRAM);
        return "OK:" + saved.getReference();
    }

    private boolean isValid(double amount, int durationMonths) {
        // Mêmes contraintes (CreditForm) que l'API REST utilisée par Angular
        return Double.isFinite(amount) && validator.validate(toForm(amount, durationMonths)).isEmpty();
    }

    private CreditForm toForm(double amount, int durationMonths) {
        return new CreditForm(BigDecimal.valueOf(amount), durationMonths);
    }
}
