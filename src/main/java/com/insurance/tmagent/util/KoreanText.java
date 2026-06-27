package com.insurance.tmagent.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 한글 조사 자동 처리 유틸.
 *
 * <p>스크립트에 {@code {받침형/비받침형}} 마커를 넣어두면, 바로 앞 글자의 받침(종성)
 * 유무에 따라 알맞은 조사를 골라 치환합니다.
 *
 * <pre>
 *   "티맵{을/를} 이용"   -> "티맵을 이용"   (맵: ㅂ받침 O)
 *   "카카오{을/를} 이용" -> "카카오를 이용" (오: 받침 X)
 *   "서울{으로/로}"      -> "서울로"        (울: ㄹ받침 → 로)
 *   "부산{으로/로}"      -> "부산으로"      (산: ㄴ받침 → 으로)
 * </pre>
 *
 * 변수 치환({name}, {partnerName} 등)을 모두 끝낸 뒤 마지막에 호출해야
 * 앞 글자가 실제 값으로 채워진 상태에서 조사가 결정됩니다.
 */
public final class KoreanText {

    private KoreanText() {}

    /** {받침형/비받침형} 패턴. 예: {을/를}, {이/가}, {으로/로} */
    private static final Pattern PARTICLE = Pattern.compile("\\{([가-힣]+)/([가-힣]+)\\}");

    private static final int HANGUL_BASE = 0xAC00;
    private static final int HANGUL_LAST = 0xD7A3;
    private static final int JONG_COUNT = 28;
    private static final int JONG_RIEUL = 8; // 종성 ㄹ

    /** 한글 음절의 받침(종성) 유무. 한글 음절이 아니면 false. */
    public static boolean hasJongseong(char c) {
        if (c < HANGUL_BASE || c > HANGUL_LAST) return false;
        return ((c - HANGUL_BASE) % JONG_COUNT) != 0;
    }

    /** ㄹ 받침을 받침 없는 것으로 간주(으로/로 용). */
    private static boolean hasJongseongExceptRieul(char c) {
        if (c < HANGUL_BASE || c > HANGUL_LAST) return false;
        int jong = (c - HANGUL_BASE) % JONG_COUNT;
        return jong != 0 && jong != JONG_RIEUL;
    }

    /**
     * 텍스트 내 {받침형/비받침형} 마커를 앞 글자에 맞게 치환한다.
     * 마커 바로 앞 글자가 한글이 아니면(영문/숫자 등) 비받침형을 사용한다.
     */
    public static String applyParticles(String text) {
        if (text == null) return null;
        Matcher m = PARTICLE.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String withJong = m.group(1);    // 받침형 (을, 이, 은, 과, 으로 ...)
            String withoutJong = m.group(2); // 비받침형 (를, 가, 는, 와, 로 ...)
            int idx = m.start();
            char prev = idx > 0 ? text.charAt(idx - 1) : ' ';
            boolean useJong = "으로".equals(withJong)
                    ? hasJongseongExceptRieul(prev)
                    : hasJongseong(prev);
            m.appendReplacement(sb, Matcher.quoteReplacement(useJong ? withJong : withoutJong));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
