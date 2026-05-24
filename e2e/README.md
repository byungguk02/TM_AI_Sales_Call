# E2E 테스트 (Playwright)

브라우저로 통화 흐름을 자동 실행해 백엔드 저장이 정상인지 검증한다.

## 사전 준비

1. Spring Boot 앱이 `localhost:8080` 에서 실행 중이어야 한다 (`local` 프로파일).
2. 5번 키 STT 시나리오까지 검증하려면 Whisper 서버(`whisper_server.py`, port 8765) 도 같이 실행.
3. 4번 키 AI 채팅 시나리오까지 검증하려면 Ollama 서버(port 11434) 도 같이 실행.

## 첫 셋업

```bash
cd e2e
npm install              # playwright 패키지
npm run install:browser  # 헤드리스 Chromium (약 92MB, 한 번만)
```

## 실행

```bash
cd e2e
npm run test:call
```

> macOS 의 기본 Playwright 캐시 경로(`~/Library/Caches/ms-playwright`) 를 그대로 사용한다.
> 다른 위치에 두려면 `PLAYWRIGHT_BROWSERS_PATH` 환경변수를 지정한다.

## 시나리오

- `call-flow.test.js` — 고객 상세 페이지 진입 → 통화 시작 → 키패드 5(고객 발화 STT) → 키패드 1(상담 수락) → 종료.
  API 호출 로그를 콘솔에 출력한다.

## 검증 방법

스크립트 실행 후 다음 API 로 DB 상태 확인:

```bash
curl -s http://localhost:8080/api/calls/<callId> | python3 -m json.tool
```
