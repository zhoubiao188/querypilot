package com.querypilot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentConfig {

    /**
     * 统一注入 ChatClient。业务代码只依赖 ChatClient，
     * 切换 DashScope / DeepSeek / OpenAI 只需要改 application.yml。
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
