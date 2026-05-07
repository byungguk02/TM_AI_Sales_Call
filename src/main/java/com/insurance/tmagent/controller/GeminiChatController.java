package com.insurance.tmagent.controller;

import com.insurance.tmagent.config.AgentPersonaProperties;
import com.insurance.tmagent.service.GeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class GeminiChatController {

    private final GeminiService geminiService;
    private final AgentPersonaProperties personaProperties;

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

    /**
     * AI Agent 페르소나 정보 (첫 인사 + 상담사명) 조회
     */
    @GetMapping("/api/ai/agent/info")
    @ResponseBody
    public Map<String, Object> agentInfo() {
        return Map.of(
                "name", personaProperties.getName(),
                "role", personaProperties.getRole(),
                "company", personaProperties.getCompany(),
                "opening", personaProperties.getOpening()
        );
    }

    /**
     * AI Agent 모드 - Function Calling + 멀티턴 대화이력 + 고객 컨텍스트.
     * 요청: { customerId, history: [{role, text}, ...], message }
     */
    @PostMapping(value = "/api/ai/agent")
    @ResponseBody
    @SuppressWarnings("unchecked")
    public Map<String, Object> agent(@RequestBody Map<String, Object> body) {
        String message = body.get("message") == null ? "" : body.get("message").toString().trim();
        String customerId = body.get("customerId") == null ? null : body.get("customerId").toString();
        List<Map<String, String>> history = (List<Map<String, String>>) body.getOrDefault("history", List.of());

        if (message.isEmpty()) {
            return Map.of("ok", false, "error", "메시지를 입력하세요.");
        }
        try {
            long start = System.currentTimeMillis();
            GeminiService.AgentChatResult result = geminiService.agentChat(customerId, history, message);
            long elapsed = System.currentTimeMillis() - start;
            return Map.of(
                    "ok", true,
                    "reply", result.reply(),
                    "toolTrace", result.toolTrace(),
                    "elapsedMs", elapsed,
                    "model", geminiService.getModel()
            );
        } catch (Exception e) {
            log.error("AI Agent 호출 실패", e);
            return Map.of("ok", false, "error", e.getMessage() == null ? "알 수 없는 오류" : e.getMessage());
        }
    }
}
