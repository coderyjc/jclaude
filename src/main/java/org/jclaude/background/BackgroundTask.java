package org.jclaude.background;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 一条后台任务的状态快照。
 *
 * 不持久化，只在当前进程生命周期内存在。
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BackgroundTask {

    private String bgId;         // 后台任务 ID，格式 bg_0001
    private String toolUseId;    // 原始 tool_use block 的 id
    private String command;      // 执行的命令文本（截取前 80 字符）
    private String status;       // running | completed | timeout | error

}
