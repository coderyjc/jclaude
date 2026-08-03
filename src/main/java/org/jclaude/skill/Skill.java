package org.jclaude.skill;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 技能的纯数据对象。
 *
 * s07 为了便于新手阅读，继续使用普通 Java 类表达数据，
 * 不使用 record 或复杂元数据模型。
 */
@Getter
@AllArgsConstructor
public class Skill {

    private String name;

    private String description;

    private String body;

}
