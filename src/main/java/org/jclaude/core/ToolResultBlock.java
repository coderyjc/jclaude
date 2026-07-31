package org.jclaude.core;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ToolResultBlock extends ContentBlock{

    private String toolUseId;

    private String content;

    public ToolResultBlock() {
        super("tool_result");
    }

    public ToolResultBlock(String toolUseId, String content) {
        super("tool_result");
        this.toolUseId = toolUseId;
        this.content = content;
    }
}
