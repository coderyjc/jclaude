package org.jclaude.cron;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * s12 cron 任务数据类。
 *
 * 字段对齐参考项目 s14 CronJob dataclass。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CronJob {

    private String id;         // cron job ID，例如 cron_2f4a91bc
    private String cron;       // 五段式 cron 表达式
    private String prompt;     // 触发后注入给 Agent 的文本
    private boolean recurring; // true=周期任务，false=一次性
    private boolean durable;   // true=持久化到 .scheduled_tasks.json

}
