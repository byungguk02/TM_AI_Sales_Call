package com.insurance.tmagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.tmagent.config.AgentPersonaProperties;
import com.insurance.tmagent.domain.AnalysisResult;
import com.insurance.tmagent.domain.SttResult;
import com.insurance.tmagent.repository.AnalysisResultRepository;
import com.insurance.tmagent.repository.SttResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class GeminiService implements AiService {

    private final AnalysisResultRepository analysisResultRepository;
    private final SttResultRepository sttResultRepository;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;
    private final AgentToolService agentToolService;
    private final AgentPersonaProperties personaProperties;

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.model}")
    private String model;

    @Value("${gemini.api-url}")
    private String apiUrl;

    /**
     * STT 결과를 분석하여 상담 의사, 요약, 감정 등을 추출
     */
    @Transactional
    public AnalysisResult analyze(Long sttResultId) {
        SttResult sttResult = sttResultRepository.findById(sttResultId)
                .orElseThrow(() -> new IllegalArgumentException("STT 결과를 찾을 수 없습니다. ID: " + sttResultId));

        // 이미 분석된 결과가 있는지 확인
        Optional<AnalysisResult> existingResult = analysisResultRepository.findBySttResultId(sttResultId);
        if (existingResult.isPresent()) {
            return existingResult.get();
        }

        String transcript = sttResult.getTranscriptText();
        
        try {
            // Gemini API 호출
            String rawResponse = callGeminiApi(transcript);
            
            // 응답 파싱
            AnalysisResult analysisResult = parseGeminiResponse(rawResponse, sttResult);
            analysisResult.setRawResponse(rawResponse);
            analysisResult.setModelUsed(model);
            analysisResult.setAnalyzedAt(LocalDateTime.now());

            analysisResult = analysisResultRepository.save(analysisResult);

            log.info("AI 분석 완료 - STT Result ID: {}, 상담의사: {}", sttResultId, analysisResult.getConsultationIntent());

            return analysisResult;

        } catch (Exception e) {
            log.error("Gemini API 호출 실패", e);
            
            // 에러 시에도 결과 저장 (에러 메시지와 함께)
            AnalysisResult errorResult = AnalysisResult.builder()
                    .sttResult(sttResult)
                    .errorMessage(e.getMessage())
                    .modelUsed(model)
                    .analyzedAt(LocalDateTime.now())
                    .build();
            
            return analysisResultRepository.save(errorResult);
        }
    }

    private String callGeminiApi(String transcript) {
        String prompt = buildAnalysisPrompt(transcript);

        String url = String.format("%s/%s:generateContent?key=%s", apiUrl, model, apiKey);

        Map<String, Object> requestBody = Map.of(
            "contents", List.of(
                Map.of("parts", List.of(
                    Map.of("text", prompt)
                ))
            ),
            "generationConfig", Map.of(
                "temperature", 0.3,
                "maxOutputTokens", 2048,
                "thinkingConfig", Map.of("thinkingBudget", 0)
            )
        );

        WebClient webClient = webClientBuilder.build();

        String response = webClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        return response;
    }

    private String buildAnalysisPrompt(String transcript) {
        return """
            다음 보험 상담 통화 내용을 분석해주세요. 반드시 아래 JSON 형식으로만 응답해주세요.
            
            통화 내용:
            \"\"\"
            %s
            \"\"\"
            
            분석 항목:
            1. consultationIntent: 고객의 상담 의사 (YES: 상담 원함, NO: 상담 원하지 않음, UNCERTAIN: 불명확)
            2. summary: 통화 내용 요약 (3-5문장)
            3. sentiment: 고객의 전반적인 감정/태도 (POSITIVE: 긍정적, NEUTRAL: 중립, NEGATIVE: 부정적)
            4. sentimentScore: 감정 점수 (1-10, 1이 가장 부정적, 10이 가장 긍정적)
            5. keywords: 핵심 키워드 (쉼표로 구분)
            6. callbackRequired: 콜백 필요 여부 (true/false)
            7. callbackPriority: 콜백 우선순위 (1: 높음, 2: 중간, 3: 낮음, 콜백 불필요시 null)
            
            JSON 응답 형식:
            {
                "consultationIntent": "YES|NO|UNCERTAIN",
                "summary": "요약 내용",
                "sentiment": "POSITIVE|NEUTRAL|NEGATIVE",
                "sentimentScore": 숫자,
                "keywords": "키워드1, 키워드2, 키워드3",
                "callbackRequired": true|false,
                "callbackPriority": 숫자|null
            }
            
            JSON만 응답하고 다른 텍스트는 포함하지 마세요.
            """.formatted(transcript);
    }

    private AnalysisResult parseGeminiResponse(String rawResponse, SttResult sttResult) {
        try {
            JsonNode rootNode = objectMapper.readTree(rawResponse);
            
            // Gemini 응답 구조에서 텍스트 추출
            String textContent = rootNode
                    .path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText();

            // JSON 부분만 추출 (```json ... ``` 제거)
            textContent = textContent.trim();
            if (textContent.startsWith("```json")) {
                textContent = textContent.substring(7);
            }
            if (textContent.startsWith("```")) {
                textContent = textContent.substring(3);
            }
            if (textContent.endsWith("```")) {
                textContent = textContent.substring(0, textContent.length() - 3);
            }
            textContent = textContent.trim();

            JsonNode analysisNode = objectMapper.readTree(textContent);

            return AnalysisResult.builder()
                    .sttResult(sttResult)
                    .consultationIntent(parseConsultationIntent(analysisNode.path("consultationIntent").asText()))
                    .summary(analysisNode.path("summary").asText())
                    .sentiment(parseSentiment(analysisNode.path("sentiment").asText()))
                    .sentimentScore(analysisNode.path("sentimentScore").asInt())
                    .keywords(analysisNode.path("keywords").asText())
                    .callbackRequired(analysisNode.path("callbackRequired").asBoolean())
                    .callbackPriority(analysisNode.path("callbackPriority").isNull() ? null : analysisNode.path("callbackPriority").asInt())
                    .build();

        } catch (Exception e) {
            log.error("Gemini 응답 파싱 실패: {}", rawResponse, e);
            throw new RuntimeException("AI 응답 파싱 실패: " + e.getMessage(), e);
        }
    }

    private AnalysisResult.ConsultationIntent parseConsultationIntent(String value) {
        try {
            return AnalysisResult.ConsultationIntent.valueOf(value.toUpperCase());
        } catch (Exception e) {
            return AnalysisResult.ConsultationIntent.UNCERTAIN;
        }
    }

    private AnalysisResult.CustomerSentiment parseSentiment(String value) {
        try {
            return AnalysisResult.CustomerSentiment.valueOf(value.toUpperCase());
        } catch (Exception e) {
            return AnalysisResult.CustomerSentiment.NEUTRAL;
        }
    }

    public Optional<AnalysisResult> findBySttResultId(Long sttResultId) {
        return analysisResultRepository.findBySttResultId(sttResultId);
    }

    public List<AnalysisResult> findCallbackRequired() {
        return analysisResultRepository.findCallbackRequiredOrderByPriority();
    }

    /**
     * 자유 텍스트를 Gemini에 전달하고 응답 텍스트만 반환 (테스트/대화용)
     */
    public String chat(String userMessage) {
        String url = String.format("%s/%s:generateContent?key=%s", apiUrl, model, apiKey);

        Map<String, Object> requestBody = Map.of(
            "contents", List.of(
                Map.of("parts", List.of(
                    Map.of("text", userMessage)
                ))
            ),
            "generationConfig", Map.of(
                "temperature", 0.7,
                "maxOutputTokens", 2048,
                "thinkingConfig", Map.of("thinkingBudget", 0)
            )
        );

        WebClient webClient = webClientBuilder.build();

        String response = null;
        RuntimeException lastError = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                response = webClient.post()
                        .uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(requestBody)
                        .retrieve()
                        .onStatus(status -> status.isError(), resp ->
                                resp.bodyToMono(String.class).defaultIfEmpty("")
                                        .map(body -> new RuntimeException(
                                                "Gemini API " + resp.statusCode() + ": " + body)))
                        .bodyToMono(String.class)
                        .block();
                lastError = null;
                break;
            } catch (Exception e) {
                lastError = new RuntimeException(e.getMessage(), e);
                String msg = e.getMessage() == null ? "" : e.getMessage();
                boolean retriable = msg.contains("503") || msg.contains("UNAVAILABLE") || msg.contains("429");
                log.warn("Gemini chat 시도 {}/3 실패: {}", attempt, msg);
                if (!retriable || attempt == 3) break;
                try { Thread.sleep(1500L * attempt); } catch (InterruptedException ignored) {}
            }
        }
        if (lastError != null) throw lastError;

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && candidates.size() > 0) {
                JsonNode parts = candidates.path(0).path("content").path("parts");
                StringBuilder sb = new StringBuilder();
                if (parts.isArray()) {
                    for (JsonNode p : parts) {
                        sb.append(p.path("text").asText(""));
                    }
                }
                String text = sb.toString().trim();
                if (!text.isEmpty()) return text;
            }
            // 에러/빈 응답인 경우 원본 반환
            return response;
        } catch (Exception e) {
            log.error("Gemini chat 응답 파싱 실패", e);
            return response;
        }
    }

    public String getModel() {
        return model;
    }

    // ===== Agent (Function Calling) 멀티턴 =====

    /**
     * Agent 모드 채팅. AI 가 도구 호출이 필요하다고 판단하면 functionCall 을 보내고,
     * 우리는 AgentToolService 로 실행한 후 functionResponse 를 다시 모델에 보낸다.
     * 최종 텍스트 응답을 반환한다.
     */
    public AiService.AgentChatResult agentChat(String customerId, List<Map<String, String>> history, String userMessage) {
        String url = String.format("%s/%s:generateContent?key=%s", apiUrl, model, apiKey);
        WebClient webClient = webClientBuilder.build();

        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null) {
            for (Map<String, String> h : history) {
                String role = h.getOrDefault("role", "user");
                String text = h.getOrDefault("text", "");
                if (text.isEmpty()) continue;
                contents.add(Map.of(
                        "role", role,
                        "parts", List.of(Map.of("text", text))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userMessage))
        ));

        String sys = personaProperties.buildSystemPrompt(customerId);

        Map<String, Object> systemInstruction = Map.of(
                "parts", List.of(Map.of("text", sys))
        );

        Map<String, Object> tools = Map.of(
                "functionDeclarations", agentToolService.getToolsDeclaration().get("functionDeclarations")
        );

        List<String> toolTrace = new ArrayList<>();
        for (int round = 0; round < 5; round++) {
            Map<String, Object> requestBody = Map.of(
                    "systemInstruction", systemInstruction,
                    "contents", contents,
                    "tools", List.of(tools),
                    "generationConfig", Map.of(
                            "temperature", 0.4,
                            "maxOutputTokens", 1024,
                            "thinkingConfig", Map.of("thinkingBudget", 0)
                    )
            );

            String response;
            try {
                response = webClient.post()
                        .uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(requestBody)
                        .retrieve()
                        .onStatus(s -> s.isError(), resp ->
                                resp.bodyToMono(String.class).defaultIfEmpty("")
                                        .map(b -> new RuntimeException("Gemini API " + resp.statusCode() + ": " + b)))
                        .bodyToMono(String.class)
                        .block();
            } catch (Exception e) {
                log.error("agentChat 호출 실패", e);
                throw new RuntimeException(e.getMessage(), e);
            }

            JsonNode root;
            try {
                root = objectMapper.readTree(response);
            } catch (Exception e) {
                throw new RuntimeException("응답 파싱 실패: " + e.getMessage(), e);
            }

            JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
            if (!parts.isArray() || parts.size() == 0) {
                return new AiService.AgentChatResult("(응답 없음)", toolTrace);
            }

            List<JsonNode> functionCalls = new ArrayList<>();
            StringBuilder textBuf = new StringBuilder();
            for (JsonNode p : parts) {
                if (p.has("functionCall")) {
                    functionCalls.add(p.get("functionCall"));
                } else if (p.has("text")) {
                    textBuf.append(p.path("text").asText(""));
                }
            }

            if (functionCalls.isEmpty()) {
                String finalText = textBuf.toString().trim();
                if (finalText.isEmpty()) finalText = "(빈 응답)";
                return new AiService.AgentChatResult(finalText, toolTrace);
            }

            // 모델 응답을 contents 에 그대로 추가
            List<Map<String, Object>> modelParts = new ArrayList<>();
            for (JsonNode p : parts) {
                if (p.has("functionCall")) {
                    JsonNode fc = p.get("functionCall");
                    Map<String, Object> fcMap = new java.util.LinkedHashMap<>();
                    fcMap.put("name", fc.path("name").asText());
                    Map<String, Object> argMap = new java.util.LinkedHashMap<>();
                    JsonNode an = fc.path("args");
                    if (an != null && an.isObject()) {
                        an.fields().forEachRemaining(e -> argMap.put(e.getKey(), jsonNodeToValue(e.getValue())));
                    }
                    fcMap.put("args", argMap);
                    modelParts.add(Map.of("functionCall", fcMap));
                } else if (p.has("text")) {
                    modelParts.add(Map.of("text", p.path("text").asText("")));
                }
            }
            contents.add(Map.of("role", "model", "parts", modelParts));

            // functionResponse 추가
            List<Map<String, Object>> userParts = new ArrayList<>();
            for (JsonNode fc : functionCalls) {
                String name = fc.path("name").asText();
                Map<String, Object> args = new java.util.HashMap<>();
                JsonNode argsNode = fc.path("args");
                if (argsNode != null && argsNode.isObject()) {
                    argsNode.fields().forEachRemaining(e -> args.put(e.getKey(), jsonNodeToValue(e.getValue())));
                }

                Map<String, Object> result = agentToolService.invoke(name, args);
                toolTrace.add(name + "(" + args + ") -> " + result);

                userParts.add(Map.of(
                        "functionResponse", Map.of(
                                "name", name,
                                "response", result
                        )
                ));
            }
            contents.add(Map.of("role", "user", "parts", userParts));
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

        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null) {
            for (Map<String, String> h : history) {
                String role = h.getOrDefault("role", "user");
                String text = h.getOrDefault("text", "");
                if (text.isEmpty()) continue;
                contents.add(Map.of(
                        "role", role,
                        "parts", List.of(Map.of("text", text))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text",
                        "방금 고객이 한 말: \"" + customerMessage + "\"\n위 분류 규칙으로 JSON 한 줄만 출력하세요."))
        ));

        String url = String.format("%s/%s:generateContent?key=%s", apiUrl, model, apiKey);
        Map<String, Object> requestBody = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", contents,
                "generationConfig", Map.of(
                        "temperature", 0.1,
                        "maxOutputTokens", 128,
                        "thinkingConfig", Map.of("thinkingBudget", 0)
                )
        );

        try {
            WebClient client = webClientBuilder.build();
            String response = client.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            JsonNode root = objectMapper.readTree(response);
            JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
            StringBuilder sb = new StringBuilder();
            if (parts.isArray()) {
                for (JsonNode p : parts) sb.append(p.path("text").asText(""));
            }
            return parseIntentJson(sb.toString());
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

    private Object jsonNodeToValue(JsonNode v) {
        if (v == null || v.isNull()) return null;
        if (v.isInt()) return v.asInt();
        if (v.isLong()) return v.asLong();
        if (v.isDouble()) return v.asDouble();
        if (v.isBoolean()) return v.asBoolean();
        if (v.isObject()) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            v.fields().forEachRemaining(e -> m.put(e.getKey(), jsonNodeToValue(e.getValue())));
            return m;
        }
        if (v.isArray()) {
            List<Object> arr = new ArrayList<>();
            v.forEach(it -> arr.add(jsonNodeToValue(it)));
            return arr;
        }
        return v.asText();
    }

}