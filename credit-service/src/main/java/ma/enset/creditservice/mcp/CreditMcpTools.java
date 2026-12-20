package ma.enset.creditservice.mcp;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.services.CreditService;
import ma.enset.creditservice.services.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Outils MCP du credit-service, appelés par le chatbot Telegram (compte de service, rôle BOT).
 * Le chatId vient du connecteur Telegram, jamais de l'utilisateur ni du LLM :
 * le client est retrouvé grâce à l'association faite depuis Angular (step 9).
 */
@Service
@AllArgsConstructor
public class CreditMcpTools {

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

    // @@MCP-TOOLS-EXTENSION@@
}
