package com.insurance.tmagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.tmagent.config.NaverCsrProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

/**
 * 네이버 클라우드 CLOVA Speech Recognition (CSR) API 서비스
 * 음성 파일을 텍스트로 변환합니다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NaverCsrService {

    private final NaverCsrProperties csrProperties;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * 클래스패스의 음성 파일을 텍스트로 변환
     * 
     * @param resourcePath 클래스패스 내 음성 파일 경로 (예: "static/audio/response.wav")
     * @return 변환된 텍스트
     */
    public String convertSpeechToText(String resourcePath) {
        log.info("네이버 CSR API 호출 시작 - 파일: {}", resourcePath);
        
        try {
            // 클래스패스에서 파일 읽기
            Resource resource = new ClassPathResource(resourcePath);
            byte[] audioData;
            
            try (InputStream is = resource.getInputStream()) {
                audioData = is.readAllBytes();
            }
            
            log.info("오디오 파일 로드 완료 - 크기: {} bytes", audioData.length);
            
            // 네이버 CSR API 호출
            return callNaverCsrApi(audioData);
            
        } catch (IOException e) {
            log.error("음성 파일 읽기 실패: {}", resourcePath, e);
            throw new RuntimeException("음성 파일을 읽을 수 없습니다: " + resourcePath, e);
        }
    }

    /**
     * 바이트 배열 음성 데이터를 텍스트로 변환
     * 
     * @param audioData 음성 파일 바이트 배열
     * @return 변환된 텍스트
     */
    public String convertSpeechToText(byte[] audioData) {
        log.info("네이버 CSR API 호출 시작 - 데이터 크기: {} bytes", audioData.length);
        return callNaverCsrApi(audioData);
    }

    /**
     * 네이버 CSR REST API 호출
     */
    private String callNaverCsrApi(byte[] audioData) {
        try {
            log.info("CSR API 호출 - URL: {}, ClientId: {}, AccessKey: {}", 
                    csrProperties.getCsr().getUrl(), 
                    csrProperties.getCsr().getClientId(),
                    csrProperties.getAccessKey());
            
            WebClient webClient = webClientBuilder.build();

            String response = webClient.post()
                    .uri(csrProperties.getCsr().getUrl())
                    .header("X-NCP-APIGW-API-KEY-ID", csrProperties.getCsr().getClientId())
                    .header("X-NCP-APIGW-API-KEY", csrProperties.getCsr().getClientSecret())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .bodyValue(audioData)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                            clientResponse -> clientResponse.bodyToMono(String.class)
                                    .flatMap(errorBody -> {
                                        log.error("네이버 CSR API 오류 응답: {}", errorBody);
                                        return Mono.error(new RuntimeException("CSR API 오류: " + errorBody));
                                    }))
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();

            log.info("네이버 CSR API 응답: {}", response);
            
            // 응답 파싱
            return parseResponse(response);
            
        } catch (Exception e) {
            log.error("네이버 CSR API 호출 실패", e);
            throw new RuntimeException("음성 인식 실패: " + e.getMessage(), e);
        }
    }

    /**
     * API 응답 파싱
     * 응답 형식: {"text":"인식된 텍스트"}
     */
    private String parseResponse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            
            // 텍스트 추출
            if (root.has("text")) {
                String text = root.get("text").asText();
                log.info("음성 인식 결과: {}", text);
                return text;
            }
            
            // 에러 응답 처리
            if (root.has("error")) {
                String errorMsg = root.get("error").asText();
                log.error("CSR API 에러: {}", errorMsg);
                throw new RuntimeException("음성 인식 오류: " + errorMsg);
            }
            
            log.warn("예상치 못한 응답 형식: {}", response);
            return response;
            
        } catch (Exception e) {
            log.error("응답 파싱 실패: {}", response, e);
            throw new RuntimeException("응답 파싱 실패", e);
        }
    }
}
