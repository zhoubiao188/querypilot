package com.querypilot.llm;

public interface SqlGenerator {

    SqlDraft generate(String question, String schemaPrompt, String previousError, int attempt);
}
