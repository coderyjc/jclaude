package org.jclaude.memory;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 一条文件系统记忆。
 *
 * s09 使用普通 Java 类表达纯数据，便于直接对应 .memory/*.md 的 frontmatter。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Memory {

    private String filename;

    private String name;

    private String description;

    private String type;

    private String body;

}
