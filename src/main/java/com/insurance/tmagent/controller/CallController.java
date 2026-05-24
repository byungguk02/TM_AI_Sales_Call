package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.domain.CallAnalysis;
import com.insurance.tmagent.domain.ConsultationLog;
import com.insurance.tmagent.domain.KeypadLog;
import com.insurance.tmagent.service.CallService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 통화(콜) 단위 동작 API.
 * 통화 버튼 → startCall, 키패드/발화/분석 → 해당 콜에 누적, 종료 → endCall.
 */
@RestController
@RequestMapping("/api/calls")
@RequiredArgsConstructor
@Slf4j
public class CallController {

    private final CallService callService;

    /** 통화 시작 - body: { customerId, agentName? } → 생성된 Call 반환 */
    @PostMapping
    public Call start(@RequestBody Map<String, String> body) {
        String customerId = body.get("customerId");
        String agentName = body.get("agentName");
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId 가 필요합니다.");
        }
        return callService.startCall(customerId, agentName);
    }

    /** 통화 종료 - body: { callResult? } */
    @PostMapping("/{callId}/end")
    public Call end(@PathVariable Long callId, @RequestBody(required = false) Map<String, String> body) {
        Call.CallResult result = null;
        if (body != null && body.get("callResult") != null && !body.get("callResult").isBlank()) {
            try {
                result = Call.CallResult.valueOf(body.get("callResult"));
            } catch (IllegalArgumentException e) {
                log.warn("알 수 없는 callResult: {}", body.get("callResult"));
            }
        }
        return callService.endCall(callId, result);
    }

    /** 키패드 입력 - body: { keyCode } */
    @PostMapping("/{callId}/keypress")
    public KeypadLog keypress(@PathVariable Long callId, @RequestBody Map<String, String> body) {
        String keyCode = body.getOrDefault("keyCode", "");
        return callService.recordKeypress(callId, keyCode);
    }

    /** 발화 저장 - body: { speaker(CUSTOMER/AGENT/AGENT_AI), utterance } */
    @PostMapping("/{callId}/utterance")
    public ConsultationLog utterance(@PathVariable Long callId, @RequestBody Map<String, String> body) {
        ConsultationLog.Speaker speaker;
        try {
            speaker = ConsultationLog.Speaker.valueOf(body.getOrDefault("speaker", "CUSTOMER"));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("speaker 값이 올바르지 않습니다: " + body.get("speaker"));
        }
        String utterance = body.getOrDefault("utterance", "");
        return callService.recordUtterance(callId, speaker, utterance);
    }

    /** AI 분석 결과 저장 */
    @PostMapping("/{callId}/analysis")
    public CallAnalysis analysis(@PathVariable Long callId, @RequestBody Map<String, Object> body) {
        String summary = asString(body.get("summary"));
        CallAnalysis.Sentiment sentiment = null;
        if (body.get("sentiment") != null) {
            try {
                sentiment = CallAnalysis.Sentiment.valueOf(body.get("sentiment").toString());
            } catch (IllegalArgumentException ignored) {
                // null 로 두고 진행
            }
        }
        String keywords = asString(body.get("keywords"));
        Boolean callbackRequired = body.get("callbackRequired") instanceof Boolean b ? b : null;
        Integer callbackPriority = body.get("callbackPriority") instanceof Number n ? n.intValue() : null;
        String rawResponse = asString(body.get("rawResponse"));
        String modelUsed = asString(body.get("modelUsed"));
        return callService.recordAnalysis(callId, summary, sentiment, keywords,
                callbackRequired, callbackPriority, rawResponse, modelUsed);
    }

    /** 통화 단건 + 키패드/대화 묶음 조회 */
    @GetMapping("/{callId}")
    public Map<String, Object> detail(@PathVariable Long callId) {
        Call call = callService.findById(callId);
        List<KeypadLog> keypads = callService.findKeypadLogs(callId);
        List<ConsultationLog> logs = callService.findConsultationLogs(callId);
        return Map.of(
                "call", call,
                "keypads", keypads,
                "logs", logs
        );
    }

    private String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
