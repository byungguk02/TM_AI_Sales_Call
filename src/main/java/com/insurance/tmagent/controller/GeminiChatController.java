package com.insurance.tmagent.controller;

import com.insurance.tmagent.service.GeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class GeminiChatController {

    private final GeminiService geminiService;

    @GetMapping("/ai-test")
    public String page(Model model) {
        model.addAttribute("modelName", geminiService.getModel());
        return "ai/chat";
    }

    @PostMapping(value = "/api/ai/chat")
    @ResponseBody
    public Map<String, Object> chat(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "").trim();
        if (message.isEmpty()) {
            return Map.of("ok", false, "error", "메시지를 입력하세요.");
        }
        try {
            long start = System.currentTimeMillis();
            String reply = geminiService.chat(message);
            long elapsed = System.currentTimeMillis() - start;
            return Map.of(
                    "ok", true,
                    "reply", reply,
                    "elapsedMs", elapsed,
                    "model", geminiService.getModel()
            );
        } catch (Exception e) {
            log.error("Gemini chat 호출 실패", e);
            return Map.of("ok", false, "error", e.getMessage() == null ? "알 수 없는 오류" : e.getMessage());
        }
    }
}
