package org.example.ebankbot.credit;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pont vers les outils MCP du credit-service.
 * C'est le code du bot (pas le LLM) qui appelle l'outil, et seulement après la confirmation explicite du client.
 */
@Component
public class CreditMcpGateway {

    private static final Pattern REFERENCE = Pattern.compile("CR-\\d{4}-[A-Z0-9]{8}");

    private final ToolCallbackProvider tools;
    private final Map<String, ToolCallback> cache = new ConcurrentHashMap<>();

    public CreditMcpGateway(ToolCallbackProvider tools) {
        this.tools = tools;
    }

    /** Outil MCP « submitCreditRequest » : renvoie la référence de la demande créée. */
    public String submitCreditRequest(String chatId, BigDecimal amount, int durationMonths) {
        String input = "{\"chatId\":\"" + chatId + "\""
                + ",\"amount\":" + amount.toPlainString()
                + ",\"durationMonths\":" + durationMonths + "}";
        String result = call("submitCreditRequest", input);
        Matcher m = REFERENCE.matcher(result);
        if (!m.find()) {
            throw new IllegalStateException("Réponse inattendue du service de crédit : " + result);
        }
        return m.group();
    }

    // @@GATEWAY-EXTENSION@@

    String call(String toolName, String jsonInput) {
        try {
            return tool(toolName).call(jsonInput);
        } catch (RuntimeException e) {
            cache.remove(toolName);   // on redécouvrira l'outil au prochain appel
            throw e;
        }
    }

    private ToolCallback tool(String name) {
        return cache.computeIfAbsent(name, n -> Arrays.stream(tools.getToolCallbacks())
                .filter(t -> t.getToolDefinition().name().contains(n))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Outil MCP introuvable : " + n)));
    }
}
