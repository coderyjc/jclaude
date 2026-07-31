package org.jclaude.llm;

import org.jclaude.core.AssistantMessage;
import org.jclaude.core.Message;
import org.jclaude.tool.ToolDefinition;

import java.util.List;

public interface LlmClient {

    AssistantMessage chat(List<Message> messages, List<ToolDefinition> tools);

}
