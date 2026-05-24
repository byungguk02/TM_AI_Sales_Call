// 브라우저로 통화 한 건 진행 시나리오
//   1) /customers/T0000001 접속
//   2) 통화 버튼 클릭 → startCall
//   3) 키패드 5번 (STT 시도 + Call 결과 변경 안 됨)
//   4) 키패드 1번 (callResult=ACCEPT + 모달 자동 닫힘 → endCall)
//   5) 약간 대기 후 종료 (API 비동기 안정화)
const { chromium } = require('playwright');

(async () => {
  const browser = await chromium.launch({ headless: true });
  const ctx = await browser.newContext();
  const page = await ctx.newPage();

  const apiLog = [];
  page.on('request', req => {
    const u = req.url();
    if (u.includes('/api/calls') || u.includes('/api/customers') || u.includes('/api/stt')) {
      apiLog.push(`→ ${req.method()} ${u}`);
    }
  });
  page.on('response', async res => {
    const u = res.url();
    if (u.includes('/api/calls') || u.includes('/api/stt')) {
      apiLog.push(`← ${res.status()} ${u}`);
    }
  });
  page.on('console', msg => {
    const t = msg.text();
    if (/callId|startCall|endCall|키패드|발화|분석/.test(t)) {
      console.log('  [browser]', t);
    }
  });

  console.log('[1] 페이지 접속');
  await page.goto('http://localhost:8080/customers/T0000001', { waitUntil: 'networkidle' });

  console.log('[2] 통화 버튼 클릭');
  await page.click('button:has-text("통화")');

  // 모달이 뜨고 startCall API 응답 받을 시간
  await page.waitForTimeout(2000);

  console.log('[3] 키패드 5번 (고객 발화 STT)');
  await page.click('.keypad-btn[data-key="5"]');

  // STT + AI 분석 충분히 기다림 (utterance/analysis 저장까지)
  console.log('[3.5] STT/AI 응답 대기 (최대 30s)');
  for (let i = 0; i < 30; i++) {
    await page.waitForTimeout(1000);
    const done = apiLog.some(l => l.includes('/analysis'));
    if (done) { console.log('  → analysis 저장 감지'); break; }
  }

  console.log('[4] 키패드 1번 (즉시상담 수락 → 통화 종료 트리거)');
  await page.click('.keypad-btn[data-key="1"]');
  await page.waitForTimeout(2500);  // 모달 자동 닫힘 + endCall

  console.log('[5] 추가 대기 (모든 비동기 저장 완료)');
  await page.waitForTimeout(1500);

  console.log('\n=== API 호출 로그 ===');
  apiLog.forEach(l => console.log('  ', l));

  await browser.close();
})().catch(e => {
  console.error(e);
  process.exit(1);
});
