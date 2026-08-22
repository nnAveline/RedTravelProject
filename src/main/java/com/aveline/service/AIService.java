package com.aveline.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * DeepSeek AI 服务
 */
@Service
public class AIService {
    private static final Logger log = LoggerFactory.getLogger(AIService.class);
    private static final String DEFAULT_MODEL = "deepseek-chat";

    @Value("${app.api.deepseek.key}")
    private String apiKey;

    @Value("${app.api.deepseek.base-url}")
    private String baseUrl;

    @Value("${app.api.deepseek.system-prompt}")
    private String systemPrompt;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * 调用 DeepSeek 生成行程建议
     */
    public String getTravelSuggestion(String prompt) {
        return chat(systemPrompt, prompt, "未能生成 AI 建议，请参考基础行程安排。");
    }

    /**
     * 调用 DeepSeek，让“棉棉籽籽”基于知识库片段回答问题。
     */
    public String getMascotKnowledgeAnswer(String prompt) {
        String mascotSystemPrompt = """
                你是“棉棉籽籽”，新疆红色文化数字导览网站里的亲切讲解员。
                你必须优先依据用户提供的【知识库摘录】回答，不要编造摘录之外的具体地址、电话、开放时间或历史细节。
                如果摘录不足以回答，请明确说“知识库里暂时没有足够依据”，并给出可继续查询的方向。
                回答使用简体中文，语气温和、清楚、有引导性。
                排版可使用 Markdown 的加粗、有序/无序列表，便于阅读；不要使用 Markdown 表格和代码块。
                """;
        return chat(mascotSystemPrompt, prompt, "棉棉籽籽暂时没能连上知识库问答服务，请稍后再试。");
    }

    @SuppressWarnings("unchecked")
    private String chat(String systemContent, String userContent, String fallback) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("DeepSeek API key 未配置（环境变量 DEEPSEEK_API_KEY），AI 功能已降级为兜底文案");
            return fallback;
        }
        try {
            String url = baseUrl + "/chat/completions";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> body = new HashMap<>();
            body.put("model", DEFAULT_MODEL);
            
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemContent));
            messages.add(Map.of("role", "user", "content", userContent));
            
            body.put("messages", messages);
            body.put("stream", false);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            
            log.info("正在调用 DeepSeek API, Prompt 长度: {}", userContent.length());
            Map<String, Object> response = restTemplate.postForObject(url, entity, Map.class);
            
            if (response != null && response.containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    String content = (String) message.get("content");
                    log.info("DeepSeek API 调用成功, 响应长度: {}", content != null ? content.length() : 0);
                    return content;
                }
            }
            log.warn("DeepSeek API 返回结果异常: {}", response);
        } catch (RestClientException | ClassCastException e) {
            log.error("DeepSeek API 调用发生异常: {}", e.getMessage());
        }
        return fallback;
    }
}
