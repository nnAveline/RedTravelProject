package com.aveline.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 站内知识库：加载 docs 下的红色旅游资料，并提供轻量级本地检索。
 */
@Service
public class KnowledgeBaseService {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseService.class);

    private static final int MAX_CHARS = 520;
    private static final int OVERLAP = 80;
    private static final Pattern HEADING = Pattern.compile("^\\s*#{1,6}\\s+(.+)\\s*$");
    private static final Pattern SECTION_TITLE = Pattern.compile("^\\s*(?:[（(]?[一二三四五六七八九十百0-9]+[）).、]|第[一二三四五六七八九十百0-9]+[章节条])\\s*\\S.{1,60}$");
    private static final Pattern SPLIT_NOISE = Pattern.compile("[\\s\\p{Punct}，。！？；：、“”‘’（）【】《》]+");

    private static final List<String> DOCUMENTS = List.of(
            "风展红旗 党在新疆100年·红色印记.md",
            "新疆维吾尔自治区红色教育体验路线参观指南.md",
            "新疆维吾尔自治区红色旅游指南.md"
    );

    private volatile List<KnowledgeChunk> chunks = List.of();
    private volatile Map<String, Object> lastLoadInfo = Map.of(
            "documentCount", 0,
            "chunkCount", 0
    );

    @PostConstruct
    public void init() {
        reload();
    }

    public synchronized Map<String, Object> reload() {
        List<KnowledgeChunk> loaded = new ArrayList<>();
        List<Map<String, Object>> documents = new ArrayList<>();
        int id = 1;

        for (String fileName : DOCUMENTS) {
            Path path = Path.of("docs", fileName);
            Map<String, Object> docInfo = new LinkedHashMap<>();
            docInfo.put("name", fileName);
            docInfo.put("path", path.toString());

            if (!Files.isRegularFile(path)) {
                docInfo.put("loaded", false);
                docInfo.put("reason", "文件不存在");
                documents.add(docInfo);
                log.warn("知识库文档不存在: {}", path.toAbsolutePath());
                continue;
            }

            try {
                String text = Files.readString(path, StandardCharsets.UTF_8);
                List<KnowledgeChunk> docChunks = splitDocument(fileName, text, id);
                id += docChunks.size();
                loaded.addAll(docChunks);
                docInfo.put("loaded", true);
                docInfo.put("chunks", docChunks.size());
            } catch (IOException e) {
                docInfo.put("loaded", false);
                docInfo.put("reason", e.getMessage());
                log.warn("知识库文档读取失败: {}", path.toAbsolutePath(), e);
            }
            documents.add(docInfo);
        }

        chunks = List.copyOf(loaded);
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("ok", true);
        info.put("documentCount", documents.stream().filter(d -> Boolean.TRUE.equals(d.get("loaded"))).count());
        info.put("chunkCount", chunks.size());
        info.put("documents", documents);
        lastLoadInfo = info;
        log.info("知识库加载完成: {} 个片段", chunks.size());
        return info;
    }

    public Map<String, Object> health() {
        Map<String, Object> info = new LinkedHashMap<>(lastLoadInfo);
        info.put("ok", true);
        info.put("chunkCount", chunks.size());
        return info;
    }

    public List<KnowledgeChunk> search(String question, int limit) {
        String normalizedQuestion = normalize(question);
        List<String> terms = buildTerms(normalizedQuestion);
        if (normalizedQuestion.isBlank() || chunks.isEmpty()) {
            return List.of();
        }

        return chunks.stream()
                .map(chunk -> Map.entry(chunk, score(chunk, normalizedQuestion, terms)))
                .filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.<KnowledgeChunk, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(Math.max(1, limit))
                .map(Map.Entry::getKey)
                .toList();
    }

    private List<KnowledgeChunk> splitDocument(String source, String text, int startId) {
        List<KnowledgeChunk> result = new ArrayList<>();
        String currentTitle = source;
        StringBuilder buffer = new StringBuilder();
        int id = startId;

        for (String rawLine : text.replace("\r\n", "\n").replace('\r', '\n').split("\n")) {
            String line = rawLine.strip();
            java.util.regex.Matcher headingMatcher = HEADING.matcher(line);
            boolean titleLine = headingMatcher.matches() || SECTION_TITLE.matcher(line).matches();

            if (titleLine && buffer.length() > 0) {
                id = flushBuffer(result, id, source, currentTitle, buffer.toString());
                buffer.setLength(0);
            }
            if (headingMatcher.matches()) {
                currentTitle = cleanTitle(headingMatcher.group(1));
                continue;
            }
            if (titleLine) {
                currentTitle = cleanTitle(line);
            }
            if (!line.isBlank()) {
                buffer.append(line).append('\n');
                if (buffer.length() >= MAX_CHARS * 2) {
                    id = flushBuffer(result, id, source, currentTitle, buffer.toString());
                    buffer.setLength(0);
                }
            }
        }

        if (buffer.length() > 0) {
            flushBuffer(result, id, source, currentTitle, buffer.toString());
        }
        return result;
    }

    private int flushBuffer(List<KnowledgeChunk> result, int id, String source, String title, String text) {
        String cleaned = text.strip();
        if (cleaned.isBlank()) {
            return id;
        }
        int start = 0;
        while (start < cleaned.length()) {
            int end = Math.min(start + MAX_CHARS, cleaned.length());
            String part = cleaned.substring(start, end).strip();
            if (!part.isBlank()) {
                result.add(new KnowledgeChunk("kb-" + id, source, title, part));
                id++;
            }
            if (end >= cleaned.length()) {
                break;
            }
            start = Math.max(start + 1, end - OVERLAP);
        }
        return id;
    }

    private int score(KnowledgeChunk chunk, String normalizedQuestion, List<String> terms) {
        String content = normalize(chunk.content());
        String title = normalize(chunk.title());
        int score = 0;

        if (content.contains(normalizedQuestion)) score += 40;
        if (title.contains(normalizedQuestion)) score += 55;

        Map<String, Integer> seen = new HashMap<>();
        for (String term : terms) {
            if (term.length() < 2 || seen.put(term, 1) != null) {
                continue;
            }
            if (title.contains(term)) score += Math.min(18, term.length() * 3);
            if (content.contains(term)) score += Math.min(12, term.length() * 2);
        }
        return score;
    }

    private List<String> buildTerms(String normalizedQuestion) {
        List<String> terms = new ArrayList<>();
        for (String part : SPLIT_NOISE.split(normalizedQuestion)) {
            if (part.length() >= 2) {
                terms.add(part);
            }
        }
        for (int i = 0; i + 2 <= normalizedQuestion.length(); i++) {
            String term = normalizedQuestion.substring(i, i + 2);
            if (!SPLIT_NOISE.matcher(term).find()) {
                terms.add(term);
            }
        }
        return terms;
    }

    private String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private String cleanTitle(String title) {
        return title == null ? "" : title.replace("*", "").replace("#", "").strip();
    }

    public record KnowledgeChunk(String id, String source, String title, String content) {
        public Map<String, Object> toReference() {
            Map<String, Object> ref = new LinkedHashMap<>();
            ref.put("id", id);
            ref.put("source", source);
            ref.put("title", title);
            ref.put("snippet", content.length() > 180 ? content.substring(0, 180) + "..." : content);
            return ref;
        }
    }
}
