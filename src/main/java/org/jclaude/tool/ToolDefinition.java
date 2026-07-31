package org.jclaude.tool;

import com.alibaba.fastjson.JSONObject;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class ToolDefinition {

    private String name;

    private String description;

    private JSONObject inputSchema;

}
