package com.querypilot.llm;

import com.querypilot.dto.QueryRows;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
public class SpringAiInsightWriter implements InsightWriter {

    private static final Logger log = LoggerFactory.getLogger(SpringAiInsightWriter.class);

    private final ChatClient chatClient;
    private final ResultNarrator narrator;

    public SpringAiInsightWriter(ChatClient chatClient, ResultNarrator narrator) {
        this.chatClient = chatClient;
        this.narrator = narrator;
    }

    @Override
    public String write(String question, QueryRows rows) {
        try {
            String summary = summarize(rows);
            String content = chatClient.prompt()
                    .system("""
                            你是数据分析师。只根据给出的 SQL 查询真实结果，用 2-3 句中文给出结论。
                            不要编造结果中不存在的数据，不要提出任何数据库写操作，不要输出 Markdown。
                            如果结果为空，就说明没有查到数据并给出一个温和的查询建议。
                            """)
                    .user("""
                            用户问题：%s

                            查询结果：
                            %s

                            请给出简短结论：
                            """.formatted(question, summary))
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                return narrator.narrate(question, rows);
            }
            return content.trim();
        } catch (Exception ex) {
            log.warn("结果解读失败，回退到确定性叙述: {}", ex.getMessage());
            return narrator.narrate(question, rows);
        }
    }

    private String summarize(QueryRows rows) {
        StringBuilder builder = new StringBuilder();
        builder.append("列：")
                .append(rows.columns().stream().map(column -> column.name()).collect(Collectors.joining(", ")))
                .append('\n');
        rows.rows().stream().limit(15).forEach(row -> builder.append(row).append('\n'));
        if (rows.truncated()) {
            builder.append("（结果已截断）\n");
        }
        return builder.toString();
    }
}
