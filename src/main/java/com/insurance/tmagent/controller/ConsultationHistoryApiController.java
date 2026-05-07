package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.ConsultationHistory;
import com.insurance.tmagent.service.ConsultationHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers/{customerId}/consultation-histories")
@RequiredArgsConstructor
public class ConsultationHistoryApiController {

    private final ConsultationHistoryService consultationHistoryService;

    @GetMapping
    public List<ConsultationHistory> list(@PathVariable String customerId) {
        return consultationHistoryService.findByCustomerId(customerId);
    }

    @PostMapping
    public ConsultationHistory create(@PathVariable String customerId,
                                      @RequestBody Map<String, String> body) {
        String key = body.getOrDefault("key", "");
        return consultationHistoryService.record(customerId, key);
    }
}
