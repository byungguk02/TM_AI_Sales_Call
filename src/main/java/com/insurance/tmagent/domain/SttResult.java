package com.insurance.tmagent.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stt_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SttResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recording_file_id", nullable = false)
    private RecordingFile recordingFile;

    @Column(columnDefinition = "TEXT")
    private String transcriptText;  // STT 변환된 텍스트

    private Double confidence;  // 변환 신뢰도

    private String language;  // 인식된 언어

    private Integer wordCount;  // 단어 수

    @Column(length = 500)
    private String errorMessage;  // 오류 메시지 (실패 시)

    @OneToOne(mappedBy = "sttResult", cascade = CascadeType.ALL, orphanRemoval = true)
    private AnalysisResult analysisResult;

    private LocalDateTime convertedAt;  // 변환 완료 일시

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
