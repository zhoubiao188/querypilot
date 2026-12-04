package com.querypilot.llm;

import com.querypilot.dto.QueryRows;

public interface InsightWriter {

    String write(String question, QueryRows rows);
}
