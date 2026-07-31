package org.jclaude.core;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * Anthropic Messages 里的 content block 基类。
 */
@Setter
@Getter
@AllArgsConstructor
public abstract class ContentBlock {
    private String type;
}
