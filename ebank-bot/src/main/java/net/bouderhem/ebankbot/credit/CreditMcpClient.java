package net.bouderhem.ebankbot.credit;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.Map;

@Component
public class CreditMcpClient {

    public record McpText(String type, String text) {
    }

    private final ToolCallbackProvider tools;
    private final JsonMapper mapper;

    public CreditMcpClient(ToolCallbackProvider tools, JsonMapper mapper) {
        this.tools = tools;
        this.mapper = mapper;
    }

    public String link(String chatId, String code) {
        return call("internal_link_telegram", Map.of("chatId", chatId, "code", code));
    }

    public String status(String chatId) {
        return call("internal_telegram_status", Map.of("chatId", chatId));
    }

    public String check(double amount, int durationMonths) {
        return call("internal_check_credit", Map.of("amount", amount, "durationMonths", durationMonths));
    }

    public String submit(String chatId, double amount, int durationMonths) {
        return call("internal_submit_credit",
                Map.of("chatId", chatId, "amount", amount, "durationMonths", durationMonths));
    }

    public String myRequests(String chatId) {
        return call("my_credit_requests", Map.of(), new ToolContext(Map.of("chatId", chatId)));
    }

    private String call(String toolName, Map<String, Object> arguments) {
        return call(toolName, arguments, null);
    }

    private String call(String toolName, Map<String, Object> arguments, ToolContext toolContext) {
        ToolCallback tool = Arrays.stream(tools.getToolCallbacks())
                .filter(t -> t.getToolDefinition().name().endsWith(toolName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Outil MCP introuvable : " + toolName));
        String raw = tool.call(mapper.writeValueAsString(arguments), toolContext);
        McpText[] content = mapper.readValue(raw, McpText[].class);
        return content.length == 0 ? "" : content[0].text();
    }
}