package com.insurance.tmagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 통화 중 고객이 누른 키패드 1건 단위 기록.
 */
@Entity
@Table(name = "keypad_logs", indexes = {
        @Index(name = "idx_keypad_logs_call_id", columnList = "call_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KeypadLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "call_id", nullable = false)
    private Call call;

    /** 입력된 키 코드 (1~5, *, # 등) */
    @Column(name = "key_code", nullable = false, length = 4)
    private String keyCode;

    /** 같은 통화 내에서의 순번 */
    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo;

    /** 입력 시각 */
    @Column(name = "pressed_at", nullable = false)
    private LocalDateTime pressedAt;

    @PrePersist
    protected void onCreate() {
        if (pressedAt == null) pressedAt = LocalDateTime.now();
    }
}
