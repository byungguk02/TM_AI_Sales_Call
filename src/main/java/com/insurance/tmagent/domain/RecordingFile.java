package com.insurance.tmagent.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "recording_files")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordingFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** 어떤 통화 건의 녹취인지 (nullable - 통화 없이 업로드만 한 케이스 허용) */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "call_id")
    private Call call;

    @Column(nullable = false)
    private String fileName;  // 파일명

    @Column(nullable = false)
    private String filePath;  // 파일 경로

    private Long fileSize;  // 파일 크기 (bytes)

    private String fileType;  // 파일 타입 (wav, mp3 등)

    private Integer duration;  // 녹취 길이 (초)

    private LocalDateTime recordedAt;  // 녹취 일시

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ProcessingStatus status = ProcessingStatus.PENDING;

    @OneToOne(mappedBy = "recordingFile", cascade = CascadeType.ALL, orphanRemoval = true)
    private SttResult sttResult;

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

    public enum ProcessingStatus {
        PENDING,      // 대기 중
        PROCESSING,   // 처리 중
        COMPLETED,    // 완료
        FAILED        // 실패
    }
}
