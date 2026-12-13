package com.example.campus.integration;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 集成任务内存存储，按任务编号管理，支持交错任务与刷新后状态查询。
 */
@Component
public class GenerationTaskStore {

    private final ConcurrentMap<String, GenerationTask> tasks = new ConcurrentHashMap<>();

    public void save(GenerationTask task) {
        tasks.put(task.getTaskId(), task);
    }

    public GenerationTask get(String taskId) {
        return tasks.get(taskId);
    }

    public int size() {
        return tasks.size();
    }
}
