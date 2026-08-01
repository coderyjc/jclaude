package org.jclaude.core;

import org.jclaude.llm.LlmClient;
import org.jclaude.tool.Tool;
import org.jclaude.tool.ToolDefinition;
import org.jclaude.tool.ToolRegistry;
import org.jclaude.tool.ToolResult;

import java.util.ArrayList;
import java.util.List;

/**
 * s01 的最小 Agent 循环。
 * 这个类只做三件事：把 history 发给模型、执行模型请求的工具、
 * 再把工具结果塞回 history 交给模型继续思考。
 */
public class AgentLoop {

    private static final int DEFAULT_MAX_TURNS = 20;

    private final LlmClient llmClient;
    private final ToolRegistry toolRegistry;
    private final AgentLoopListener listener;
    private final int maxTurns;

    public AgentLoop(LlmClient llmClient, List<Tool> tools) {
        this(llmClient, tools, new AgentLoopListener() {});
    }

    public AgentLoop(LlmClient llmClient, List<Tool> tools, AgentLoopListener listener) {
        this(llmClient, toRegistry(tools), listener, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry) {
        this(llmClient, toolRegistry, new AgentLoopListener() {}, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry, AgentLoopListener listener) {
        this(llmClient, toolRegistry, listener, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry, AgentLoopListener listener,
                     int maxTurns) {
        this.llmClient = llmClient;
        this.toolRegistry = toolRegistry;
        this.listener = listener;
        this.maxTurns = maxTurns;
    }

    public AssistantMessage run(String prompt) {
        List<Message> messages = new ArrayList<>();
        messages.add(Message.user(prompt));
        return run(messages);
    }

    public AssistantMessage run(List<Message> messages) {
        for (int turn = 0; turn < maxTurns; turn++) {
            AssistantMessage response = llmClient.chat(messages, toolDefinitions());
            listener.onAssistantMessage(response);
            messages.add(Message.assistant(response.getContent()));

            List<ToolResultBlock> toolResults = executeToolUses(response);
            if (!"tool_use".equals(response.getStopReason()) || toolResults.isEmpty()) {
                listener.onStop(response);
                return response;
            }

            messages.add(Message.toolResults(toolResults));
        }

        throw new IllegalStateException("Agent loop reached max turns: " + maxTurns);
    }

    private static ToolRegistry toRegistry(List<Tool> tools) {
        ToolRegistry registry = new ToolRegistry();
        for (Tool tool : tools) {
            registry.register(tool);
        }
        return registry;
    }

    private List<ToolDefinition> toolDefinitions() {
        return toolRegistry.definitions();
    }

    private List<ToolResultBlock> executeToolUses(AssistantMessage response) {
        List<ToolResultBlock> results = new ArrayList<>();
        for (ContentBlock block : response.getContent()) {
            if (block instanceof ToolUseBlock) {
                ToolUseBlock toolUse = (ToolUseBlock) block;
                listener.beforeToolUse(toolUse);
                ToolResult result = executeTool(toolUse);
                listener.afterToolUse(toolUse, result);
                results.add(new ToolResultBlock(toolUse.getId(), result.getContent()));
            }
        }
        return results;
    }

    private ToolResult executeTool(ToolUseBlock toolUse) {
        Tool tool = toolRegistry.find(toolUse.getName());
        if (tool == null) {
            return new ToolResult("Unknown tool: " + toolUse.getName());
        }
        return tool.execute(toolUse.getInput());
    }
}