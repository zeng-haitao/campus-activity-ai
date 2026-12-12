package com.example.campus.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 文档切分器：按标题与段落切分，超长段落按字符窗口切分并保留重叠。
 */
@Component
public class DocumentSplitter {

    private final int maxChunkSize;

    private final int overlap;

    public DocumentSplitter() {
        this(200, 30);
    }

    public DocumentSplitter(int maxChunkSize, int overlap) {
        this.maxChunkSize = maxChunkSize;
        this.overlap = overlap;
    }

    public List<KnowledgeChunk> split(String source, String raw) {
        List<KnowledgeChunk> result = new ArrayList<>();
        String section = "";
        StringBuilder paragraph = new StringBuilder();
        int index = 0;

        for (String line : raw.split("\n", -1)) {
            String text = line.trim();
            if (text.startsWith("## ")) {
                index = flush(result, source, section, paragraph, index);
                section = text.substring(3).trim();
            } else if (text.isEmpty()) {
                index = flush(result, source, section, paragraph, index);
            } else {
                if (paragraph.length() > 0) {
                    paragraph.append(" ");
                }
                paragraph.append(text);
            }
        }
        index = flush(result, source, section, paragraph, index);
        return result;
    }

    private int flush(List<KnowledgeChunk> result, String source, String section,
                      StringBuilder paragraph, int index) {
        if (paragraph.length() == 0) {
            return index;
        }
        String text = paragraph.toString();
        if (text.length() <= maxChunkSize) {
            result.add(new KnowledgeChunk(source + "-" + (index + 1), source, section, text));
            index++;
        } else {
            int start = 0;
            while (start < text.length()) {
                int end = Math.min(start + maxChunkSize, text.length());
                result.add(new KnowledgeChunk(source + "-" + (index + 1),
                        source, section, text.substring(start, end)));
                index++;
                if (end == text.length()) {
                    break;
                }
                start = end - overlap;
            }
        }
        paragraph.setLength(0);
        return index;
    }
}
