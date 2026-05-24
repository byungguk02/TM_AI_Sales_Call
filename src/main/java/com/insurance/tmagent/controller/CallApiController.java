package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.service.CallService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers/{customerId}/calls")
@RequiredArgsConstructor
public class CallApiController {

    private final CallService callService;

    @GetMapping
    public List<Call> list(@PathVariable String customerId) {
        return callService.findByCustomerId(customerId);
    }

    @PostMapping
    public Call create(@PathVariable String customerId,
                       @RequestBody Map<String, String> body) {
        String key = body.getOrDefault("key", "");
        return callService.recordKeypress(customerId, key);
    }
}
