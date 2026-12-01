package com.mixl.blog.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI ChatClient 配置
 * （ChatModel 由 starter 自动装配；ChatClient 因 spring.ai.chat.client.enabled=false 需手动构建）
 *
 * @author Mixl
 */
@Configuration
public class ChatClientConfig {

    /** 自建 Builder（替代被关闭的 ChatClientAutoConfiguration，避免其自动挂载 MCP 工具） */
    @Bean
    public ChatClient.Builder chatClientBuilder(ChatModel chatModel) {
        return ChatClient.builder(chatModel);
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
