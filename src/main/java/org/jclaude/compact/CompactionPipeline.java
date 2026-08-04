package org.jclaude.compact;

import org.jclaude.core.*;
import org.jclaude.llm.LlmClient;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * s08 的四层压缩管线。
 *
 * 压缩按“便宜且保真优先”的顺序执行，最后才调用 LLM 做摘要。
 */
public class CompactionPipeline {

    private static final int MAX_MESSAGES = 50;

    private static final int KEEP_RECENT_TOOL_RESULTS = 3;

    private static final int TOOL_RESULT_BUDGET = 200000;

    private static final int AUTO_COMPACT_THRESHOLD = 50000;

    private static final int MICRO_COMPACT_MIN_LENGTH = 120;

    private final MessageInspector inspector = new MessageInspector();

    private final ToolResultStore toolResultStore;

    private final TranscriptStore transcriptStore;

    private final LlmClient summaryClient;

    public CompactionPipeline(File workdir, LlmClient summaryClient) {
        this.toolResultStore = new ToolResultStore(workdir);
        this.transcriptStore = new TranscriptStore(workdir);
        this.summaryClient = summaryClient;
    }

    public void beforeLlm(List<Message> messages) {
        toolResultBudget(messages); // L3 工具调用结果落盘
        snipCompact(messages); // L1 消息取头尾
        microCompact(messages); // L2 删除旧的tool use消息
        if (inspector.estimateSize(messages) > AUTO_COMPACT_THRESHOLD) {
            replaceAll(messages, compactHistory(messages, "auto compact"));
        }
    }

    public List<Message> compactHistory(List<Message> messages, String focus) {
        transcriptStore.write(messages);
        String prompt = "Summarize this coding-agent conversation so work can continue.\n"
                + "Preserve:\n"
                + "1. current goal\n"
                + "2. key findings and decisions\n"
                + "3. files read or changed\n"
                + "4. remaining work\n"
                + "5. user constraints\n"
                + "Focus: " + blankToDefault(focus, "compact history") + "\n\n"
                + renderMessages(messages);
        AssistantMessage summary = summaryClient.chat(Collections.singletonList(Message.user(prompt)),
                Collections.emptyList());
        return Collections.singletonList(Message.user("[Compacted]\n\n" + extractText(summary)));
    }

    public List<Message> reactiveCompact(List<Message> messages) {
        List<Message> compacted = new ArrayList<>(compactHistory(messages, "reactive prompt too long"));
        int start = Math.max(0, messages.size() - 10);
        start = moveStartAwayFromOrphanToolResult(messages, start);
        for (int i = start; i < messages.size(); i++) {
            compacted.add(messages.get(i));
        }
        return compacted;
    }


    private void toolResultBudget(List<Message> messages) {
        if (messages.isEmpty()) {
            return;
        }
        Message last = messages.get(messages.size() - 1);
        if (!inspector.isToolResultMessage(last)) {
            return;
        }
        List<ToolResultBlock> results = inspector.toolResults(last);
        int total = totalContentLength(results);
        if (total <= TOOL_RESULT_BUDGET) {
            return;
        }
        List<ToolResultBlock> bySize = new ArrayList<>(results);
        bySize.sort(Comparator.comparingInt(this::contentLength).reversed());
        for (ToolResultBlock result : bySize) {
            if (total <= TOOL_RESULT_BUDGET) {
                break;
            }
            String original = result.getContent() == null ? "" : result.getContent();
            String persisted = toolResultStore.persist(result);
            result.setContent(persisted);
            total -= original.length();
            total += persisted.length();
        }
    }

    private void snipCompact(List<Message> messages) {
        // 如果消息数量未超过最大限制，不需要压缩
        if (messages.size() <= MAX_MESSAGES) {
            return;
        }

        // 保留开头 3 条消息（通常是 system prompt 和初始 user 消息）
        int head = 3;

        // 计算截断起始位置：保留尾部 MAX_MESSAGES - head 条消息
        int start = messages.size() - (MAX_MESSAGES - head);

        // 确保切口不在 tool_use 消息中间
        // 如果 head-1 是 tool_use，则向后移动 head，保证 tool_use 和 tool_result 成对
        while (head < start && inspector.hasToolUse(messages.get(head - 1))) {
            head++;
        }

        // 确保切口不在 tool_result 消息中间
        // 如果 start 是 tool_result，向前移动 start，避免留下孤儿 tool_result
        start = moveStartAwayFromOrphanToolResult(messages, start);

        // 如果 head 和 start 重合，说明无法安全截断，放弃本次压缩
        if (head >= start) {
            return;
        }

        // 计算被截断的消息数量
        int removed = start - head;

        // 构造压缩后的消息列表
        List<Message> next = new ArrayList<>();
        next.addAll(messages.subList(0, head));                           // 保留开头
        next.add(Message.user("[snipped " + removed + " messages]"));    // 插入占位消息
        next.addAll(messages.subList(start, messages.size()));           // 保留结尾

        // 替换原消息列表
        replaceAll(messages, next);
    }

    private void microCompact(List<Message> messages) {
        // 1. 从所有消息中提取 ToolResultBlock
        List<ToolResultBlock> results = new ArrayList<>();
        for (Message message : messages) {
            results.addAll(inspector.toolResults(message));
        }

        // 2. 计算保留的起始索引：保留最近的 KEEP_RECENT_TOOL_RESULTS 条
        int fullFrom = Math.max(0, results.size() - KEEP_RECENT_TOOL_RESULTS);
        //    例如：results 有 100 条，KEEP_RECENT=10
        //    fullFrom = 90，表示保留索引 90-99，压缩 0-89

        // 3. 遍历需要压缩的早期结果（从最早到保留边界）
        for (int i = 0; i < fullFrom; i++) {
            ToolResultBlock result = results.get(i);
            // 4. 只压缩内容较长的结果（避免过度压缩小结果）
            if (contentLength(result) > MICRO_COMPACT_MIN_LENGTH) {
                // 5. 用占位文本替换原始内容
                result.setContent("[Earlier tool result compacted. Re-run if needed.]");
            }
        }
    }

    private int moveStartAwayFromOrphanToolResult(List<Message> messages, int start) {
        int adjusted = Math.max(0, start);
        while (adjusted < messages.size() && inspector.isToolResultMessage(messages.get(adjusted))) {
            adjusted++;
        }
        return adjusted;
    }

    private int totalContentLength(List<ToolResultBlock> results) {
        int total = 0;
        for (ToolResultBlock result : results) {
            total += contentLength(result);
        }
        return total;
    }

    private int contentLength(ToolResultBlock result) {
        return result.getContent() == null ? 0 : result.getContent().length();
    }

    private String renderMessages(List<Message> messages) {
        StringBuilder builder = new StringBuilder();
        for (Message message : messages) {
            builder.append(message.getRole()).append(": ");
            String text = inspector.textOf(message);
            if (text.length() > 4000) {
                text = text.substring(0, 4000) + "\n...[message truncated for summary prompt]";
            }
            builder.append(text).append("\n\n");
        }
        return builder.toString();
    }

    private String extractText(AssistantMessage message) {
        StringBuilder builder = new StringBuilder();
        for (ContentBlock block : message.getContent()) {
            if (block instanceof TextBlock) {
                if (builder.length() > 0) {
                    builder.append("\n");
                }
                builder.append(((TextBlock) block).getText());
            }
        }
        if (builder.length() == 0) {
            return "Summary unavailable.";
        }
        return builder.toString();
    }

    private String blankToDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }

    private void replaceAll(List<Message> messages, List<Message> next) {
        messages.clear();
        messages.addAll(next);
    }
}
