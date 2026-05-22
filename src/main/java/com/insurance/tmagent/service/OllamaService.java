package com.insurance.tmagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.tmagent.config.AgentPersonaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Primary
@ConditionalOnProperty(name = "ai.provider", havingValue = "ollama")
@RequiredArgsConstructor
@Slf4j
public class OllamaService implements AiService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;
    private final AgentToolService agentToolService;
    private final AgentPersonaProperties personaProperties;

    @Value("${ollama.url:http://localhost:11434}")
    private String ollamaUrl;

    @Value("${ollama.model:qwen2.5:7b}")
    private String model;

    @Override
    public String getModel() {
        return model;
    }

    @Override
    public String chat(String userMessage) {
        List<Map<String, Object>> messages = List.of(
                Map.of("role", "user", "content", userMessage)
        );
        JsonNode response = callOllama(messages, null);
        return extractContent(response);
    }

    @Override
    public AiService.AgentChatResult agentChat(String customerId, List<Map<String, String>> history, String userMessage) {
        List<Map<String, Object>> messages = new ArrayList<>();

        // 시스템 프롬프트
        String systemPrompt = personaProperties.buildSystemPrompt(customerId);
        messages.add(Map.of("role", "system", "content", systemPrompt));

        // 대화 히스토리
        if (history != null) {
            for (Map<String, String> h : history) {
                String role = h.getOrDefault("role", "user");
                String text = h.getOrDefault("text", "");
                if (!text.isEmpty()) {
                    messages.add(Map.of("role", role.equals("model") ? "assistant" : role, "content", text));
                }
            }
        }
        messages.add(Map.of("role", "user", "content", userMessage + "\n\n[반드시 한국어로만 답하세요. Never use Chinese characters.]"));

        // OpenAI 형식 tools 변환
        List<Map<String, Object>> tools = buildOpenAiTools();

        List<String> toolTrace = new ArrayList<>();

        for (int round = 0; round < 5; round++) {
            JsonNode response = callOllama(messages, tools);
            JsonNode choice = response.path("choices").path(0).path("message");

            JsonNode toolCalls = choice.path("tool_calls");
            if (toolCalls.isMissingNode() || !toolCalls.isArray() || toolCalls.size() == 0) {
                String content = choice.path("content").asText("").trim();
                if (content.isEmpty()) content = "(빈 응답)";
                if (hasChinese(content) && round < 4) {
                    log.warn("중국어 감지 - 재시도 {}/3", round + 1);
                    messages.add(Map.of("role", "assistant", "content", content));
                    messages.add(Map.of("role", "user", "content", "방금 중국어로 답변하셨습니다. 반드시 한국어로만 다시 답변해주세요. Korean only!"));
                    continue;
                }
                return new AiService.AgentChatResult(content, toolTrace);
            }

            // assistant 메시지 추가
            Map<String, Object> assistantMsg = new LinkedHashMap<>();
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", choice.path("content").asText(""));
            List<Map<String, Object>> toolCallList = new ArrayList<>();
            for (JsonNode tc : toolCalls) {
                Map<String, Object> tcMap = new LinkedHashMap<>();
                tcMap.put("id", tc.path("id").asText());
                tcMap.put("type", "function");
                tcMap.put("function", Map.of(
                        "name", tc.path("function").path("name").asText(),
                        "arguments", tc.path("function").path("arguments").asText()
                ));
                toolCallList.add(tcMap);
            }
            assistantMsg.put("tool_calls", toolCallList);
            messages.add(assistantMsg);

            // tool 결과 실행 후 메시지 추가
            for (JsonNode tc : toolCalls) {
                String toolCallId = tc.path("id").asText();
                String name = tc.path("function").path("name").asText();
                Map<String, Object> args = parseArguments(tc.path("function").path("arguments").asText());
                Map<String, Object> result = agentToolService.invoke(name, args);
                toolTrace.add(name + "(" + args + ") -> " + result);

                try {
                    messages.add(Map.of(
                            "role", "tool",
                            "tool_call_id", toolCallId,
                            "content", objectMapper.writeValueAsString(result)
                    ));
                } catch (Exception e) {
                    messages.add(Map.of("role", "tool", "tool_call_id", toolCallId, "content", result.toString()));
                }
            }
        }

        return new AiService.AgentChatResult("(도구 호출이 너무 많아 종료되었습니다.)", toolTrace);
    }

    private JsonNode callOllama(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", false);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
        }

        WebClient client = webClientBuilder.build();
        try {
            String response = client.post()
                    .uri(ollamaUrl + "/v1/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            return objectMapper.readTree(response);
        } catch (Exception e) {
            log.error("Ollama API 호출 실패", e);
            throw new RuntimeException("Ollama 호출 실패: " + e.getMessage(), e);
        }
    }

    private String extractContent(JsonNode response) {
        return response.path("choices").path(0).path("message").path("content").asText("").trim();
    }

    private List<Map<String, Object>> buildOpenAiTools() {
        List<?> declarations = (List<?>) agentToolService.getToolsDeclaration().get("functionDeclarations");
        List<Map<String, Object>> tools = new ArrayList<>();
        for (Object decl : declarations) {
            @SuppressWarnings("unchecked")
            Map<String, Object> d = (Map<String, Object>) decl;
            tools.add(Map.of(
                    "type", "function",
                    "function", Map.of(
                            "name", d.get("name"),
                            "description", d.get("description"),
                            "parameters", d.get("parameters")
                    )
            ));
        }
        return tools;
    }

    private boolean hasChinese(String text) {
        for (char c : text.toCharArray()) {
            if (c >= '一' && c <= '鿿') return true;
        }
        return false;
    }

    private Map<String, Object> parseArguments(String arguments) {
        try {
            JsonNode node = objectMapper.readTree(arguments);
            Map<String, Object> map = new LinkedHashMap<>();
            node.fields().forEachRemaining(e -> map.put(e.getKey(), e.getValue().asText()));
            return map;
        } catch (Exception e) {
            return Map.of();
        }
    }
}
