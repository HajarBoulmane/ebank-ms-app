package org.example.ebankbot.credit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dépôt d'une demande de crédit depuis Telegram : un déroulé guidé, écrit dans le code (pas dans le LLM).
 *
 *   /credit -> montant -> durée -> récapitulatif -> [Confirmer] -> outil MCP -> référence
 *
 * Tant que le client n'a pas confirmé explicitement, rien n'est envoyé au credit-service :
 * un échange interrompu (abandon, /cancel, expiration) ne crée donc jamais de demande.
 */
@Component
public class TelegramCreditFlow {

    private static final Logger log = LoggerFactory.getLogger(TelegramCreditFlow.class);
    private static final Duration DRAFT_TTL = Duration.ofMinutes(10);
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("10000000");
    private static final Pattern YEARS = Pattern.compile("^(\\d+)\\s*(ans?|years?)$");

    private enum Step { AMOUNT, DURATION, CONFIRM }

    /** Brouillon en mémoire (jamais en base) : il disparaît à l'annulation, à l'expiration ou au redémarrage. */
    private static final class Draft {
        final String id = UUID.randomUUID().toString().substring(0, 8);
        final String customerId;
        Step step = Step.AMOUNT;
        BigDecimal amount;
        int months;
        Instant updatedAt = Instant.now();

        Draft(String customerId) {
            this.customerId = customerId;
        }

        void touch() {
            updatedAt = Instant.now();
        }
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditApiClient api;
    private final CreditMcpGateway mcp;

    public TelegramCreditFlow(CreditApiClient api, CreditMcpGateway mcp) {
        this.api = api;
        this.mcp = mcp;
    }

    // ------------------------------------------------------------------ messages texte

    /** Vide = ce message n'est pas pour le flux de crédit : l'agent IA peut répondre. */
    public Optional<Reply> onText(long chatId, String text) {
        String t = text == null ? "" : text.trim();
        String cmd = command(t);

        if (cmd != null) {
            return Optional.of(switch (cmd) {
                case "/start", "/help" -> {
                    drafts.remove(chatId);
                    yield Reply.plain(help());
                }
                case "/link" -> link(chatId, argument(t));
                case "/credit" -> startCredit(chatId);
                case "/cancel" -> cancel(chatId);
                case "/demandes" -> myRequests(chatId);
                case "/statut" -> requestStatus(chatId, argument(t));
                // @@COMMANDS-EXTENSION@@
                default -> Reply.plain("Commande inconnue. Envoie /help pour voir ce que je sais faire.");
            });
        }

        Draft d = drafts.get(chatId);
        if (d == null) {
            return Optional.empty();
        }
        if (expired(d)) {
            drafts.remove(chatId, d);
            return Optional.of(Reply.plain("⌛ La saisie a expiré. Aucune demande n'a été créée.\nEnvoie /credit pour recommencer."));
        }
        return Optional.of(switch (d.step) {
            case AMOUNT -> askDuration(d, t);
            case DURATION -> askConfirmation(d, t);
            case CONFIRM -> confirmByText(chatId, d, t);
        });
    }

    // ------------------------------------------------------------------ boutons (callback)

    /** data = "credit:confirm:<id>" ou "credit:cancel:<id>" */
    public Reply onCallback(long chatId, String data) {
        String[] p = data == null ? new String[0] : data.split(":");
        if (p.length != 3 || !p[0].equals("credit")) {
            return Reply.plain("Action inconnue.");
        }
        Draft d = drafts.get(chatId);
        if (d == null || expired(d) || !d.id.equals(p[2]) || d.step != Step.CONFIRM) {
            if (d != null && expired(d)) {
                drafts.remove(chatId, d);
            }
            return stale();
        }
        if (p[1].equals("cancel")) {
            return drafts.remove(chatId, d) ? Reply.plain("❎ Demande annulée. Rien n'a été enregistré.") : stale();
        }
        return confirm(chatId, d);
    }

    // ------------------------------------------------------------------ étapes

    private Reply link(long chatId, String code) {
        if (code.isBlank()) {
            return Reply.plain("Pour associer ton compte, génère un code dans l'application web E-Bank (page « Telegram »), puis envoie :\n/link TON_CODE");
        }
        try {
            Optional<String> customer = api.confirmLink(code.trim().toUpperCase(Locale.ROOT), String.valueOf(chatId));
            if (customer.isPresent()) {
                return Reply.plain("✅ Compte associé à l'identité E-Bank « " + customer.get() + " ».\nTu peux maintenant déposer une demande avec /credit.");
            }
            return Reply.plain("❌ Code invalide ou expiré (il est valable 10 minutes et ne sert qu'une fois).\nGénère-en un nouveau dans l'application web.");
        } catch (RuntimeException e) {
            log.error("Association impossible chatId={} : {}", chatId, e.toString());
            return unavailable();
        }
    }

    private Reply startCredit(long chatId) {
        try {
            Optional<String> customer = api.customerOf(String.valueOf(chatId));
            if (customer.isEmpty()) {
                return notLinked();
            }
            Draft d = new Draft(customer.get());
            drafts.put(chatId, d);
            return Reply.plain("💳 Nouvelle demande de crédit pour « " + d.customerId + " ».\n\n"
                    + "Quel montant souhaites-tu emprunter (en MAD) ?\n"
                    + "(/cancel pour annuler à tout moment)");
        } catch (RuntimeException e) {
            log.error("Vérification du compte impossible chatId={} : {}", chatId, e.toString());
            return unavailable();
        }
    }

    private Reply askDuration(Draft d, String text) {
        BigDecimal amount = parseAmount(text);
        if (amount == null) {
            return Reply.plain("Montant invalide. Envoie un nombre positif (maximum 10 000 000), par exemple : 50000");
        }
        d.amount = amount;
        d.step = Step.DURATION;
        d.touch();
        return Reply.plain("Sur quelle durée (en mois, de 1 à 360) ?\nExemples : 24  ou  2 ans");
    }

    private Reply askConfirmation(Draft d, String text) {
        Integer months = parseMonths(text);
        if (months == null) {
            return Reply.plain("Durée invalide. Envoie un nombre de mois entre 1 et 360, par exemple : 24");
        }
        d.months = months;
        d.step = Step.CONFIRM;
        d.touch();
        return Reply.withButtons(recap(d), d.id);
    }

    private Reply confirmByText(long chatId, Draft d, String text) {
        String t = text.toLowerCase(Locale.ROOT);
        if (t.equals("oui") || t.equals("confirmer")) {
            return confirm(chatId, d);
        }
        if (t.equals("non") || t.equals("annuler")) {
            return cancel(chatId);
        }
        return Reply.withButtons("Pour valider, appuie sur « Confirmer » ou réponds OUI. (/cancel pour annuler)", d.id);
    }

    /** Seule étape qui appelle le credit-service, et seulement via l'outil MCP. */
    private Reply confirm(long chatId, Draft d) {
        // retrait atomique : un double clic ne peut pas créer deux demandes
        if (!drafts.remove(chatId, d)) {
            return stale();
        }
        try {
            // le lien a pu être supprimé depuis Angular pendant la saisie
            if (api.customerOf(String.valueOf(chatId)).isEmpty()) {
                return notLinked();
            }
            String reference = mcp.submitCreditRequest(String.valueOf(chatId), d.amount, d.months);
            log.info("Demande déposée depuis Telegram chatId={} customer={} reference={}", chatId, d.customerId, reference);
            return Reply.plain("✅ Demande enregistrée !\n\n"
                    + "Référence : " + reference + "\n"
                    + "Montant : " + d.amount.stripTrailingZeros().toPlainString() + " MAD\n"
                    + "Durée : " + d.months + " mois\n"
                    + "Statut : En attente\n\n"
                    + "Tu la retrouves aussi dans ton espace E-Bank.");
        } catch (RuntimeException e) {
            log.error("Dépôt Telegram impossible chatId={} : {}", chatId, e.toString());
            if (chainContains(e, "non associé")) {
                return notLinked();
            }
            // rien n'a été créé : on remet le brouillon pour permettre de réessayer
            d.touch();
            drafts.put(chatId, d);
            return Reply.withButtons("⚠️ Le service de crédit est momentanément indisponible.\n"
                    + "Ta demande n'a PAS été enregistrée.\n\n" + recap(d)
                    + "\n\nTu peux réessayer avec les boutons ci-dessous.", d.id);
        }
    }

    private Reply cancel(long chatId) {
        return drafts.remove(chatId) != null
                ? Reply.plain("❎ Demande annulée. Rien n'a été enregistré.")
                : Reply.plain("Aucune saisie en cours.");
    }

    private Reply myRequests(long chatId) {
        try {
            if (api.customerOf(String.valueOf(chatId)).isEmpty()) {
                return notLinked();
            }
            return Reply.plain("📋 Tes demandes de crédit\n\n" + mcp.listMyCreditRequests(String.valueOf(chatId))
                    + "\n\nDétail d'une demande : /statut RÉFÉRENCE");
        } catch (RuntimeException e) {
            log.error("Consultation impossible chatId={} : {}", chatId, e.toString());
            return unavailable();
        }
    }

    private Reply requestStatus(long chatId, String reference) {
        if (reference.isBlank()) {
            return Reply.plain("Envoie la référence de la demande, par exemple :\n/statut CR-2026-AB12CD34\n\nOu /demandes pour voir toutes tes demandes.");
        }
        try {
            if (api.customerOf(String.valueOf(chatId)).isEmpty()) {
                return notLinked();
            }
            return Reply.plain("🔎 " + mcp.creditRequestStatus(String.valueOf(chatId), reference));
        } catch (RuntimeException e) {
            log.error("Consultation impossible chatId={} : {}", chatId, e.toString());
            return unavailable();
        }
    }

    // @@METHODS-EXTENSION@@

    // ------------------------------------------------------------------ textes

    private String help() {
        return "👋 Bienvenue sur E-Bank !\n\n"
                + "• /link CODE : associer ton compte Telegram à ton identité E-Bank "
                + "(le code se génère dans l'application web, page « Telegram »)\n"
                + "• /credit : déposer une demande de crédit\n"
                + "• /demandes : voir mes demandes de crédit et leur statut\n"
                + "• /statut RÉFÉRENCE : détail et décision d'une demande\n"
                // @@HELP-EXTENSION@@
                + "• /cancel : annuler la saisie en cours\n\n"
                + "Tu peux aussi me poser des questions sur les clients et les comptes.";
    }

    private String recap(Draft d) {
        return "📋 Récapitulatif de ta demande de crédit\n\n"
                + "• Compte E-Bank : " + d.customerId + "\n"
                + "• Montant : " + d.amount.stripTrailingZeros().toPlainString() + " MAD\n"
                + "• Durée : " + d.months + " mois\n\n"
                + "Rien n'est enregistré tant que tu n'as pas confirmé.";
    }

    private Reply stale() {
        return Reply.plain("Cette demande n'est plus active (expirée, annulée ou déjà traitée).\n"
                + "Aucune nouvelle demande n'a été créée. Envoie /credit pour recommencer.");
    }

    private Reply notLinked() {
        return Reply.plain("🔒 Ton compte Telegram n'est pas encore associé à E-Bank.\n\n"
                + "1. Connecte-toi à l'application web E-Bank\n"
                + "2. Ouvre la page « Telegram » et clique sur « Générer un code »\n"
                + "3. Envoie-moi ici : /link TON_CODE");
    }

    private Reply unavailable() {
        return Reply.plain("⚠️ Le service est momentanément indisponible. Rien n'a été enregistré.\nRéessaie dans quelques instants.");
    }

    // ------------------------------------------------------------------ utilitaires

    private boolean expired(Draft d) {
        return Duration.between(d.updatedAt, Instant.now()).compareTo(DRAFT_TTL) > 0;
    }

    private static boolean chainContains(Throwable e, String fragment) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    /** "/credit@Ebank23Bot 1" -> "/credit" ; null si ce n'est pas une commande */
    static String command(String text) {
        if (!text.startsWith("/")) {
            return null;
        }
        String first = text.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        int at = first.indexOf('@');
        return at > 0 ? first.substring(0, at) : first;
    }

    static String argument(String text) {
        String[] parts = text.split("\\s+", 2);
        return parts.length > 1 ? parts[1].trim() : "";
    }

    /** "50000", "50 000", "50000 MAD", "50000,50" -> BigDecimal ; null si invalide */
    static BigDecimal parseAmount(String text) {
        String s = text.toLowerCase(Locale.ROOT)
                .replaceAll("(mad|dhs?|dirhams?)", "")
                .replaceAll("[\\s\\u00a0\\u202f]", "")
                .replace(',', '.');
        try {
            BigDecimal value = new BigDecimal(s);
            return value.signum() > 0 && value.compareTo(MAX_AMOUNT) <= 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** "24", "24 mois", "2 ans" -> nombre de mois entre 1 et 360 ; null si invalide */
    static Integer parseMonths(String text) {
        String s = text.toLowerCase(Locale.ROOT).trim();
        try {
            Matcher years = YEARS.matcher(s);
            int value = years.matches()
                    ? Integer.parseInt(years.group(1)) * 12
                    : Integer.parseInt(s.replaceAll("(mois|m)$", "").trim());
            return value >= 1 && value <= 360 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
