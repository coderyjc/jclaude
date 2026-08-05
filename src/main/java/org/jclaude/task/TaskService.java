package org.jclaude.task;

import com.alibaba.fastjson.JSON;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务状态机。
 *
 * TaskStore 只管文件，TaskService 才负责 pending -> in_progress -> completed 和依赖检查。
 */
public class TaskService {

    private static final String PENDING = "pending";

    private static final String IN_PROGRESS = "in_progress";

    private static final String COMPLETED = "completed";

    private final TaskStore store;

    public TaskService(TaskStore store) {
        this.store = store;
    }

    public TaskRecord createTask(String subject, String description, List<String> blockedBy) {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("subject is required");
        }
        TaskRecord task = new TaskRecord(store.nextId(),
                subject.trim(),
                description == null ? "" : description,
                PENDING,
                null,
                cleanBlockedBy(blockedBy));
        return store.save(task);
    }

    public String listTasks() {
        List<TaskRecord> tasks = store.list();
        if (tasks.isEmpty()) {
            return "No tasks. Use create_task to add some.";
        }
        StringBuilder builder = new StringBuilder();
        for (TaskRecord task : tasks) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append("[")
                    .append(task.getStatus())
                    .append("] ")
                    .append(task.getId())
                    .append(": ")
                    .append(task.getSubject());
            if (task.getOwner() != null && !task.getOwner().isBlank()) {
                builder.append(" [").append(task.getOwner()).append("]");
            }
            if (!task.getBlockedBy().isEmpty()) {
                builder.append(" (blockedBy: ").append(String.join(", ", task.getBlockedBy())).append(")");
            }
        }
        return builder.toString();
    }

    public String getTask(String taskId) {
        return JSON.toJSONString(store.load(taskId), true);
    }

    public boolean canStart(String taskId) {
        return blockingDependencies(store.load(taskId)).isEmpty();
    }

    public String claimTask(String taskId, String owner) {
        TaskRecord task = store.load(taskId);
        if (!PENDING.equals(task.getStatus())) {
            return "Task " + taskId + " is " + task.getStatus() + ", cannot claim";
        }
        List<String> blocked = blockingDependencies(task);
        if (!blocked.isEmpty()) {
            return "Blocked by: " + blocked;
        }
        task.setOwner(owner == null || owner.isBlank() ? "agent" : owner);
        task.setStatus(IN_PROGRESS);
        store.save(task);
        return "Claimed " + task.getId() + " (" + task.getSubject() + ")";
    }

    public String completeTask(String taskId) {
        TaskRecord task = store.load(taskId);
        if (!IN_PROGRESS.equals(task.getStatus())) {
            return "Task " + taskId + " is " + task.getStatus() + ", cannot complete";
        }
        task.setStatus(COMPLETED);
        store.save(task);
        List<String> unblocked = findUnblockedSubjects();
        String message = "Completed " + task.getId() + " (" + task.getSubject() + ")";
        if (!unblocked.isEmpty()) {
            message += "\nUnblocked: " + String.join(", ", unblocked);
        }
        return message;
    }

    private List<String> findUnblockedSubjects() {
        // 1. 创建结果列表，存储可执行任务的 subject
        List<String> unblocked = new ArrayList<>();

        // 2. 遍历所有任务
        for (TaskRecord task : store.list()) {

            // 3. 检查三个条件：
            //    ① PENDING.equals(task.getStatus()) → 任务处于待执行状态
            //    ② !task.getBlockedBy().isEmpty() → 任务有依赖（非根任务）
            //    ③ blockingDependencies(task).isEmpty() → 所有依赖都已完成
            if (PENDING.equals(task.getStatus()) &&
                    !task.getBlockedBy().isEmpty() &&
                    blockingDependencies(task).isEmpty()) {

                // 4. 三个条件都满足 → 任务可以执行
                unblocked.add(task.getSubject());
            }
        }

        // 5. 返回所有可执行任务的 subject
        return unblocked;
    }

    private List<String> blockingDependencies(TaskRecord task) {
        // 1. 创建结果列表，存放"阻塞当前任务"的依赖 ID
        List<String> blocked = new ArrayList<>();

        // 2. 遍历当前任务的所有依赖 ID
        for (String depId : task.getBlockedBy()) {

            // 3. 检查依赖任务是否还存在（可能已被删除）
            if (!store.exists(depId)) {
                blocked.add(depId);  // 不存在的任务视为"阻塞"（无法验证完成状态）
                continue;
            }

            // 4. 加载依赖任务
            TaskRecord dep = store.load(depId);

            // 5. 检查依赖任务是否已完成
            if (!COMPLETED.equals(dep.getStatus())) {
                blocked.add(depId);  // 未完成 → 阻塞当前任务
            }
            // 已完成 → 不加入列表（不阻塞）
        }

        // 6. 返回所有未完成的依赖 ID
        return blocked;
    }

    private List<String> cleanBlockedBy(List<String> blockedBy) {
        List<String> cleaned = new ArrayList<>();
        if (blockedBy == null) {
            return cleaned;
        }
        for (String depId : blockedBy) {
            if (depId != null && !depId.isBlank()) {
                cleaned.add(depId.trim());
            }
        }
        return cleaned;
    }

}
