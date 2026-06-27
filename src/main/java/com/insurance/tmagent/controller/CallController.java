package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.domain.CallAnalysis;
import com.insurance.tmagent.domain.ConsultationLog;
import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.KeypadLog;
import com.insurance.tmagent.repository.CustomerRepository;
import com.insurance.tmagent.repository.ScriptRepository;
import com.insurance.tmagent.service.AiService;
import com.insurance.tmagent.service.CallService;
import com.insurance.tmagent.service.CustomerSimulatorService;
import com.insurance.tmagent.util.KoreanText;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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
    private final CustomerRepository customerRepository;
    private final ScriptRepository scriptRepository;
    private final CustomerSimulatorService customerSimulatorService;
    private final AiService aiService;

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

    /**
     * 고객 AI 시뮬레이터 — TM 상담사 발화를 받아 고객 페르소나(CAR/INS)로 응답 생성
     * body: { agentUtterance: "..." }
     */
    @PostMapping("/{callId}/customer-simulate")
    public Map<String, Object> customerSimulate(@PathVariable Long callId,
                                                @RequestBody Map<String, String> body) {
        Call call = callService.findById(callId);
        Customer customer = call.getCustomer();
        Customer.InsuranceType type = customer.getInsuranceType();

        String agentUtterance = body.getOrDefault("agentUtterance", "");
        String reply = customerSimulatorService.simulate(type, agentUtterance);

        return Map.of(
                "reply", reply,
                "insuranceType", type == null ? "" : type.name(),
                "model", "ollama"
        );
    }

    /**
     * 고객 발화 의도 분류 — ACCEPT/CALLBACK/REJECT/CONTINUE 반환.
     * 프론트엔드는 CONTINUE 가 아니면 클로징 멘트를 재생한 뒤 자동 종료한다.
     * body: { message: "고객 발화", history?: [{role, text}, ...] }
     */
    @PostMapping("/{callId}/classify-intent")
    @SuppressWarnings("unchecked")
    public Map<String, Object> classifyIntent(@PathVariable Long callId,
                                              @RequestBody Map<String, Object> body) {
        String message = body.get("message") == null ? "" : body.get("message").toString().trim();
        List<Map<String, String>> history = (List<Map<String, String>>) body.getOrDefault("history", List.of());
        if (message.isEmpty()) {
            return Map.of("intent", "CONTINUE", "reason", "빈 메시지");
        }
        AiService.IntentResult result = aiService.classifyIntent(history, message);
        log.info("[classifyIntent] callId={}, intent={}, reason={}", callId, result.intent(), result.reason());
        return Map.of("intent", result.intent(), "reason", result.reason());
    }

    /** 고객의 보험구분에 맞는 오프닝 스크립트 반환 (고객명·제휴처 치환 완료) */
    @GetMapping("/opening-script")
    public Map<String, Object> openingScript(@RequestParam String customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("고객을 찾을 수 없습니다. ID=" + customerId));

        Customer.InsuranceType type = customer.getInsuranceType();
        String text = scriptRepository
                .findTopByInsuranceTypeAndCategoryAndEnabledTrue(type, "오프닝")
                .map(s -> KoreanText.applyParticles(s.getContent()
                        .replace("{name}", customer.getName() == null ? "고객" : customer.getName())
                        .replace("{partnerName}", customer.getPartnerName() == null ? "" : customer.getPartnerName())))
                .orElse("안녕하세요 고객님. 저는 한화손해보험 상담사입니다.");

        return Map.of("script", text, "insuranceType", type == null ? "" : type.name());
    }

    /**
     * 텍스트를 macOS `say` 명령으로 음성(AIFF) 변환해 바이트로 반환.
     * Chrome speechSynthesis 가 안 될 때 폴백으로 사용.
     */
    @GetMapping("/tts")
    public ResponseEntity<byte[]> tts(@RequestParam String text,
                                      @RequestParam(defaultValue = "Yuna (Premium)") String voice) throws IOException, InterruptedException {
        long t0 = System.currentTimeMillis();
        String preview = text == null ? "" : text.substring(0, Math.min(30, text.length()));
        log.info("[TTS] >>> 진입 voice='{}' textLen={} preview='{}'",
                voice, text == null ? 0 : text.length(), preview);
        if (text == null || text.isBlank()) {
            log.warn("[TTS] 빈 텍스트 - 400 반환");
            return ResponseEntity.badRequest().build();
        }
        Path tmp = Files.createTempFile("tts-", ".wav");
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "/usr/bin/say",
                    "-v", voice,
                    "--data-format=LEI16@22050",
                    "--file-format=WAVE",
                    "-o", tmp.toString(),
                    text);
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            int code = proc.waitFor();
            if (code != 0) {
                log.error("[TTS] say 명령 실패 (exit={}) voice='{}'", code, voice);
                return ResponseEntity.internalServerError().build();
            }
            byte[] bytes = Files.readAllBytes(tmp);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("audio/wav"));
            headers.setContentLength(bytes.length);
            log.info("[TTS] <<< 완료 voice='{}' bytes={} elapsedMs={}",
                    voice, bytes.length, System.currentTimeMillis() - t0);
            return new ResponseEntity<>(bytes, headers, 200);
        } finally {
            try { Files.deleteIfExists(tmp); } catch (Exception ignored) {}
        }
    }

    private String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
