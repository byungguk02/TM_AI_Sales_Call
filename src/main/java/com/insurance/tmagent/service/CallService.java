package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.domain.Call.ResultType;
import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.repository.CallRepository;
import com.insurance.tmagent.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CallService {

    private final CallRepository callRepository;
    private final CustomerRepository customerRepository;

    public List<Call> findByCustomerId(String customerId) {
        return callRepository.findByCustomerIdOrderByStartedAtDesc(customerId);
    }

    public List<Call> findAll() {
        return callRepository.findAllWithCustomer();
    }

    /**
     * 키패드 입력 한 건을 새 통화 건으로 기록한다.
     * (기존 ConsultationHistoryService.record와 동일한 의미)
     */
    @Transactional
    public Call recordKeypress(String customerId, String key) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("고객을 찾을 수 없습니다. ID: " + customerId));

        ResultType type;
        String message;
        switch (key == null ? "" : key) {
            case "1":
                type = ResultType.ACCEPT;
                message = "1번 선택 · 즉시 상담을 수락하셨습니다.";
                break;
            case "2":
                type = ResultType.CALLBACK;
                message = "2번 선택 · 상담 신청(콜백)을 요청하셨습니다.";
                break;
            case "3":
                type = ResultType.REJECT;
                message = "3번 선택 · 상담을 진행하지 않으십니다.";
                break;
            case "4":
                type = ResultType.AI_CHAT;
                message = "4번 선택 · AI 상담사와 채팅 연결을 요청하셨습니다.";
                break;
            default:
                type = ResultType.OTHER;
                message = "'" + key + "' 키 입력 (유효하지 않은 응답).";
        }

        Call call = Call.builder()
                .customer(customer)
                .direction(Call.Direction.OUTBOUND)
                .keyPressed(key)
                .resultType(type)
                .resultMessage(message)
                .startedAt(LocalDateTime.now())
                .build();
        return callRepository.save(call);
    }
}
