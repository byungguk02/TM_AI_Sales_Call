package com.insurance.tmagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.tmagent.domain.Customer.InsuranceType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerSimulatorService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${ollama.url:http://localhost:11434}")
    private String ollamaUrl;

    @Value("${ollama.model:qwen2.5:7b}")
    private String model;

    public String simulate(InsuranceType insuranceType, String agentUtterance) {
        // 70% 긍정 / 30% 거절 비율 결정
        ResponseMood mood = ThreadLocalRandom.current().nextInt(100) < 70
                ? ResponseMood.POSITIVE
                : ResponseMood.REJECT;
        log.info("[CustomerSimulator] insuranceType={}, mood={}", insuranceType, mood);

        String systemPrompt = buildCustomerPrompt(insuranceType, mood);

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user",
                "content", agentUtterance + "\n\n[반드시 한국어로만 답하세요. 중국어 한자, 영어 단어 절대 사용 금지. Korean only.]"));

        for (int attempt = 0; attempt < 3; attempt++) {
            String content = callOllama(messages);
            if (content == null || content.isBlank()) {
                return "잠시만요, 잘 못 들었어요.";
            }
            if (!containsForbiddenChars(content)) {
                return content;
            }
            log.warn("외국어 감지 - 재시도 {}/2 - 응답: {}", attempt + 1, content);
            messages.add(Map.of("role", "assistant", "content", content));
            messages.add(Map.of("role", "user",
                    "content", "방금 한국어가 아닌 문자가 섞여있어요. 반드시 순수한 한국어로만 다시 답해주세요. Korean only!"));
        }
        return "네, 알겠습니다.";
    }

    private String callOllama(List<Map<String, Object>> messages) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", false);

        try {
            String raw = webClientBuilder.build()
                    .post()
                    .uri(ollamaUrl + "/v1/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode node = objectMapper.readTree(raw);
            return node.path("choices").path(0).path("message").path("content").asText("").trim();
        } catch (Exception e) {
            log.error("고객 시뮬레이터 Ollama 호출 실패", e);
            return null;
        }
    }

    /** 중국어/일본어 한자 및 영어 단어가 섞였는지 검사 */
    private boolean containsForbiddenChars(String text) {
        for (char c : text.toCharArray()) {
            // CJK 통합 한자 (중국어 한자)
            if (c >= '一' && c <= '鿿') return true;
            // 일본어 히라가나/카타카나
            if (c >= '぀' && c <= 'ヿ') return true;
        }
        // 영어 단어가 3글자 이상 연속되면 외국어로 간주 (이름이나 약어는 허용)
        int englishRun = 0;
        for (char c : text.toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                englishRun++;
                if (englishRun >= 4) return true;
            } else {
                englishRun = 0;
            }
        }
        return false;
    }

    private String buildCustomerPrompt(InsuranceType type, ResponseMood mood) {
        String roleBase = (type == InsuranceType.CAR)
                ? "자동차보험 갱신을 앞둔 40대 직장인 한국인 고객"
                : "장기보험 가입을 고려중인 35세 직장인 한국인 고객";
        String topic = (type == InsuranceType.CAR) ? "자동차보험" : "장기보험";

        String moodBlock = (mood == ResponseMood.POSITIVE)
                ? """
                    # 이번 응답 무드: 긍정적 (반드시 아래 케이스 중 하나만 선택)
                    1) 즉시 상담 수락: 마침 관심이 있었다며 "그럼 1번 누를게요" 라고 말함
                    2) 가격/조건 문의 후 수락: "보험료가 어떻게 되나요? 일단 1번 누를게요" 같은 식으로 1번 선택
                    3) 콜백 요청: 지금 바쁘지만 관심은 있음. "지금 좀 바쁜데, 2번 누를게요" 라고 말함
                    4) 가족 상의 필요: 배우자/부모님과 상의 후 받겠다며 "2번 누를게요" 라고 말함

                    ⚠ 반드시 1번 또는 2번을 선택하세요. 3번(거절)은 절대 선택하지 마세요.
                    """
                : """
                    # 이번 응답 무드: 거절
                    아래 사유 중 하나로 자연스럽게 거절합니다:
                    - 이미 다른 보험사 상품에 가입되어 있음
                    - 보험이 이미 많아서 추가 가입은 부담됨
                    - 관심이 전혀 없음
                    - 더 이상 권유 전화 받기 싫음

                    반드시 "3번 누를게요" 또는 "괜찮습니다, 3번 누를게요" 같이 3번 선택 표현으로 마무리하세요.
                    절대 1번이나 2번을 선택하지 마세요.
                    """;

        String roleBlock = """
                # 역할
                당신은 %s 입니다.
                한화손해보험 TM 상담사로부터 %s 상담 전화를 받고 있습니다.

                %s
                """.formatted(roleBase, topic, moodBlock);

        return """
                # 언어 규칙 (최우선 / HIGHEST PRIORITY)
                CRITICAL RULE - NEVER BREAK THIS:
                - ONLY use Korean (한국어) in ALL responses. NO exceptions.
                - NEVER use Chinese characters (汉字/漢字).
                - NEVER use Japanese characters (ひらがな/カタカナ).
                - NEVER use English words mid-sentence.
                - 모든 답변은 반드시 순수한 한국어로만 작성하세요.
                - 중국어 한자, 영어 단어, 일본어 문자를 섞어 쓰는 것은 절대 금지입니다.

                %s

                # 응답 규칙
                - 한국 사람이 일상적으로 쓰는 자연스러운 말투로 답하세요.
                - 짧고 자연스럽게 (1~3문장).
                - 키패드 번호는 자연스럽게 언급. 예: "그럼 1번 누를게요", "2번으로 할게요"
                - 상담사가 자기소개를 하면, 짧게 인사 + 위 케이스 중 하나로 응답

                # 최종 확인
                다시 한번 강조: 반드시 한국어로만 답변. 중국어 한자/영어 단어 혼용 절대 금지.
                """.formatted(roleBlock);
    }

    /** 응답 무드 (긍정 70% / 거절 30%) */
    private enum ResponseMood {
        POSITIVE,
        REJECT
    }
}
