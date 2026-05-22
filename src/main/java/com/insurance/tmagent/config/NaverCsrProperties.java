package com.insurance.tmagent.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 네이버 클라우드 CLOVA Speech Recognition (CSR) API 설정
 */
@Configuration
@ConfigurationProperties(prefix = "naver.cloud")
@Getter
@Setter
public class NaverCsrProperties {
    
    /**
     * NCP IAM Access Key (계정 인증용)
     */
    private String accessKey;
    
    /**
     * NCP IAM Secret Key (계정 인증용)
     */
    private String secretKey;
    
    /**
     * CSR API 설정
     */
    private Csr csr = new Csr();
    
    @Getter
    @Setter
    public static class Csr {
        /**
         * 네이버 클라우드 API 클라이언트 ID
         */
        private String clientId;
        
        /**
         * 네이버 클라우드 API 클라이언트 시크릿
         */
        private String clientSecret;
        
        /**
         * CSR API URL
         */
        private String url = "https://naveropenapi.apigw.ntruss.com/recog/v1/stt?lang=Kor";
    }
}
