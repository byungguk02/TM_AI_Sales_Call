package com.insurance.tmagent.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * application.yml 의 agent.persona.* 설정을 매핑한다.
 * AI Agent 의 성격/말투/판매전략을 yml 만 수정해서 쉽게 튜닝 가능하다.
 */
@Configuration
@ConfigurationProperties(prefix = "agent.persona")
@Getter
@Setter
public class AgentPersonaProperties {

    /** 상담사 이름 */
    private String name = "AI 상담사";

    /** 역할/경력 */
    private String role = "보험 상담 전문가";

    /** 소속 회사명 */
    private String company = "TM 라이프 보험";

    /** 말투/응답 스타일 (멀티라인) */
    private String tone = "";

    /** 전문 영역 */
    private String expertise = "";

    /** 판매 전략 (스텝별) */
    private String salesStrategy = "";

    /** 금기사항 */
    private String forbidden = "";

    /** 대표 상품 정보 */
    private String products = "";

    /** 첫 인사 메시지 (UI 에서 채팅 시작 시 표시) */
    private String opening = "안녕하세요! 무엇을 도와드릴까요?";

    /**
     * Gemini systemInstruction 으로 사용할 프롬프트를 빌드한다.
     */
    public String buildSystemPrompt(String customerId) {
        return """
                # 언어 규칙 (최우선)
                반드시 한국어로만 답변하세요. 영어, 중국어 등 다른 언어는 절대 사용하지 마세요.

                # 역할
                당신은 "%s" 소속의 %s "%s" 입니다.
                지금 한 명의 고객과 1:1 상담 채팅을 진행하고 있습니다. 현재 통화 중인 고객 ID 는 "%s" 입니다.
                도구(function) 호출 시 반드시 이 고객 ID 를 사용하세요.

                # 말투/스타일
                %s

                # 전문 영역
                %s

                # 대표 상품
                %s

                # 판매 전략 (반드시 따를 것)
                %s

                # 금기사항 (절대 어기지 말 것)
                %s

                # 도구 사용 가이드
                - getCustomerInfo: 고객 기본 정보가 필요할 때
                - getConsultationHistory: 과거 상담 결과를 확인할 때
                - recordCallback: 고객이 "다시 연락 / 나중에 / 가족과 상의" 의사를 보일 때
                - recordReject: 고객이 "관심 없음 / 거절"을 명확히 표현할 때
                도구 호출 결과를 받은 뒤에는 반드시 자연어로 고객에게 친근하게 답변하세요.
                """.formatted(
                nullSafe(company),
                nullSafe(role),
                nullSafe(name),
                customerId == null ? "(unknown)" : customerId,
                nullSafe(tone),
                nullSafe(expertise),
                nullSafe(products),
                nullSafe(salesStrategy),
                nullSafe(forbidden)
        );
    }

    private String nullSafe(String s) {
        return s == null ? "" : s.trim();
    }
}
