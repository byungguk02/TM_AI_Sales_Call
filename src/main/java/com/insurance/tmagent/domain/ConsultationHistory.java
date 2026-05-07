package com.insurance.tmagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 상담 이력 - 통화 시 고객이 누른 키패드 응답 결과를 저장한다.
 */
@Entity
@Table(name = "consultation_histories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConsultationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** 고객이 입력한 키 (1/2/3 등) */
    @Column(length = 4)
    private String keyPressed;

    /** 응답 분류 */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ResultType resultType;

    /** 표시용 결과 메시지 */
    @Column(length = 500)
    private String resultMessage;

    /** 통화 일시 */
    private LocalDateTime consultedAt;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (consultedAt == null) {
            consultedAt = LocalDateTime.now();
        }
        createdAt = LocalDateTime.now();
    }

    public enum ResultType {
        ACCEPT,    // 1번 - 즉시 상담 수락
        CALLBACK,  // 2번 - 상담 신청(콜백 요청)
        REJECT,    // 3번 - 상담 거절
        AI_CHAT,   // 4번 - AI 상담사 연결
        OTHER      // 그 외 키 입력
    }
}
