package org.jclaude.llm;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class AnthropicConfig {

    private static final int DEFAULT_MAX_TOKENS = 8000;

    private String baseUrl;

    private String apiKey;

    private String model;

    private String systemPrompt;

    private int maxTokens = DEFAULT_MAX_TOKENS;

}
