package com.insurance.tmagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 통화 중 발화/메시지 1건 단위 기록.
 * 고객 STT, 상담사 응대, AI 채팅 메시지를 모두 시간순으로 저장한다.
 */
@Entity
@Table(name = "consultation_logs", indexes = {
        @Index(name = "idx_consultation_logs_call_id", columnList = "call_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConsultationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "call_id", nullable = false)
    private Call call;

    /** 발화자 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Speaker speaker;

    /** 발화 내용 (STT 변환 텍스트, AI 응답 등) */
    @Column(columnDefinition = "TEXT", nullable = false)
    private String utterance;

    /** 같은 통화 내에서의 순번 */
    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo;

    /** 발화 시각 */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public enum Speaker {
        CUSTOMER,   // 고객
        AGENT,      // 사람 상담사
        AGENT_AI    // AI 상담사
    }
}
