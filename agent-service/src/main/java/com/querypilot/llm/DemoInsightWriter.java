package com.querypilot.llm;

import com.querypilot.dto.QueryRows;
import org.springframework.stereotype.Service;

@Service
public class DemoInsightWriter implements InsightWriter {

    private final ResultNarrator narrator;

    public DemoInsightWriter(ResultNarrator narrator) {
        this.narrator = narrator;
    }

    @Override
    public String write(String question, QueryRows rows) {
        return narrator.narrate(question, rows);
    }
}
