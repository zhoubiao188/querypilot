package com.querypilot.llm;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class SpringAiSqlGenerator implements SqlGenerator {

    private final ChatClient chatClient;

    public SpringAiSqlGenerator(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @Override
    public SqlDraft generate(String question, String schemaPrompt, String previousError, int attempt) {
        long start = System.currentTimeMillis();
        String content = chatClient.prompt()
                .system(Text2SqlPrompts.SYSTEM)
                .user(Text2SqlPrompts.userPrompt(schemaPrompt, question, previousError, attempt))
                .call()
                .content();

        long latencyMs = System.currentTimeMillis() - start;
        String sql = SqlTextSanitizer.clean(content);
        return new SqlDraft(sql, "model: " + latencyMs + " ms");
    }
}
