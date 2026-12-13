package com.example.campus.agent.tool;

import com.example.campus.entity.AgentNote;
import com.example.campus.repository.AgentNoteRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 写工具：保存一条统计备注，需要用户确认后执行。
 */
@Component
public class SaveNoteTool implements Tool {

    private static final int MAX_LENGTH = 500;

    private final AgentNoteRepository repository;

    public SaveNoteTool(AgentNoteRepository repository) {
        this.repository = repository;
    }

    @Override
    public String name() {
        return "save_statistics_note";
    }

    @Override
    public String description() {
        return "将一条统计备注保存到系统，属于写操作。";
    }

    @Override
    public List<ToolParameter> parameters() {
        return Collections.singletonList(
                new ToolParameter("content", "string",
                        "要保存的统计备注文本，不超过500字", true, null));
    }

    @Override
    public boolean requiresConfirmation() {
        return true;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String content = ArgValidator.requireString(args, "content");
        if (content.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "参数 content 超过最大长度 " + MAX_LENGTH);
        }
        AgentNote note = new AgentNote();
        note.setContent(content);
        note.setCreatedAt(LocalDateTime.now());
        AgentNote saved = repository.save(note);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", saved.getId());
        data.put("content", saved.getContent());
        data.put("createdAt", saved.getCreatedAt().toString());
        return ToolResult.ok(data);
    }
}
