package org.jclaude.demo;

import org.jclaude.core.*;
import org.jclaude.llm.AnthropicConfig;
import org.jclaude.llm.AnthropicLlmClient;
import org.jclaude.permission.ConsoleApprovalPrompter;
import org.jclaude.permission.PermissionManager;
import org.jclaude.tool.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class S03PermissionDemo {

    // prompt 提醒模型高风险操作要审批；真正的阻止和询问由 PermissionManager 执行。
    private static final String SYSTEM_PROMPT = "You are a coding agent at " + System.getProperty("user.dir")
            + ". All destructive operations require user approval.";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        AnthropicConfig config = new AnthropicConfig();
        config.setBaseUrl(requiredEnv("ANTHROPIC_BASE_URL"));
        config.setApiKey(requiredEnv("ANTHROPIC_API_KEY"));
        config.setModel(requiredEnv("MODEL_ID"));
        config.setSystemPrompt(SYSTEM_PROMPT);

        File workdir = new File(".");
        ToolRegistry registry = new ToolRegistry()
                .register(new BashTool(workdir))
                .register(new ReadFileTool(workdir))
                .register(new WriteFileTool(workdir))
                .register(new EditFileTool(workdir))
                .register(new GlobTool(workdir));
        // s03 仍复用 s02 工具池，只是在执行前多一道“能不能做”的门。
        PermissionManager permissionManager = new PermissionManager(workdir, new ConsoleApprovalPrompter(scanner));
        AgentLoop loop = new AgentLoop(new AnthropicLlmClient(config), registry, new AgentLoopListener() {
            @Override
            public void beforeToolUse(ToolUseBlock toolUse) {
                System.out.println("Tool> " + toolUse.getName() + " " + toolUse.getInput());
            }

            @Override
            public void afterToolUse(ToolUseBlock toolUse, ToolResult result) {
                System.out.println("ToolResult> " + preview(result.getContent()));
            }
        }, permissionManager);

        System.out.println("s03: Permission");
        System.out.println("输入问题，回车发送。输入 q 退出。\n");

        List<Message> history = new ArrayList<>();
        while (true) {
            System.out.print("s03 >> ");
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