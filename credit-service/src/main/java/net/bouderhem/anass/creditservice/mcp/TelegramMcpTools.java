package net.bouderhem.anass.creditservice.mcp;

import jakarta.validation.Validator;
import net.bouderhem.anass.creditservice.dto.CreditForm;
import net.bouderhem.anass.creditservice.entities.CreditRequest;
import net.bouderhem.anass.creditservice.enums.Channel;
import net.bouderhem.anass.creditservice.services.CreditService;
import net.bouderhem.anass.creditservice.services.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpMeta;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class TelegramMcpTools {
    private static final String RULES = "Montant entre 1 000 et 1 000 000 MAD, durée entre 6 et 360 mois.";

    private final TelegramLinkService links;
    private final CreditService credits;
    private final Validator validator;
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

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

    @McpTool(name = "my_credit_requests",
            description = "Liste les demandes de crédit du client qui discute avec le bot Telegram : référence, montant, durée, statut, "
                    + "date de dépôt et motif de la décision. Le client est identifié par le système, jamais par la conversation. "
                    + "Retourne NOT_LINKED si le chat n'est pas associé à un compte E-Bank, NONE si aucune demande ne correspond.")
    public String myCreditRequests(
            @McpToolParam(description = "Référence précise à consulter, par exemple CR-1A2B3C4D. Facultatif : sans référence, les demandes récentes sont listées.",
                    required = false) String reference,
            McpMeta meta) {
        Object chatId = meta == null ? null : meta.get("chatId");
        if (chatId == null) {
            return "NOT_LINKED";
        }
        Optional<String> clientId = links.clientIdOf(chatId.toString());
        if (clientId.isEmpty()) {
            return "NOT_LINKED";
        }
        List<CreditRequest> mine = credits.findMine(clientId.get()).stream()
                .filter(c -> reference == null || reference.isBlank()
                        || c.getReference().equalsIgnoreCase(reference.trim()))
                .limit(10)
                .toList();
        if (mine.isEmpty()) {
            return "NONE";
        }
        return mine.stream().map(this::describe).collect(Collectors.joining("\n"));
    }

    private String describe(CreditRequest c) {
        String label = switch (c.getStatus()) {
            case EN_ATTENTE -> "En attente";
            case ACCEPTEE -> "Acceptée";
            case REFUSEE -> "Refusée";
        };
        String line = c.getReference() + " : " + c.getAmount().stripTrailingZeros().toPlainString()
                + " MAD sur " + c.getDurationMonths() + " mois, " + label
                + ", déposée le " + DATE.format(c.getCreatedAt());
        return c.getDecisionReason() == null ? line : line + ", motif : " + c.getDecisionReason();
    }

    private boolean isValid(double amount, int durationMonths) {
        // Mêmes contraintes (CreditForm) que l'API REST utilisée par Angular
        return Double.isFinite(amount) && validator.validate(toForm(amount, durationMonths)).isEmpty();
    }

    private CreditForm toForm(double amount, int durationMonths) {
        return new CreditForm(BigDecimal.valueOf(amount), durationMonths);
    }
}
