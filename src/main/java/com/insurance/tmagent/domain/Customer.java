package com.insurance.tmagent.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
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

    /** 마케팅 동의 여부 */
    @Column(name = "marketing_agreed", nullable = false)
    @Builder.Default
    private Boolean marketingAgreed = false;

    /** 종기일자 */
    @Column(name = "expiration_date")
    private LocalDate expirationDate;

    /** 제휴사명 */
    @Column(name = "partner_name")
    private String partnerName;

    /** 보험구분 (CAR: 자동차, INS: 장기) */
    @Enumerated(EnumType.STRING)
    @Column(name = "insurance_type", length = 10)
    private InsuranceType insuranceType;

    /** 통화예정일자 (YYYYMMDD 형식) */
    @Column(name = "scheduled_call_date", length = 8)
    private String scheduledCallDate;

    /** 수신거부(DNC) 여부 - 전기통신사업법 준수용 */
    @Column(name = "do_not_call", nullable = false)
    @Builder.Default
    private Boolean doNotCall = false;

    /** 고객 상태 */
    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    @Builder.Default
    private Status status = Status.ACTIVE;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RecordingFile> recordingFiles = new ArrayList<>();

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Call> calls = new ArrayList<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (marketingAgreed == null) marketingAgreed = false;
        if (doNotCall == null) doNotCall = false;
        if (status == null) status = Status.ACTIVE;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum Status {
        ACTIVE,      // 활성
        INACTIVE,    // 비활성
        BLACKLIST    // 블랙리스트
    }

    public enum InsuranceType {
        CAR,  // 자동차보험
        INS   // 장기보험
    }
}