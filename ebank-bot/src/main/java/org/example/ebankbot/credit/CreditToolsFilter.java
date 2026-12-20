package org.example.ebankbot.credit;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

import java.util.Arrays;
import java.util.List;

/**
 * L'agent IA (LLM) ne doit jamais pouvoir déposer ou consulter une demande de crédit lui-même :
 * ces outils MCP sont réservés au code du bot, qui y passe le chatId fourni par Telegram.
 */
public final class CreditToolsFilter {

    private static final List<String> RESERVED = List.of(
            "submitCreditRequest", "listMyCreditRequests", "getCreditRequestStatus");

    private CreditToolsFilter() {}

    public static ToolCallbackProvider withoutCreditTools(ToolCallbackProvider provider) {
        return new ToolCallbackProvider() {
            @Override
            public ToolCallback[] getToolCallbacks() {
                return Arrays.stream(provider.getToolCallbacks())
                        .filter(t -> RESERVED.stream().noneMatch(r -> t.getToolDefinition().name().contains(r)))
                        .toArray(ToolCallback[]::new);
            }
        };
    }
}
