package org.jclaude.core;


import com.alibaba.fastjson.JSONObject;
import lombok.Getter;
import lombok.Setter;

/**
 * 模型请求调用工具时返回的 block，name 决定要执行哪个 Tool。
 */
@Getter
@Setter
public class ToolUseBlock extends ContentBlock{

    private String id;

    private String name;

    private JSONObject input;

    public ToolUseBlock() {
        super("tool_use");
    }

    public ToolUseBlock(String id, String name, JSONObject input) {
        super("tool_use");
        this.id = id;
        this.name = name;
        this.input = input;
    }

}
