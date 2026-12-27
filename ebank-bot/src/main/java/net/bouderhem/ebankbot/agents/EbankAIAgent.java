package net.bouderhem.ebankbot.agents;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.Map;

@Service
public class EbankAIAgent {
    private ChatClient chatClient;
    private static final Logger log = LoggerFactory.getLogger(EbankAIAgent.class);

    public EbankAIAgent(ChatClient.Builder chatClient, ChatMemory chatMemory, ToolCallbackProvider tools){
        ToolCallbackProvider llmTools = () -> Arrays.stream(tools.getToolCallbacks())
                .filter(t -> !t.getToolDefinition().name().contains("internal_"))
                .toArray(ToolCallback[]::new);
        this.chatClient = chatClient
                .defaultSystem("""
                        Vous êtes un assistant qui se charge de répondre aux question de l'utilisateur
                        à propos des clients et des comptes bancaires, en fonction du contexte fourni.
                        Si aucun contexte n'est fourni, répond avec JE NE SAIS PAS
                        Si l'utilisateur veut demander un crédit, expliquez-lui de taper /credit.
                        Pour connaître l'état des demandes de crédit de l'utilisateur, utilisez l'outil my_credit_requests.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(llmTools)
                .build();
        log.info("Outils proposes au LLM : {}", Arrays.stream(llmTools.getToolCallbacks())
                .map(t -> t.getToolDefinition().name()).toList());
    }
    public String chat(Prompt prompt, String conversationId) {
        return chat(prompt, conversationId, Map.of());
    }

    public String chat(Prompt prompt, String conversationId, Map<String, Object> toolContext) {
        return chatClient.prompt(prompt)
                .advisors(a -> a.param("chat_memory_conversation_id", conversationId))
                .toolContext(toolContext)
                .call().content();
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId){
        return chatClient.prompt(prompt)
                .advisors(a -> a.param("chat_memory_conversation_id", conversationId))
                .stream().content();
    }
}
