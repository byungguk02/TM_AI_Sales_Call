package com.insurance.tmagent.service;

import java.util.List;
import java.util.Map;

public interface AiService {
    String chat(String userMessage);
    AgentChatResult agentChat(String customerId, List<Map<String, String>> history, String userMessage);
    String getModel();

    record AgentChatResult(String reply, List<String> toolTrace) {}
}
