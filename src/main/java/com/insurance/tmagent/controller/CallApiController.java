package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.service.CallService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 고객별 통화 이력 조회용 API.
 * 통화 동작(시작/종료/키패드/발화/분석)은 {@link CallController} 에서 처리한다.
 */
@RestController
@RequestMapping("/api/customers/{customerId}/calls")
@RequiredArgsConstructor
public class CallApiController {

    private final CallService callService;

    @GetMapping
    public List<Call> list(@PathVariable String customerId) {
        return callService.findByCustomerId(customerId);
    }
}
