package org.jclaude.hook;

import lombok.Getter;
import lombok.Setter;
import org.jclaude.core.Message;
import org.jclaude.core.ToolUseBlock;
import org.jclaude.tool.ToolResult;

import java.util.List;

@Setter
@Getter
public class HookContext {

    private String event;

    private String userPrompt;

    private List<Message> messages;

    private ToolUseBlock toolUse;

    private ToolResult toolResult;

    public HookContext(String event) {
        this.event = event;
    }

}
