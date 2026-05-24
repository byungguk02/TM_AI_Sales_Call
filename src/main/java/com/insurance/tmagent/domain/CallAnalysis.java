package com.insurance.tmagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 통화 단위 AI 분석 결과 (Call 1건당 1건).
 * RecordingFile 기반 분석인 AnalysisResult 와는 별개로,
 * 실시간 통화(STT + AI Agent) 흐름의 분석 결과를 저장한다.
 */
@Entity
@Table(name = "call_analyses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CallAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "call_id", nullable = false, unique = true)
    private Call call;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** 대화 요약 */
    @Column(columnDefinition = "TEXT")
    private String summary;

    /** 고객 감정 분류 */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Sentiment sentiment;

    /** 주요 키워드 */
    @Column(length = 500)
    private String keywords;

    /** 콜백 필요 여부 */
    @Column(name = "callback_required")
    private Boolean callbackRequired;

    /** 콜백 우선순위 (1: 높음, 2: 중간, 3: 낮음) */
    @Column(name = "callback_priority")
    private Integer callbackPriority;

    /** AI 원본 응답 */
    @Column(name = "raw_response", columnDefinition = "TEXT")
    private String rawResponse;

    /** 분석에 사용된 모델 */
    @Column(name = "model_used")
    private String modelUsed;

    @Column(name = "analyzed_at")
    private LocalDateTime analyzedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (analyzedAt == null) analyzedAt = LocalDateTime.now();
        createdAt = LocalDateTime.now();
    }

    public enum Sentiment {
        POSITIVE,
        NEUTRAL,
        NEGATIVE
    }
}
