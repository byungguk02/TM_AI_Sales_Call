package com.insurance.tmagent.domain;

import com.insurance.tmagent.domain.Customer.InsuranceType;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "scripts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Script {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title; // 스크립트 제목

    @Column(length = 50)
    private String category; // 카테고리 (인사말, 상품안내, 마무리 등)

    /** 보험구분 (null이면 공통) */
    @Enumerated(EnumType.STRING)
    @Column(name = "insurance_type", length = 10)
    private InsuranceType insuranceType;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content; // 고객에게 읽어줄 대사

    @Builder.Default
    private Boolean enabled = true; // 사용 여부

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (enabled == null) enabled = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
