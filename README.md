# TM AI Agent

보험 TM(텔레마케팅) 상담을 돕는 AI 기반 웹 애플리케이션입니다.

## 주요 기능
- 👥 **고객 관리**: 고객 정보 CRUD
- 🎙 **녹취 파일 관리**: 업로드, STT 변환, AI 분석 결과 저장
- 🤖 **Gemini AI 분석**: 상담 의사, 감정, 키워드, 콜백 우선순위 자동 추출
- 💬 **스크립트 관리**: 상담 대사(스크립트) 등록/수정
- 🔊 **스크립트 발화**: 고객 상세 화면에서 브라우저 TTS로 즉시 읽어주기
- 🧪 **AI 테스트 페이지**: Gemini와 자유 채팅 가능 (`/ai-test`)

## 기술 스택
- Java 17, Spring Boot 3.2.4
- Spring Data JPA, H2 (in-memory)
- Thymeleaf + Bootstrap 5
- Google Gemini API (`gemini-2.5-flash-lite`)
- Web Speech API (브라우저 내장 TTS)

## 실행 방법

### 1. Gemini API 키 설정 (택1)

**A. 환경변수 사용 (권장)**
```bash
export GEMINI_API_KEY=발급받은_API_키
./mvnw spring-boot:run
```

**B. 로컬 프로필 파일 사용**
`src/main/resources/application-local.yml` 작성 후:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### 2. 접속
- 홈: http://localhost:8080
- 고객 관리: http://localhost:8080/customers
- 스크립트 관리: http://localhost:8080/scripts
- AI 테스트: http://localhost:8080/ai-test
- H2 콘솔: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:tmagentdb`)

## 프로젝트 구조
```
src/main/java/com/insurance/tmagent/
├── config/          # WebConfig, DataInitializer
├── controller/      # 화면 + REST 컨트롤러
├── domain/          # JPA 엔티티 (Customer, Script, RecordingFile, SttResult, AnalysisResult)
├── dto/
├── repository/
└── service/         # CustomerService, ScriptService, GeminiService, SttService 등
src/main/resources/
├── application.yml
├── application-local.yml  # (Git 제외, 로컬 전용)
└── templates/             # Thymeleaf 뷰
```

## 보안 주의
- `application-local.yml`, `.env` 등 민감 정보 파일은 `.gitignore`로 제외됨
- 실제 API 키를 `application.yml`에 직접 커밋하지 마세요
