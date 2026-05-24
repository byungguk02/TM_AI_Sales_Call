package com.insurance.tmagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 통화(콜) 1건을 표현하는 엔티티.
 * 키패드 응답(ConsultationHistory), 녹취파일, 통화 메타데이터를 통합 관리한다.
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

    /** 통화 결과 */
    @Enumerated(EnumType.STRING)
    @Column(name = "call_result", length = 20)
    private CallResult callResult;

    /** 상담사명 (Agent 테이블 정규화 전 임시) */
    @Column(name = "agent_name", length = 100)
    private String agentName;

    /** 고객이 입력한 키 (1/2/3 등) */
    @Column(name = "key_pressed", length = 4)
    private String keyPressed;

    /** 키패드 응답 분류 */
    @Enumerated(EnumType.STRING)
    @Column(name = "result_type", length = 20)
    private ResultType resultType;

    /** 표시용 결과 메시지 */
    @Column(name = "result_message", length = 500)
    private String resultMessage;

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

    public enum CallResult {
        CONNECTED,    // 연결 성공
        NO_ANSWER,    // 부재중
        REJECTED,     // 수신 거절
        ENDED         // 통화 종료
    }

    public enum ResultType {
        ACCEPT,    // 1번 - 즉시 상담 수락
        CALLBACK,  // 2번 - 상담 신청(콜백 요청)
        REJECT,    // 3번 - 상담 거절
        AI_CHAT,   // 4번 - AI 상담사 연결
        OTHER      // 그 외 키 입력
    }
}
