package com.example.campus.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 知识库服务：启动时加载 classpath 下的资料并切分为片段。
 */
@Service
public class KnowledgeBaseService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseService.class);

    private final DocumentSplitter splitter;

    private List<KnowledgeChunk> chunks = new ArrayList<>();

    public KnowledgeBaseService(DocumentSplitter splitter) {
        this.splitter = splitter;
    }

    @PostConstruct
    public void load() throws Exception {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:kb/*.md");
        List<KnowledgeChunk> all = new ArrayList<>();
        for (Resource resource : resources) {
            String source = resource.getFilename();
            String content = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            all.addAll(splitter.split(source, content));
        }
        this.chunks = all;
        log.info("知识库加载完成 文档数={} 片段数={}", resources.length, chunks.size());
    }

    public List<KnowledgeChunk> getChunks() {
        return chunks;
    }
}
