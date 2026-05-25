# TM AI Agent Sales 선콜 음성봇

## 개요
자동차/장기보험 텔레마케팅 운영의 효율성 제고 및 상담 전환율 개선을 위해 AI 기반 선콜 상담신청 시스템 도입을 추진한다.

시스템이 자동으로 고객에게 전화를 발신하고, AI Agent가 TTS/STT 기술을 활용하여 상담을 진행하며, 상담 이력을 저장하고, 상담 신청 고객 정보를 실시간으로 TM 채널로 전송하여 영업으로 연결한다.

### 주요 컴포넌트
- **TM DB** — 선콜 대상 캠페인 정보, 상담 내용 및 상담 여부 저장
- **어플리케이션 (Auto Dialer)** — TM DB에서 선콜 대상을 불러 자동 발신, 연결 상태 관리, TTS/STT/AI Agent 간 데이터 전송, 상담 결과를 TM DB로 전송
- **TTS 서비스** — 선콜 스크립트 텍스트 및 AI Agent의 응답 텍스트를 음성으로 변환하여 고객에게 전달
- **STT 서비스** — 고객의 음성 발화를 텍스트로 변환하여 AI Agent에게 전달
- **AI Agent (LLM)** — STT로 변환된 고객 발화를 분석하고 응답 생성

## 시스템 아키텍처 & 주요 프로세스

### 컴포넌트 구성

```
                ┌──────────────────────────────────────────────────────────────┐
                │                    어플리케이션 (서버)                          │
                │                                                              │
                │   ┌──────────┐      ┌─────────────────────┐                  │
   ┌─────────┐  │   │ 스케쥴러  │      │ 룰 기반 스크립트     │                  │
   │  TM DB  │◄─┼──►│          │      │     셋팅 엔진        │                  │     ┌──────┐
   │         │  │   └──────────┘      └─────────────────────┘                  │◄───►│ 고객 │
   └─────────┘  │                                                              │     └──────┘
                │   ┌───────┐          ┌──────────────────────────────────┐    │       (음성)
                │   │  STT  │── 텍스트 ►│ AI Agent (LLM, 2가지 역할)        │   │
                │   └───────┘          │  ① 상담사 발화문 생성              │   │
                │                      │     (고객 발화에 대한 응답 텍스트)  │   │
                │   ┌───────┐          │  ② 응답 의도 분류                 │   │
                │   │  TTS  │◄─ 텍스트 │     (동의/콜백/거절/계속)          │   │
                │   └───────┘          └──────────────────────────────────┘    │
                │                                                              │
                └──────────────────────────────────────────────────────────────┘
```

> **AI Agent는 동일한 LLM을 두 가지 용도로 호출한다.**
> ① **상담사 발화문 생성**: 고객 발화 텍스트를 받아 상담사 페르소나로 응답 텍스트를 생성 (TTS 입력으로 사용)
> ② **응답 의도 분류**: 동일한 고객 발화 텍스트를 `ACCEPT / CALLBACK / REJECT / CONTINUE` 4-라벨로 분류 (통화 종료/지속 판정)

### 자동 상담 흐름

1. **고객 정보 조회** — 어플리케이션이 TM DB에서 선콜 대상 고객 정보를 불러온다.
2. **스케쥴 발신** — 어플리케이션의 스케쥴러가 설정된 시간에 자동으로 고객에게 전화를 발신한다.
3. **스크립트 자동 셋팅** — 고객별 속성(보험구분 자동차/장기, 제휴처 등)에 따라 룰 엔진이 안내 스크립트를 자동으로 선택·셋팅한다.
4. **TTS 발화** — 셋팅된 스크립트가 TTS를 통해 음성으로 변환되어 고객에게 전달된다.
5. **STT 변환** — 고객이 응답한 음성을 STT가 텍스트로 변환한다.
6. **AI Agent ② 응답 의도 분류** — 변환된 텍스트를 LLM이 4-라벨로 분류한다.
   - 종결(`ACCEPT` / `CALLBACK` / `REJECT`) → 8번 단계로 이동
   - 계속(`CONTINUE`) → 7번 단계로 이동
7. **AI Agent ① 상담사 발화문 생성 + 응답 발화** — LLM이 상담사 페르소나로 응답 텍스트를 생성하고, TTS가 이를 음성으로 변환하여 고객에게 전달한다.
   *(5~7 반복: 상담이 종료될 때까지 STT → 분류 → 발화문 생성 → TTS 사이클 지속)*
8. **상담이력 저장 + 통화 종료** — 고객의 **키패드 입력**(1=동의 / 2=콜백 / 3=거절) 또는 **AI Agent ②의 의도 분류 결과**에 따라 결과별 클로징 멘트가 발화되고, 통화 결과 + 전체 대화 내역이 TM DB의 상담이력에 저장된다.

## 기술 스택

| 영역 | 사용 기술 |
|---|---|
| 언어 | Java 17 |
| 프레임워크 | Spring Boot 3.2.4 |
| 영속성 | Spring Data JPA + H2 (in-memory) |
| 화면 | Thymeleaf + Bootstrap 5 |
| **AI Agent (LLM)** | **로컬: Ollama (`qwen2.5:7b`)** / **운영: Google Gemini (`gemini-2.5-flash`)** |
| STT | OpenAI Whisper (`small` 모델, Python Flask 로컬 서버, port 8765) |
| TTS | macOS `say` 명령 (남=Minsu, 여=Yuna) + 브라우저 Web Speech API 폴백 |
| 스케줄링 | Spring Boot 스케쥴링 |

`application-local.yml` 의 `ai.provider` 값으로 Ollama / Gemini 전환한다.

## 주요 기능
- 👥 **고객 관리** — 보험구분(자동차/장기), 제휴처, 통화예정일 포함 CRUD
- 📞 **통화 워크스페이스** — 오프닝 스크립트 발화 → 키패드(1·2·3·5) 입력 흐름
- 🤖 **AI 상담사 인터랙티브 대화 (5번 흐름)** — 고객 텍스트 입력 → Minsu TTS → AI 상담사 응답 → Yuna TTS
- 🧠 **고객 의도 자동 분류** — 고객 발화를 `ACCEPT / CALLBACK / REJECT / CONTINUE` 4-라벨로 분류
- 🔀 **자동 종료 + 핸드오프**
  - ACCEPT/CALLBACK/REJECT → 결과별 클로징 멘트 발화 → 자동 종료 + 결과 DB 저장 + 모달 자동 닫힘
  - CONTINUE → "상담사 연결" 안내 멘트로 유도 → 고객 동의 시 ACCEPT 처리
- 📊 **상담 이력** — 통화별 결과(동의/콜백/거절/종료) + 키패드 로그 + 발화 로그 누적

## 실행 방법

### 사전 준비 (최초 1회)
```bash
# Ollama 설치 (https://ollama.com)
ollama pull qwen2.5:7b

# Whisper 설치
pip3 install openai-whisper flask
```

### 외부 서비스 기동
```bash
open -a Ollama                  # Ollama (port 11434)
python3 whisper_server.py       # Whisper STT (port 8765)
```

### Spring Boot 기동
```bash
JAVA_HOME=$(/usr/libexec/java_home) \
  ./mvnw spring-boot:run \
  -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

### 접속
- 홈(오늘의 통화 대상): http://localhost:8080
- 고객 관리: http://localhost:8080/customers
- 상담 이력: http://localhost:8080/consultations
- 스크립트 관리: http://localhost:8080/scripts
- AI 테스트: http://localhost:8080/ai-test
- H2 콘솔: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:tmagentdb`)

## 보안 주의
- `application-local.yml`, `.env` 등 민감 정보 파일은 `.gitignore`로 제외됨
- 실제 API 키를 `application.yml`에 직접 커밋하지 말 것

---

## 스쿼드원
- 임병국
- 이수예
- 송혜경
