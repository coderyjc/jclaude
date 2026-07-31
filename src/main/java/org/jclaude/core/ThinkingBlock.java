package org.jclaude.core;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ThinkingBlock extends ContentBlock{

    private String thinking;

    private String signature;

    public ThinkingBlock() {
        super("thinking");
    }

    public ThinkingBlock(String thinking, String signature) {
        super("thinking");
        this.thinking = thinking;
        this.signature = signature;
    }
}
