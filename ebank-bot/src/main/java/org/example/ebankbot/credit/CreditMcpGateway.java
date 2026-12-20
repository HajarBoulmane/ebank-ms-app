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

    /** Outil MCP « listMyCreditRequests » : texte prêt à afficher (les demandes du client lié à ce chat). */
    public String listMyCreditRequests(String chatId) {
        return textOf(call("listMyCreditRequests", "{\"chatId\":\"" + chatId + "\"}"));
    }

    /** Outil MCP « getCreditRequestStatus » : statut et décision d'une demande du client lié à ce chat. */
    public String creditRequestStatus(String chatId, String reference) {
        String safeReference = reference.replaceAll("[^A-Za-z0-9-]", "");   // pas d'injection dans le JSON
        return textOf(call("getCreditRequestStatus",
                "{\"chatId\":\"" + chatId + "\",\"reference\":\"" + safeReference + "\"}"));
    }

    /** Le résultat d'un outil arrive sous la forme [{"type":"text","text":"..."}] : on en extrait le texte. */
    static String textOf(String raw) {
        if (raw == null) return "";
        String s = raw;
        int key = s.indexOf("\"text\"");
        if (key >= 0) {
            int colon = s.indexOf(':', key);
            int quote = colon >= 0 ? s.indexOf('"', colon + 1) : -1;
            if (quote >= 0) s = readJsonString(s, quote + 1);
        }
        s = s.trim();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = readJsonString(s, 1);   // texte encodé une 2e fois en JSON
        }
        return s;
    }

    private static String readJsonString(String s, int start) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> { }
                    case 'u' -> {
                        if (i + 4 < s.length()) {
                            sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(n);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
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
