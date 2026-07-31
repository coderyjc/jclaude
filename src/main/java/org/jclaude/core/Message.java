package org.jclaude.core;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 发给模型的单条消息，role 只能是 user 或 assistant。
 */
@Setter
@Getter
@AllArgsConstructor
public class Message {

    private String role;

    private List<ContentBlock> content;

    public static Message user(String text) {
        return new Message("user", Collections.singletonList(new TextBlock(text)));
    }

    public static Message user(List<ContentBlock> content) {
        return new Message("user", content);
    }

    public static Message assistant(List<ContentBlock> content) {
        return new Message("assistant", content);
    }

    public static Message toolResults(List<ToolResultBlock> results) {
        // 工具结果按协议放在 user 消息里，和 assistant 的 tool_use 一一对应。
        return new Message("user", new ArrayList<ContentBlock>(results));
    }
}
