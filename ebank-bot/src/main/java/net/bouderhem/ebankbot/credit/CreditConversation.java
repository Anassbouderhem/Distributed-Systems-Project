package net.bouderhem.ebankbot.credit;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class CreditConversation {
    private static final Logger log = LoggerFactory.getLogger(CreditConversation.class);
    private static final Duration DRAFT_TTL = Duration.ofMinutes(10);
    private static final Pattern MONTHS = Pattern.compile("^(\\d{1,4})\\s*(mois)?$", Pattern.CASE_INSENSITIVE);
    private static final Set<String> YES = Set.of("oui", "confirmer");
    private static final Set<String> NO = Set.of("non", "annuler");

    private static final String HELP = """
            Bienvenue sur E-Bank. Commandes disponibles :
            /link CODE : associer ce chat à votre compte E-Bank
            /credit : déposer une demande de crédit
            /cancel : annuler la demande en cours
            Vous pouvez aussi me poser des questions sur les clients et les comptes.""";
    private static final String NOT_LINKED = """
            Ce chat Telegram n'est pas encore associé à votre identité E-Bank.
            Connectez-vous à l'application web, ouvrez la page « Telegram », générez un code, puis envoyez-moi : /link VOTRE_CODE""";
    private static final String UNAVAILABLE =
            "Le service de crédit est momentanément indisponible. Aucune demande n'a été créée. Réessayez dans quelques minutes.";
    private static final String SUBMIT_UNCERTAIN =
            "Je n'ai pas pu confirmer l'enregistrement de votre demande (service indisponible). "
                    + "Vérifiez « Mes demandes » dans votre espace E-Bank avant de réessayer, pour éviter un doublon.";

    private enum Step { AMOUNT, DURATION, CONFIRM }

    private static final class Draft {
        Step step = Step.AMOUNT;
        BigDecimal amount;
        int durationMonths;
        Instant lastActivity = Instant.now();

        boolean isExpired() {
            return Instant.now().isAfter(lastActivity.plus(DRAFT_TTL));
        }

        void touch() {
            lastActivity = Instant.now();
        }
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditMcpClient credit;

    public CreditConversation(CreditMcpClient credit) {
        this.credit = credit;
    }

    public String handle(long chatId, String text) {
        try {
            return dispatch(chatId, text.trim());
        } catch (RuntimeException e) {
            log.error("Echec du dialogue de credit pour le chat {}", chatId, e);
            return UNAVAILABLE;
        }
    }

    private String dispatch(long chatId, String message) {
        String[] parts = message.split("\\s+", 2);
        String command = parts[0].toLowerCase(Locale.ROOT);
        int at = command.indexOf('@');
        if (at > 0) {
            command = command.substring(0, at);
        }

        switch (command) {
            case "/start", "/help" -> {
                return HELP;
            }
            case "/link" -> {
                return link(chatId, parts.length > 1 ? parts[1].trim() : "");
            }
            case "/credit" -> {
                return start(chatId);
            }
            case "/demandes" -> {
                return myRequests(chatId);
            }
            case "/cancel" -> {
                return cancel(chatId);
            }
            default -> {
            }
        }

        Draft draft = drafts.get(chatId);
        if (draft == null) {
            return null;
        }
        if (draft.isExpired()) {
            drafts.remove(chatId);
            return "Votre demande précédente a expiré sans confirmation : rien n'a été enregistré. Tapez /credit pour recommencer.";
        }
        draft.touch();
        return switch (draft.step) {
            case AMOUNT -> askAmount(draft, message);
            case DURATION -> askDuration(draft, message);
            case CONFIRM -> confirm(chatId, draft, message);
        };
    }

    private String link(long chatId, String code) {
        if (code.isEmpty()) {
            return "Utilisation : /link VOTRE_CODE (le code s'affiche dans l'application web, page Telegram).";
        }
        return "OK".equals(credit.link(String.valueOf(chatId), code))
                ? "Compte associé. Vous pouvez maintenant déposer une demande avec /credit."
                : "Code invalide ou expiré. Générez-en un nouveau dans l'application web.";
    }

    private String start(long chatId) {
        if (!"LINKED".equals(credit.status(String.valueOf(chatId)))) {
            return NOT_LINKED;
        }
        drafts.put(chatId, new Draft());
        return "Quel montant souhaitez-vous emprunter (en MAD) ? Tapez /cancel pour annuler.";
    }

    private String cancel(long chatId) {
        return drafts.remove(chatId) != null
                ? "Demande annulée. Rien n'a été enregistré."
                : "Aucune demande en cours.";
    }

    private String askAmount(Draft draft, String message) {
        BigDecimal amount = parseAmount(message);
        if (amount == null || amount.signum() <= 0) {
            return "Montant invalide. Saisissez un nombre positif, par exemple 50000. (/cancel pour annuler)";
        }
        draft.amount = amount;
        draft.step = Step.DURATION;
        return "Sur combien de mois ? (/cancel pour annuler)";
    }

    private String askDuration(Draft draft, String message) {
        Matcher matcher = MONTHS.matcher(message);
        if (!matcher.matches()) {
            return "Durée invalide. Saisissez un nombre de mois, par exemple 24. (/cancel pour annuler)";
        }
        int months = Integer.parseInt(matcher.group(1));
        String check = credit.check(draft.amount.doubleValue(), months);
        if (check.startsWith("INVALID:")) {
            draft.step = Step.AMOUNT;
            return check.substring("INVALID:".length())
                    + "\nRecommençons : quel montant souhaitez-vous emprunter (en MAD) ?";
        }
        draft.durationMonths = months;
        draft.step = Step.CONFIRM;
        return "Récapitulatif de votre demande :\n"
                + "- Montant : " + draft.amount.stripTrailingZeros().toPlainString() + " MAD\n"
                + "- Durée : " + months + " mois\n\n"
                + "Répondez OUI pour confirmer le dépôt, NON pour annuler. "
                + "Rien n'est enregistré tant que vous n'avez pas confirmé.";
    }

    private String confirm(long chatId, Draft draft, String message) {
        String answer = message.toLowerCase(Locale.ROOT);
        if (NO.contains(answer)) {
            drafts.remove(chatId);
            return "Demande annulée. Rien n'a été enregistré.";
        }
        if (!YES.contains(answer)) {
            return "Pour confirmer le dépôt, répondez OUI. Pour annuler, répondez NON.";
        }

        drafts.remove(chatId);
        String result;
        try {
            result = credit.submit(String.valueOf(chatId), draft.amount.doubleValue(), draft.durationMonths);
        } catch (RuntimeException e) {
            log.error("Depot Telegram non confirme pour le chat {}", chatId, e);
            return SUBMIT_UNCERTAIN;
        }

        if (result.startsWith("OK:")) {
            return "Demande enregistrée. Référence : " + result.substring("OK:".length())
                    + "\nStatut : En attente. Vous serez notifié dans votre espace E-Bank après la décision du conseiller.";
        }
        if ("NOT_LINKED".equals(result)) {
            return NOT_LINKED;
        }
        if (result.startsWith("INVALID:")) {
            return "Demande refusée : " + result.substring("INVALID:".length());
        }
        return SUBMIT_UNCERTAIN;
    }

    private static BigDecimal parseAmount(String text) {
        try {
            return new BigDecimal(text.replaceAll("[\\s\\u00A0]", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }
    private String myRequests(long chatId) {
        String result = credit.myRequests(String.valueOf(chatId));
        return switch (result) {
            case "NOT_LINKED" -> NOT_LINKED;
            case "NONE" -> "Vous n'avez aucune demande de crédit pour le moment. Tapez /credit pour en déposer une.";
            default -> "Vos dernières demandes :\n" + result;
        };
    }
}