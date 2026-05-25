package com.insurance.tmagent.service;

import java.util.List;
import java.util.Map;

public interface AiService {
    String chat(String userMessage);
    AgentChatResult agentChat(String customerId, List<Map<String, String>> history, String userMessage);

    /**
     * 고객 발화 의도를 ACCEPT(동의) / CALLBACK(콜백요청) / REJECT(거절) / CONTINUE(아직 대화 지속) 로 분류.
     */
    IntentResult classifyIntent(List<Map<String, String>> history, String customerMessage);

    String getModel();

    record AgentChatResult(String reply, List<String> toolTrace) {}

    record IntentResult(String intent, String reason) {}
}
