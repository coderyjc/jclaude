package org.jclaude.core;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 模型返回的 assistant 消息，包含 content blocks 和 stop_reason。
 */
@Getter
@Setter
@AllArgsConstructor
public class AssistantMessage {

    private List<ContentBlock> content;

    private String stopReason;

}
