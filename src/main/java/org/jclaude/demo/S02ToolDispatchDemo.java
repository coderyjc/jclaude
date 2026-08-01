package org.jclaude.demo;

import org.jclaude.core.*;
import org.jclaude.llm.AnthropicConfig;
import org.jclaude.llm.AnthropicLlmClient;
import org.jclaude.tool.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class S02ToolDispatchDemo {


    private static final String SYSTEM_PROMPT = "You are a coding agent at " + System.getProperty("user.dir")
            + ". Use tools to solve tasks. Act, don't explain.";

    public static void main(String[] args) {
        AnthropicConfig config = new AnthropicConfig();
        config.setBaseUrl(requiredEnv("ANTHROPIC_BASE_URL"));
        config.setApiKey(requiredEnv("ANTHROPIC_API_KEY"));
        config.setModel(requiredEnv("MODEL_ID"));
        config.setSystemPrompt(SYSTEM_PROMPT);

        File workdir = new File(".");
        // s02 的新增点在这里：工具被注册进 dispatch map，AgentLoop 不需要知道具体工具类。
        ToolRegistry registry = new ToolRegistry()
                .register(new BashTool(workdir))
                .register(new ReadFileTool(workdir))
                .register(new WriteFileTool(workdir))
                .register(new EditFileTool(workdir))
                .register(new GlobTool(workdir));
        AgentLoop loop = new AgentLoop(new AnthropicLlmClient(config), registry, new AgentLoopListener() {
            @Override
            public void beforeToolUse(ToolUseBlock toolUse) {
                System.out.println("Tool> " + toolUse.getName() + " " + toolUse.getInput());
            }

            @Override
            public void afterToolUse(ToolUseBlock toolUse, ToolResult result) {
                System.out.println("ToolResult> " + preview(result.getContent()));
            }
        });

        System.out.println("s02: Tool Dispatch");
        System.out.println("输入问题，回车发送。输入 q 退出。\n");

        List<Message> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("s02 >> ");
            if (!scanner.hasNextLine()) {
                break;
            }

            String query = scanner.nextLine();
            if (query == null || query.isBlank() || "q".equalsIgnoreCase(query.trim())
                    || "exit".equalsIgnoreCase(query.trim())) {
                break;
            }

            history.add(Message.user(query));
            AssistantMessage answer = loop.run(history);
            for (ContentBlock block : answer.getContent()) {
                if (block instanceof TextBlock) {
                    System.out.println(((TextBlock) block).getText());
                }
            }
            System.out.println();
        }
    }

    private static String preview(String content) {
        if (content == null || content.length() <= 500) {
            return content;
        }
        return content.substring(0, 500) + "\n... (" + (content.length() - 500) + " more chars)";
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing env: " + name);
        }
        return value;
    }

}
