package org.jclaude.core;

import com.alibaba.fastjson.JSONObject;
import lombok.Getter;
import lombok.Setter;

/**
 * 兼容未来或非标准 content block，避免解析时直接丢掉未知数据。
 */
@Setter
@Getter
public class UnknownBlock extends ContentBlock{

    private JSONObject raw;

    public UnknownBlock(String type, JSONObject raw) {
        super(type);
        this.raw = raw;
    }

}
