package com.insurance.tmagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.InputStream;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class WhisperSttService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    private static final String WHISPER_URL = "http://localhost:8765/transcribe";

    public String convertSpeechToText(String resourcePath) {
        log.info("Whisper STT 호출 - 파일: {}", resourcePath);
        try {
            ClassPathResource resource = new ClassPathResource(resourcePath);
            byte[] audioData;
            try (InputStream is = resource.getInputStream()) {
                audioData = is.readAllBytes();
            }
            String filename = resourcePath.contains("/") ? resourcePath.substring(resourcePath.lastIndexOf('/') + 1) : resourcePath;
            return callWhisper(audioData, filename);
        } catch (Exception e) {
            log.error("Whisper STT 실패", e);
            throw new RuntimeException("음성 인식 실패: " + e.getMessage(), e);
        }
    }

    public String convertSpeechToText(byte[] audioData, String filename) {
        log.info("Whisper STT 호출 - 업로드 데이터, 파일명: {}, 크기: {} bytes", filename, audioData.length);
        try {
            return callWhisper(audioData, filename);
        } catch (Exception e) {
            log.error("Whisper STT 실패 (업로드)", e);
            throw new RuntimeException("음성 인식 실패: " + e.getMessage(), e);
        }
    }

    private String callWhisper(byte[] audioData, String filename) {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(audioData) {
            @Override
            public String getFilename() { return filename; }
        }).contentType(MediaType.APPLICATION_OCTET_STREAM);

        String response = webClientBuilder.build()
                .post()
                .uri(WHISPER_URL)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(60))
                .block();

        try {
            JsonNode root = objectMapper.readTree(response);
            if (root.path("ok").asBoolean()) {
                return root.path("text").asText();
            }
            throw new RuntimeException(root.path("error").asText("Whisper 오류"));
        } catch (Exception e) {
            throw new RuntimeException("Whisper 응답 파싱 실패: " + e.getMessage(), e);
        }
    }
}
