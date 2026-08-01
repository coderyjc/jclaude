package org.jclaude.tool;

import lombok.AllArgsConstructor;

import java.io.File;
import java.io.IOException;

/**
 * 文件工具的最小路径边界。
 *
 * s02 还没有权限系统，但文件读写至少要被限制在 workdir 内，
 * 避免模型通过相对路径访问项目目录之外的文件。
 */
@AllArgsConstructor
public class PathGuard {

    private final File workdir;

    public File resolve(String path) throws IOException {
        // 1. 将相对路径解析为工作目录下的绝对路径，并规范化
        File target = new File(workdir, path).getCanonicalFile();
        //    └─ new File(workdir, path)     → 拼接工作目录和传入路径
        //       └─ .getCanonicalFile()      → 解析符号链接、消除 "." 和 ".."，得到标准绝对路径

        // 2. 获取工作目录的规范化绝对路径
        File root = workdir.getCanonicalFile();

        // 3. 安全检查：确保目标路径在工作目录内
        if (!target.toPath().startsWith(root.toPath())) {
            throw new IOException("Path escapes workspace: " + path);
        }

        // 4. 安全通过，返回目标文件对象
        return target;
    }

}
