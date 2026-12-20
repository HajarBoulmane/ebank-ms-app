package ma.enset.creditservice.mcp;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditResponseDTO;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.exceptions.CreditNotFoundException;
import ma.enset.creditservice.services.CreditService;
import ma.enset.creditservice.services.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Outils MCP du credit-service, appelés par le chatbot Telegram (compte de service, rôle BOT).
 * Le chatId vient du connecteur Telegram, jamais de l'utilisateur ni du LLM :
 * le client est retrouvé grâce à l'association faite depuis Angular (step 9).
 */
@Service
@AllArgsConstructor
public class CreditMcpTools {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Africa/Casablanca"));

    private TelegramLinkService telegramLinkService;
    private CreditService creditService;

    @McpTool(description = "Submit a credit request for the E-Bank customer linked to a Telegram chat. "
            + "Call it only after the customer explicitly confirmed the amount and the duration. "
            + "Returns the reference of the created request.")
    public String submitCreditRequest(
            @McpToolParam(description = "Telegram chat id, provided by the Telegram connector") String chatId,
            @McpToolParam(description = "Requested amount in MAD") BigDecimal amount,
            @McpToolParam(description = "Duration in months, from 1 to 360") int durationMonths) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Montant invalide");
        }
        if (durationMonths < 1 || durationMonths > 360) {
            throw new IllegalArgumentException("Durée invalide (1 à 360 mois)");
        }
        // 404 "Compte Telegram non associé" si le chat n'est lié à aucun client
        String customerId = telegramLinkService.customerOf(chatId).getCustomerId();

        // Même service que l'API REST : mêmes validations, même référence, même événement Kafka
        CreditRequestDTO request = new CreditRequestDTO(customerId, amount, durationMonths, Channel.TELEGRAM);
        return creditService.submit(request).getReference();
    }

    // ---------------------------------------------------------------- extension : suivi des demandes

    @McpTool(description = "List the credit requests (newest first, at most 10) of the E-Bank customer linked to a Telegram chat. "
            + "Only the requests of that customer are returned.")
    public String listMyCreditRequests(
            @McpToolParam(description = "Telegram chat id, provided by the Telegram connector") String chatId) {

        String customerId = telegramLinkService.customerOf(chatId).getCustomerId();
        List<CreditResponseDTO> requests = creditService.getByCustomer(customerId);
        if (requests.isEmpty()) {
            return "Tu n'as aucune demande de crédit pour le moment.";
        }
        return requests.stream()
                .limit(10)
                .map(c -> "• " + c.getReference() + " : " + plain(c.getAmount()) + " MAD sur "
                        + c.getDurationMonths() + " mois, " + statusFr(c.getStatus()))
                .collect(Collectors.joining("\n"));
    }

    @McpTool(description = "Get the status and the advisor decision of one credit request by its reference. "
            + "Works only for a request that belongs to the customer linked to the Telegram chat.")
    public String getCreditRequestStatus(
            @McpToolParam(description = "Telegram chat id, provided by the Telegram connector") String chatId,
            @McpToolParam(description = "Reference of the request, for example CR-2026-AB12CD34") String reference) {

        String customerId = telegramLinkService.customerOf(chatId).getCustomerId();
        String notFound = "Aucune demande ne correspond à cette référence dans ton compte.";
        CreditResponseDTO c;
        try {
            c = creditService.getByReference(reference.trim().toUpperCase());
        } catch (CreditNotFoundException e) {
            return notFound;
        }
        // La demande d'un autre client est traitée comme inexistante : on ne révèle rien
        if (!customerId.equals(c.getCustomerId())) {
            return notFound;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Référence : ").append(c.getReference()).append('\n')
                .append("Statut : ").append(statusFr(c.getStatus())).append('\n')
                .append("Montant : ").append(plain(c.getAmount())).append(" MAD sur ")
                .append(c.getDurationMonths()).append(" mois\n")
                .append("Déposée le ").append(DATE_TIME.format(c.getCreatedAt()))
                .append(" (").append(c.getChannel()).append(')');
        if (c.getStatus() != CreditStatus.PENDING) {
            sb.append("\nDécision du ").append(DATE_TIME.format(c.getDecidedAt()))
                    .append(" : ").append(statusFr(c.getStatus()))
                    .append("\nMotif : ").append(c.getDecisionReason());
        }
        return sb.toString();
    }

    private static String statusFr(CreditStatus status) {
        return switch (status) {
            case PENDING -> "En attente";
            case ACCEPTED -> "Acceptée";
            case REFUSED -> "Refusée";
        };
    }

    private static String plain(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
