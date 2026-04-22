package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.RecordingFile;
import com.insurance.tmagent.domain.SttResult;
import com.insurance.tmagent.repository.RecordingFileRepository;
import com.insurance.tmagent.repository.SttResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * STT 서비스 (Mock 구현)
 * POC 단계에서는 실제 STT 대신 Mock 데이터를 반환합니다.
 * 추후 Google Cloud STT 또는 CLOVA Speech로 교체 예정
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SttService {

    private final SttResultRepository sttResultRepository;
    private final RecordingFileRepository recordingFileRepository;

    /**
     * Mock STT 변환
     * 실제 구현 시에는 음성 파일을 STT API로 전송하여 텍스트로 변환
     */
    @Transactional
    public SttResult convertToText(Long recordingFileId) {
        RecordingFile recordingFile = recordingFileRepository.findById(recordingFileId)
                .orElseThrow(() -> new IllegalArgumentException("녹취파일을 찾을 수 없습니다. ID: " + recordingFileId));

        // 이미 변환된 결과가 있는지 확인
        Optional<SttResult> existingResult = sttResultRepository.findByRecordingFileId(recordingFileId);
        if (existingResult.isPresent()) {
            return existingResult.get();
        }

        // 상태 업데이트
        recordingFile.setStatus(RecordingFile.ProcessingStatus.PROCESSING);

        // Mock 텍스트 생성 (실제 구현 시 STT API 호출)
        String mockTranscript = generateMockTranscript(recordingFile.getFileName());

        // STT 결과 저장
        SttResult sttResult = SttResult.builder()
                .recordingFile(recordingFile)
                .transcriptText(mockTranscript)
                .confidence(0.95)
                .language("ko-KR")
                .wordCount(countWords(mockTranscript))
                .convertedAt(LocalDateTime.now())
                .build();

        sttResult = sttResultRepository.save(sttResult);

        // 녹취파일 상태 업데이트
        recordingFile.setStatus(RecordingFile.ProcessingStatus.COMPLETED);
        recordingFile.setSttResult(sttResult);

        log.info("STT 변환 완료 - RecordingFile ID: {}, 텍스트 길이: {}", recordingFileId, mockTranscript.length());

        return sttResult;
    }

    public Optional<SttResult> findByRecordingFileId(Long recordingFileId) {
        return sttResultRepository.findByRecordingFileId(recordingFileId);
    }

    /**
     * Mock 통화 내용 생성
     * 실제 구현 시 제거 예정
     */
    private String generateMockTranscript(String fileName) {
        // 파일명에 따라 다른 시나리오의 Mock 데이터 반환
        if (fileName != null && fileName.toLowerCase().contains("positive")) {
            return getMockTranscriptPositive();
        } else if (fileName != null && fileName.toLowerCase().contains("negative")) {
            return getMockTranscriptNegative();
        } else {
            return getMockTranscriptNeutral();
        }
    }

    private String getMockTranscriptPositive() {
        return """
            상담사: 안녕하세요, 고객님. 저는 OO보험 상담센터입니다. 잠시 통화 가능하신가요?
            고객: 네, 괜찮습니다.
            상담사: 감사합니다. 이번에 고객님께서 가입하신 자동차보험 만기가 다가와서 연락드렸습니다. 혹시 갱신 관련해서 상담 받아보실 의향이 있으신가요?
            고객: 아, 네. 사실 보험료가 좀 올랐더라고요. 다른 상품도 좀 비교해보고 싶었어요.
            상담사: 그러시군요. 저희가 고객님 운전 경력과 사고 이력을 고려해서 최적의 상품을 안내해 드릴 수 있습니다. 자세한 상담 원하시면 전문 상담사 연결해 드릴까요?
            고객: 네, 좋습니다. 연결해 주세요.
            상담사: 감사합니다. 내일 오후 2시쯤 전문 상담사가 연락드리도록 하겠습니다. 혹시 다른 시간대가 더 좋으시면 말씀해 주세요.
            고객: 내일 오후 2시 괜찮습니다.
            상담사: 알겠습니다. 그럼 좋은 하루 되세요.
            고객: 네, 감사합니다.
            """;
    }

    private String getMockTranscriptNegative() {
        return """
            상담사: 안녕하세요, 고객님. 저는 OO보험 상담센터입니다. 잠시 통화 가능하신가요?
            고객: 지금 바빠서요. 뭔데요?
            상담사: 네, 고객님. 이번에 자동차보험 만기가 다가와서 갱신 안내 차 연락드렸습니다.
            고객: 아, 저 다른 보험사로 이미 갈아탔어요. 더 이상 연락 안 주셔도 됩니다.
            상담사: 아, 그러시군요. 혹시 불편하셨던 점이 있으셨을까요?
            고객: 딱히요. 그냥 보험료가 더 싼 데가 있어서요. 바쁘니까 끊을게요.
            상담사: 네, 알겠습니다. 좋은 하루 되세요.
            고객: 네.
            """;
    }

    private String getMockTranscriptNeutral() {
        return """
            상담사: 안녕하세요, 고객님. 저는 OO보험 상담센터입니다. 잠시 통화 가능하신가요?
            고객: 네, 말씀하세요.
            상담사: 고객님, 이번에 자동차보험 만기가 다가와서 갱신 관련 안내 드리려고 연락드렸습니다. 혹시 상담 받아보실 의향 있으신가요?
            고객: 음... 지금은 좀 바빠서요. 나중에 다시 연락 주실 수 있나요?
            상담사: 네, 물론입니다. 언제쯤 연락드리면 좋을까요?
            고객: 이번 주 금요일 오전에 연락 주시면 될 것 같아요.
            상담사: 알겠습니다. 금요일 오전에 다시 연락드리겠습니다. 혹시 특별히 궁금하신 점이 있으신가요?
            고객: 아니요, 괜찮습니다.
            상담사: 네, 그럼 금요일에 연락드리겠습니다. 좋은 하루 되세요.
            고객: 네, 감사합니다.
            """;
    }

    private int countWords(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return text.split("\\s+").length;
    }
}
