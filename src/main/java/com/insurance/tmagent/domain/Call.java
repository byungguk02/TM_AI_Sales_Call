package com.insurance.tmagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 통화(콜) 1건을 표현하는 엔티티.
 * 통화 버튼을 누른 시점에 1건 생성되며, 그 통화 안에서 일어난 키패드 입력/대화/AI분석은
 * 각각 KeypadLog, ConsultationLog, CallAnalysis 에 call_id 로 묶여 저장된다.
 */
@Entity
@Table(name = "calls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Call {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** 통화 방향 (인바운드/아웃바운드) */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    @Builder.Default
    private Direction direction = Direction.OUTBOUND;

    /** 통화의 최종 결과 (키패드 응답과 별개, 상담 진행 결과 의미) */
    @Enumerated(EnumType.STRING)
    @Column(name = "call_result", length = 20)
    private CallResult callResult;

    /** 상담사명 (Agent 테이블 정규화 전 임시) */
    @Column(name = "agent_name", length = 100)
    private String agentName;

    /** 통화 시작 시각 */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** 통화 종료 시각 */
    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    /** 통화 길이(초) */
    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @OneToOne(mappedBy = "call", fetch = FetchType.LAZY)
    private RecordingFile recordingFile;

    @JsonIgnore
    @OneToMany(mappedBy = "call", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<KeypadLog> keypadLogs = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "call", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ConsultationLog> consultationLogs = new ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "call", cascade = CascadeType.ALL, orphanRemoval = true)
    private CallAnalysis analysis;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (startedAt == null) startedAt = LocalDateTime.now();
        if (direction == null) direction = Direction.OUTBOUND;
        createdAt = LocalDateTime.now();
    }

    public enum Direction {
        INBOUND,    // 인입콜
        OUTBOUND    // 발신콜
    }

    /** 통화의 최종 결과 분류 */
    public enum CallResult {
        ACCEPT,      // 상담수락 (키패드 1)
        CALLBACK,    // 콜백요청 (키패드 2)
        REJECT,      // 상담거절 (키패드 3)
        AI_CHAT,     // AI상담 진행 (키패드 4)
        NO_ANSWER,   // 부재중
        ENDED        // 결과 없이 종료
    }
}
