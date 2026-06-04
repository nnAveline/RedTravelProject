package com.aveline.controller.api;

import com.aveline.service.AIService;
import com.aveline.service.KnowledgeBaseService;
import com.aveline.service.KnowledgeBaseService.KnowledgeChunk;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 棉棉籽籽知识库问答 API。
 */
@RestController
public class MascotQaApiController {
    private static final int TOP_K = 6;

    private final KnowledgeBaseService knowledgeBaseService;
    private final AIService aiService;

    public MascotQaApiController(KnowledgeBaseService knowledgeBaseService, AIService aiService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.aiService = aiService;
    }

    @GetMapping(value = "/api/kb/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(knowledgeBaseService.health());
    }

    @PostMapping(value = "/api/kb/reload", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> reload() {
        return ResponseEntity.ok(knowledgeBaseService.reload());
    }

    @PostMapping(
            value = "/api/mascot/ask",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, Object>> ask(@RequestBody Map<String, Object> body) {
        String question = String.valueOf(body.getOrDefault("question", "")).strip();
        String locale = String.valueOf(body.getOrDefault("locale", "zh")).strip();
        if (question.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "empty_question",
                    "message", "问题不能为空"
            ));
        }
        if (question.length() > 500) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "question_too_long",
                    "message", "问题不能超过 500 个字"
            ));
        }

        List<KnowledgeChunk> chunks = knowledgeBaseService.search(question, TOP_K);
        String prompt = buildPrompt(question, locale, chunks);
        String answer = aiService.getMascotKnowledgeAnswer(prompt);

        List<Map<String, Object>> references = chunks.stream()
                .map(KnowledgeChunk::toReference)
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("question", question);
        result.put("answer", answer);
        result.put("references", references);
        result.put("source", references.isEmpty() ? "llm_fallback" : "knowledge_base");
        return ResponseEntity.ok(result);
    }

    private String buildPrompt(String question, String locale, List<KnowledgeChunk> chunks) {
        StringBuilder context = new StringBuilder();
        if (chunks.isEmpty()) {
            context.append("（没有检索到足够相关的知识库片段）");
        } else {
            for (int i = 0; i < chunks.size(); i++) {
                KnowledgeChunk chunk = chunks.get(i);
                context.append("【片段").append(i + 1).append("】")
                        .append("来源：").append(chunk.source())
                        .append("；标题：").append(chunk.title())
                        .append('\n')
                        .append(chunk.content())
                        .append("\n\n");
            }
        }

        return """
                用户界面语言：%s
                用户问题：%s

                【知识库摘录】
                %s

                请完成：
                1. 用“棉棉籽籽”的口吻回答用户问题。
                2. 回答必须优先依据知识库摘录；不要编造摘录中没有的具体信息。
                3. 可使用 Markdown 加粗和列表排版；不要使用表格。
                4. 如果能回答，最后用一句话说明“我参考了知识库里的相关资料”。
                5. 如果摘录不足，请直接说明依据不足，并建议用户换一个更具体的问题。
                """.formatted(locale, question, context);
    }
}
