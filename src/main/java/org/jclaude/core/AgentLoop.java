package org.jclaude.core;

import org.jclaude.llm.LlmClient;
import org.jclaude.permission.PermissionDecision;
import org.jclaude.permission.PermissionManager;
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
 *
 * s03 在执行工具前加了一道 PermissionManager 的门：
 * 被拒绝的调用不会真正执行，拒绝原因作为 tool_result 回给模型。
 */

public class AgentLoop {

    private static final int DEFAULT_MAX_TURNS = 20;

    private final LlmClient llmClient;
    private final ToolRegistry toolRegistry;
    private final AgentLoopListener listener;
    private final PermissionManager permissionManager;
    private final int maxTurns;

    public AgentLoop(LlmClient llmClient, List<Tool> tools) {
        this(llmClient, tools, new AgentLoopListener() {});
    }

    public AgentLoop(LlmClient llmClient, List<Tool> tools, AgentLoopListener listener) {
        this(llmClient, toRegistry(tools), listener, null, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry) {
        this(llmClient, toolRegistry, new AgentLoopListener() {}, null, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry, AgentLoopListener listener) {
        this(llmClient, toolRegistry, listener, null, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry, AgentLoopListener listener,
                     PermissionManager permissionManager) {
        this(llmClient, toolRegistry, listener, permissionManager, DEFAULT_MAX_TURNS);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry, AgentLoopListener listener,
                     int maxTurns) {
        this(llmClient, toolRegistry, listener, null, maxTurns);
    }

    public AgentLoop(LlmClient llmClient, ToolRegistry toolRegistry, AgentLoopListener listener,
                     PermissionManager permissionManager, int maxTurns) {
        this.llmClient = llmClient;
        this.toolRegistry = toolRegistry;
        this.listener = listener;
        this.permissionManager = permissionManager;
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

    /**
     * 执行 assistant 消息中的 tool_use。真正的工具查找由 ToolRegistry 完成。
     */
    private List<ToolResultBlock> executeToolUses(AssistantMessage response) {
        List<ToolResultBlock> results = new ArrayList<>();
        for (ContentBlock block : response.getContent()) {
            if (block instanceof ToolUseBlock) {
                ToolUseBlock toolUse = (ToolUseBlock) block;
                listener.beforeToolUse(toolUse);
                PermissionDecision decision = checkPermission(toolUse);
                if (!decision.isAllowed()) {
                    // 权限拒绝也要回传 tool_result，让模型知道工具为什么没有执行。
                    results.add(new ToolResultBlock(toolUse.getId(), decision.getMessage()));
                    continue;
                }
                ToolResult result = executeTool(toolUse);
                listener.afterToolUse(toolUse, result);
                results.add(new ToolResultBlock(toolUse.getId(), result.getContent()));
            }
        }
        return results;
    }

    private ToolResult executeTool(ToolUseBlock toolUse) {
        // s02 的新增点：按工具名从 dispatch map 找 handler，AgentLoop 不写死具体工具类。
        Tool tool = toolRegistry.find(toolUse.getName());
        if (tool == null) {
            return new ToolResult("Unknown tool: " + toolUse.getName());
        }
        return tool.execute(toolUse.getInput());
    }

    private PermissionDecision checkPermission(ToolUseBlock toolUse) {
        if (permissionManager == null) {
            return PermissionDecision.allow();
        }
        return permissionManager.check(toolUse);
    }

}