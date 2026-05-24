package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.domain.CallAnalysis;
import com.insurance.tmagent.domain.ConsultationLog;
import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.KeypadLog;
import com.insurance.tmagent.repository.CallAnalysisRepository;
import com.insurance.tmagent.repository.CallRepository;
import com.insurance.tmagent.repository.ConsultationLogRepository;
import com.insurance.tmagent.repository.CustomerRepository;
import com.insurance.tmagent.repository.KeypadLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CallService {

    private final CallRepository callRepository;
    private final CustomerRepository customerRepository;
    private final KeypadLogRepository keypadLogRepository;
    private final ConsultationLogRepository consultationLogRepository;
    private final CallAnalysisRepository callAnalysisRepository;

    public List<Call> findByCustomerId(String customerId) {
        return callRepository.findByCustomerIdOrderByStartedAtDesc(customerId);
    }

    public List<Call> findAll() {
        return callRepository.findAllWithCustomer();
    }

    public Call findById(Long callId) {
        return callRepository.findById(callId)
                .orElseThrow(() -> new IllegalArgumentException("통화를 찾을 수 없습니다. ID=" + callId));
    }

    public List<KeypadLog> findKeypadLogs(Long callId) {
        return keypadLogRepository.findByCallIdOrderBySequenceNoAsc(callId);
    }

    public List<ConsultationLog> findConsultationLogs(Long callId) {
        return consultationLogRepository.findByCallIdOrderBySequenceNoAsc(callId);
    }

    /** 통화 시작 - 통화 버튼을 누른 시점에 호출 */
    @Transactional
    public Call startCall(String customerId, String agentName) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("고객을 찾을 수 없습니다. ID=" + customerId));

        Call call = Call.builder()
                .customer(customer)
                .direction(Call.Direction.OUTBOUND)
                .agentName(agentName)
                .startedAt(LocalDateTime.now())
                .build();
        return callRepository.save(call);
    }

    /** 통화 종료 - endedAt, duration 자동 채움. callResult 가 비어있으면 ENDED 로 기록 */
    @Transactional
    public Call endCall(Long callId, Call.CallResult callResult) {
        Call call = findById(callId);
        LocalDateTime now = LocalDateTime.now();
        call.setEndedAt(now);
        if (call.getStartedAt() != null) {
            long seconds = Duration.between(call.getStartedAt(), now).getSeconds();
            call.setDurationSeconds((int) Math.max(0, seconds));
        }
        if (callResult != null) {
            call.setCallResult(callResult);
        } else if (call.getCallResult() == null) {
            call.setCallResult(Call.CallResult.ENDED);
        }
        return call;
    }

    /** 키패드 입력 한 건 저장. 1~4 키는 통화 결과(call_result) 도 함께 업데이트한다. */
    @Transactional
    public KeypadLog recordKeypress(Long callId, String keyCode) {
        Call call = findById(callId);
        long currentCount = keypadLogRepository.countByCallId(callId);

        KeypadLog log = KeypadLog.builder()
                .call(call)
                .keyCode(keyCode)
                .sequenceNo((int) currentCount + 1)
                .pressedAt(LocalDateTime.now())
                .build();
        KeypadLog saved = keypadLogRepository.save(log);

        Call.CallResult derived = deriveCallResult(keyCode);
        if (derived != null) {
            call.setCallResult(derived);
        }
        return saved;
    }

    /** 발화/메시지 한 건 저장 */
    @Transactional
    public ConsultationLog recordUtterance(Long callId, ConsultationLog.Speaker speaker, String utterance) {
        Call call = findById(callId);
        long currentCount = consultationLogRepository.countByCallId(callId);

        ConsultationLog log = ConsultationLog.builder()
                .call(call)
                .speaker(speaker)
                .utterance(utterance)
                .sequenceNo((int) currentCount + 1)
                .createdAt(LocalDateTime.now())
                .build();
        return consultationLogRepository.save(log);
    }

    /** AI 분석 결과 저장/갱신 (Call 1건당 1건) */
    @Transactional
    public CallAnalysis recordAnalysis(Long callId,
                                       String summary,
                                       CallAnalysis.Sentiment sentiment,
                                       String keywords,
                                       Boolean callbackRequired,
                                       Integer callbackPriority,
                                       String rawResponse,
                                       String modelUsed) {
        Call call = findById(callId);
        CallAnalysis analysis = callAnalysisRepository.findByCallId(callId).orElse(null);
        if (analysis == null) {
            analysis = CallAnalysis.builder()
                    .call(call)
                    .customer(call.getCustomer())
                    .build();
        }
        analysis.setSummary(summary);
        analysis.setSentiment(sentiment);
        analysis.setKeywords(keywords);
        analysis.setCallbackRequired(callbackRequired);
        analysis.setCallbackPriority(callbackPriority);
        analysis.setRawResponse(rawResponse);
        analysis.setModelUsed(modelUsed);
        analysis.setAnalyzedAt(LocalDateTime.now());
        return callAnalysisRepository.save(analysis);
    }

    private Call.CallResult deriveCallResult(String keyCode) {
        if (keyCode == null) return null;
        return switch (keyCode) {
            case "1" -> Call.CallResult.ACCEPT;
            case "2" -> Call.CallResult.CALLBACK;
            case "3" -> Call.CallResult.REJECT;
            case "4" -> Call.CallResult.AI_CHAT;
            default -> null;
        };
    }
}
