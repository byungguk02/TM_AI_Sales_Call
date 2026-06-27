package com.insurance.tmagent.controller;

import com.insurance.tmagent.service.WhisperSttService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * STT (Speech-to-Text) API 컨트롤러
 * 네이버 클라우드 CLOVA Speech Recognition을 통해 음성을 텍스트로 변환
 */
@RestController
@RequestMapping("/api/stt")
@RequiredArgsConstructor
@Slf4j
public class SttApiController {

    private final WhisperSttService naverCsrService;

    /**
     * 고객 응답 음성 파일(response.wav)을 텍스트로 변환
     * 5번 키패드 버튼 클릭 시 호출됨
     */
    @PostMapping("/convert/response")
    public Map<String, Object> convertResponseAudio() {
        log.info("고객 응답 음성 STT 변환 요청");
        
        long start = System.currentTimeMillis();
        
        try {
            // static/audio/response.wav 파일을 텍스트로 변환
            String text = naverCsrService.convertSpeechToText("static/audio/response.wav");
            long elapsed = System.currentTimeMillis() - start;
            
            log.info("STT 변환 완료 - 소요시간: {}ms, 결과: {}", elapsed, text);
            
            return Map.of(
                    "ok", true,
                    "text", text,
                    "elapsedMs", elapsed,
                    "source", "naver-csr"
            );
            
        } catch (Exception e) {
            log.error("STT 변환 실패", e);
            return Map.of(
                    "ok", false,
                    "error", e.getMessage() != null ? e.getMessage() : "음성 인식 실패"
            );
        }
    }

    /**
     * 브라우저 마이크로 녹음된 오디오 Blob을 텍스트로 변환
     * (멀티파트 업로드 → Whisper 직접 전달)
     */
    @PostMapping("/convert/upload")
    public Map<String, Object> convertUploadedAudio(@RequestParam("file") MultipartFile file) {
        log.info("업로드 음성 STT 변환 요청 - 파일: {}, 크기: {} bytes",
                file.getOriginalFilename(), file.getSize());

        long start = System.currentTimeMillis();
        try {
            String filename = file.getOriginalFilename();
            if (filename == null || filename.isBlank()) filename = "upload.webm";
            String text = naverCsrService.convertSpeechToText(file.getBytes(), filename);
            long elapsed = System.currentTimeMillis() - start;

            log.info("STT 변환 완료 (업로드) - 소요시간: {}ms, 결과: {}", elapsed, text);

            return Map.of(
                    "ok", true,
                    "text", text,
                    "elapsedMs", elapsed,
                    "source", "whisper-upload"
            );
        } catch (Exception e) {
            log.error("STT 변환 실패 (업로드)", e);
            return Map.of(
                    "ok", false,
                    "error", e.getMessage() != null ? e.getMessage() : "음성 인식 실패"
            );
        }
    }

    /**
     * 지정된 경로의 음성 파일을 텍스트로 변환
     * 
     * @param filePath 클래스패스 내 파일 경로 (예: static/audio/call.wav)
     */
    @PostMapping("/convert")
    public Map<String, Object> convertAudio(@RequestBody Map<String, String> body) {
        String filePath = body.getOrDefault("filePath", "static/audio/response.wav");
        log.info("음성 파일 STT 변환 요청 - 파일: {}", filePath);
        
        long start = System.currentTimeMillis();
        
        try {
            String text = naverCsrService.convertSpeechToText(filePath);
            long elapsed = System.currentTimeMillis() - start;
            
            log.info("STT 변환 완료 - 소요시간: {}ms", elapsed);
            
            return Map.of(
                    "ok", true,
                    "text", text,
                    "elapsedMs", elapsed,
                    "filePath", filePath,
                    "source", "naver-csr"
            );
            
        } catch (Exception e) {
            log.error("STT 변환 실패 - 파일: {}", filePath, e);
            return Map.of(
                    "ok", false,
                    "error", e.getMessage() != null ? e.getMessage() : "음성 인식 실패"
            );
        }
    }
}
