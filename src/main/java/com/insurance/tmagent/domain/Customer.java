package com.insurance.tmagent.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customers", uniqueConstraints = {
        @UniqueConstraint(name = "uk_customers_phone", columnNames = "phone")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {

    /** 고객 PK (T0000001 형식) */
    @Id
    @Column(length = 8, nullable = false, updatable = false)
    private String id;

    /** 고객명 */
    @Column(nullable = false)
    private String name;

    /** 핸드폰번호 (중복 불가) */
    @Column(nullable = false, unique = true)
    private String phone;

    /** 마케팅 동의 여부 (Y/N) */
    @Column(name = "marketing_agreed", length = 1)
    private String marketingAgreed;

    /** 종기일자 (yyyyMMdd) */
    @Column(name = "expiration_date", length = 8)
    private String expirationDate;

    /** 제휴사명 */
    @Column(name = "partner_name")
    private String partnerName;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RecordingFile> recordingFiles = new ArrayList<>();

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ConsultationHistory> consultationHistories = new ArrayList<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}