package com.insurance.tmagent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gemini Function Calling 으로 AI Agent 가 호출할 수 있는 도구 함수 모음.
 *
 * <p>각 메소드는 Map(JSON) 으로 결과를 반환하며, Gemini 가 functionResponse 로 받아 활용한다.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AgentToolService {

    private final CustomerRepository customerRepository;
    private final CallService callService;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Gemini 에 전달할 tools(함수 선언) JSON 을 생성한다.
     */
    public Map<String, Object> getToolsDeclaration() {
        List<Map<String, Object>> functionDeclarations = List.of(
                Map.of(
                        "name", "getCustomerInfo",
                        "description", "지정된 고객 ID 의 기본 정보를 조회합니다. 고객명/연락처/마케팅 동의 여부/종기일자/제휴사명을 반환합니다.",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "customerId", Map.of(
                                                "type", "string",
                                                "description", "고객 ID (예: T0000001)"
                                        )
                                ),
                                "required", List.of("customerId")
                        )
                ),
                Map.of(
                        "name", "getConsultationHistory",
                        "description", "지정된 고객의 과거 상담 이력(통화 결과)을 최신순으로 조회합니다.",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "customerId", Map.of(
                                                "type", "string",
                                                "description", "고객 ID"
                                        ),
                                        "limit", Map.of(
                                                "type", "integer",
                                                "description", "최대 조회 건수 (기본 5)"
                                        )
                                ),
                                "required", List.of("customerId")
                        )
                ),
                Map.of(
                        "name", "recordCallback",
                        "description", "고객이 콜백(다시 전화 요청)을 원할 때 콜백 예약 이력을 저장합니다.",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "customerId", Map.of(
                                                "type", "string",
                                                "description", "고객 ID"
                                        ),
                                        "reason", Map.of(
                                                "type", "string",
                                                "description", "콜백 사유 (예: 가족과 상의 후 결정)"
                                        )
                                ),
                                "required", List.of("customerId")
                        )
                ),
                Map.of(
                        "name", "recordReject",
                        "description", "고객이 상담을 거절했을 때 거절 이력을 저장합니다.",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "customerId", Map.of(
                                                "type", "string",
                                                "description", "고객 ID"
                                        ),
                                        "reason", Map.of(
                                                "type", "string",
                                                "description", "거절 사유"
                                        )
                                ),
                                "required", List.of("customerId")
                        )
                )
        );

        return Map.of("functionDeclarations", functionDeclarations);
    }

    /**
     * Gemini 가 functionCall 로 보낸 함수명+인자를 실제로 실행한다.
     */
    public Map<String, Object> invoke(String functionName, Map<String, Object> args) {
        try {
            log.info("AgentTool 호출: {} args={}", functionName, args);
            return switch (functionName) {
                case "getCustomerInfo" -> getCustomerInfo(asString(args.get("customerId")));
                case "getConsultationHistory" -> getConsultationHistory(
                        asString(args.get("customerId")),
                        args.get("limit") instanceof Number n ? n.intValue() : 5
                );
                case "recordCallback" -> recordCallback(
                        asString(args.get("customerId")),
                        asString(args.get("reason"))
                );
                case "recordReject" -> recordReject(
                        asString(args.get("customerId")),
                        asString(args.get("reason"))
                );
                default -> Map.of("ok", false, "error", "지원하지 않는 함수: " + functionName);
            };
        } catch (Exception e) {
            log.error("AgentTool 실행 실패: {}", functionName, e);
            return Map.of("ok", false, "error", e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    // ===== 실제 도구 구현 =====

    public Map<String, Object> getCustomerInfo(String customerId) {
        Customer c = customerRepository.findById(customerId).orElse(null);
        if (c == null) {
            return Map.of("ok", false, "error", "고객을 찾을 수 없습니다. ID=" + customerId);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", c.getId());
        data.put("name", c.getName());
        data.put("phone", c.getPhone());
        data.put("marketingAgreed", c.getMarketingAgreed());
        data.put("expirationDate", c.getExpirationDate());
        data.put("partnerName", c.getPartnerName());
        return Map.of("ok", true, "data", data);
    }

    public Map<String, Object> getConsultationHistory(String customerId, int limit) {
        List<Call> list = callService.findByCustomerId(customerId);
        List<Map<String, Object>> items = list.stream()
                .limit(Math.max(1, limit))
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("consultedAt", c.getStartedAt() == null ? null : c.getStartedAt().format(DT));
                    m.put("endedAt", c.getEndedAt() == null ? null : c.getEndedAt().format(DT));
                    m.put("durationSeconds", c.getDurationSeconds());
                    m.put("callResult", c.getCallResult() == null ? null : c.getCallResult().name());
                    m.put("resultMessage", describeCallResult(c.getCallResult()));
                    return m;
                })
                .toList();
        return Map.of("ok", true, "count", items.size(), "histories", items);
    }

    private String describeCallResult(Call.CallResult result) {
        if (result == null) return null;
        return switch (result) {
            case ACCEPT -> "고객이 즉시 상담을 수락함";
            case CALLBACK -> "고객이 콜백(다시 전화)을 요청함";
            case REJECT -> "고객이 상담을 거절함";
            case AI_CHAT -> "AI 상담사와 연결됨";
            case NO_ANSWER -> "고객이 응답하지 않음";
            case ENDED -> "통화가 결과 없이 종료됨";
        };
    }

    @Transactional
    public Map<String, Object> recordCallback(String customerId, String reason) {
        // AI Agent 가 통화 컨텍스트 없이 호출하는 경우를 위해 임시 Call 1건을 만들어 기록한다.
        Call call = callService.startCall(customerId, "AI Agent");
        callService.recordKeypress(call.getId(), "2");
        callService.endCall(call.getId(), Call.CallResult.CALLBACK);
        return Map.of(
                "ok", true,
                "message", "콜백 예약이 저장되었습니다." + (reason == null ? "" : " 사유: " + reason),
                "savedAt", LocalDateTime.now().format(DT),
                "callId", call.getId()
        );
    }

    @Transactional
    public Map<String, Object> recordReject(String customerId, String reason) {
        Call call = callService.startCall(customerId, "AI Agent");
        callService.recordKeypress(call.getId(), "3");
        callService.endCall(call.getId(), Call.CallResult.REJECT);
        return Map.of(
                "ok", true,
                "message", "거절 이력이 저장되었습니다." + (reason == null ? "" : " 사유: " + reason),
                "savedAt", LocalDateTime.now().format(DT),
                "callId", call.getId()
        );
    }

    private String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
