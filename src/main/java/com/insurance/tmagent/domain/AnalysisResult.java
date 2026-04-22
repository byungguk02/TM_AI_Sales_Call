package com.insurance.tmagent.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "analysis_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalysisResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stt_result_id", nullable = false)
    private SttResult sttResult;

    // 상담 의사 판별
    @Enumerated(EnumType.STRING)
    private ConsultationIntent consultationIntent;

    // 대화 요약
    @Column(columnDefinition = "TEXT")
    private String summary;

    // 고객 감정/태도
    @Enumerated(EnumType.STRING)
    private CustomerSentiment sentiment;

    // 상세 감정 점수 (1-10)
    private Integer sentimentScore;

    // 주요 키워드
    @Column(length = 500)
    private String keywords;

    // 콜백 필요 여부
    private Boolean callbackRequired;

    // 콜백 우선순위 (1: 높음, 2: 중간, 3: 낮음)
    private Integer callbackPriority;

    // AI 원본 응답
    @Column(columnDefinition = "TEXT")
    private String rawResponse;

    // 분석에 사용된 모델
    private String modelUsed;

    @Column(length = 500)
    private String errorMessage;

    private LocalDateTime analyzedAt;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum ConsultationIntent {
        YES,        // 상담 의사 있음
        NO,         // 상담 의사 없음
        UNCERTAIN   // 불명확
    }

    public enum CustomerSentiment {
        POSITIVE,   // 긍정적
        NEUTRAL,    // 중립
        NEGATIVE    // 부정적
    }
}
