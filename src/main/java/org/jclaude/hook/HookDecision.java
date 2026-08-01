package org.jclaude.hook;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * Hook 的返回值。
 *
 * 只有 PRE_TOOL_USE 阶段的 block 会阻止工具执行，其他阶段主要用于观察和记录。
 */
@Getter
@Setter
@AllArgsConstructor
public class HookDecision {

    private boolean blocked;

    private String message;

    public static HookDecision pass() {
        return new HookDecision(false, null);
    }

    public static HookDecision block(String message) {
        return new HookDecision(true, message);
    }

}
