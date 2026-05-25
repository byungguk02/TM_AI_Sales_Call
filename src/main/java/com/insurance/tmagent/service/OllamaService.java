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

    @Override
    public AiService.IntentResult classifyIntent(List<Map<String, String>> history, String customerMessage) {
        String systemPrompt = """
                당신은 TM(텔레마케팅) 보험 상담 통화에서 고객의 발화를 의도별로 분류하는 분류기입니다.
                반드시 아래 4가지 라벨 중 정확히 하나로 답하세요.

                - ACCEPT  : 상담/가입에 동의·관심 표명. (예: "들어볼게요", "가입할게요", "좋아요 진행해주세요")
                - CALLBACK: 지금은 통화 어렵고 나중에 다시 받겠다는 의사. (예: "지금 바빠요 이따 전화 주세요", "운전 중이라 나중에")
                - REJECT  : 상담/가입을 거절하거나 더 이상 권유를 원치 않음. (예: "관심 없어요", "이미 가입했어요", "전화 주지 마세요")
                - CONTINUE: 위 3가지 어느 쪽으로도 결론나지 않았고 아직 대화가 더 필요한 상태. (질문, 망설임, 정보 요청, 가벼운 반응 등)

                출력 형식 (JSON 한 줄, 다른 텍스트 절대 금지):
                {"intent":"ACCEPT|CALLBACK|REJECT|CONTINUE","reason":"한 줄 근거"}
                """;

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));

        if (history != null) {
            for (Map<String, String> h : history) {
                String role = h.getOrDefault("role", "user");
                String text = h.getOrDefault("text", "");
                if (text.isEmpty()) continue;
                messages.add(Map.of("role", role.equals("model") ? "assistant" : role, "content", text));
            }
        }
        messages.add(Map.of("role", "user", "content",
                "방금 고객이 한 말: \"" + customerMessage + "\"\n위 분류 규칙으로 JSON 한 줄만 출력하세요."));

        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("messages", messages);
            body.put("stream", false);
            body.put("temperature", 0.1);

            WebClient client = webClientBuilder.build();
            String response = client.post()
                    .uri(ollamaUrl + "/v1/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText("").trim();
            return parseIntentJson(content);
        } catch (Exception e) {
            log.warn("[classifyIntent] 실패 - CONTINUE 로 폴백: {}", e.getMessage());
            return new AiService.IntentResult("CONTINUE", "분류 실패: " + e.getMessage());
        }
    }

    private AiService.IntentResult parseIntentJson(String content) {
        try {
            String t = content.trim();
            if (t.startsWith("```")) {
                int firstNewline = t.indexOf('\n');
                if (firstNewline > 0) t = t.substring(firstNewline + 1);
                if (t.endsWith("```")) t = t.substring(0, t.length() - 3);
                t = t.trim();
            }
            int s = t.indexOf('{');
            int e = t.lastIndexOf('}');
            if (s >= 0 && e > s) t = t.substring(s, e + 1);
            JsonNode node = objectMapper.readTree(t);
            String intent = node.path("intent").asText("").trim().toUpperCase();
            String reason = node.path("reason").asText("").trim();
            switch (intent) {
                case "ACCEPT": case "CALLBACK": case "REJECT": case "CONTINUE":
                    return new AiService.IntentResult(intent, reason);
                default:
                    log.warn("[classifyIntent] 알 수 없는 intent={}, raw={}", intent, content);
                    return new AiService.IntentResult("CONTINUE", "알 수 없는 라벨: " + intent);
            }
        } catch (Exception ex) {
            log.warn("[classifyIntent] JSON 파싱 실패, raw='{}'", content);
            return new AiService.IntentResult("CONTINUE", "JSON 파싱 실패");
        }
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
