package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.Customer.InsuranceType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 고객 응답 시뮬레이터.
 * 보험구분·무드별 정적 텍스트 풀에서 랜덤 선택.
 * 무드 비율: 수락 35% / 콜백 35% / 거절 30%.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerSimulatorService {

    private static final List<String> CAR_ACCEPT = List.of(
            "네, 지금 통화 가능해요. 한번 들어볼게요.",
            "마침 자동차보험 알아보고 있었어요. 들어볼게요.",
            "오 좋네요. 설명 부탁드려요.",
            "보험료가 어떻게 되는지 들어볼게요.",
            "지금 바로 듣고 싶어요. 시작해 주세요."
    );

    private static final List<String> CAR_CALLBACK = List.of(
            "지금은 회의 중이라 좀 어려워요. 나중에 다시 연락 주세요.",
            "운전 중이라 좀 이따 받을게요.",
            "지금 통화가 어려워서요, 이따 다시 부탁드려요.",
            "이따 받을게요. 한 시간쯤 뒤에 전화 주세요.",
            "조금 있다가 다시 전화 주실 수 있을까요?"
    );

    private static final List<String> CAR_REJECT = List.of(
            "저는 이미 다른 데 가입했어요. 괜찮습니다.",
            "관심 없어요. 죄송합니다.",
            "괜찮습니다. 전화 안 주셔도 돼요.",
            "이제 전화 주지 마세요.",
            "자동차보험은 더 알아볼 생각 없어요."
    );

    private static final List<String> INS_ACCEPT = List.of(
            "네, 마침 장기보험 생각하고 있었어요. 들어볼게요.",
            "지금 들을 수 있어요. 설명해 주세요.",
            "좋네요. 한번 들어볼게요.",
            "마침 보험 정리 좀 해야겠다 싶었어요.",
            "보장 내용 자세히 듣고 싶어요."
    );

    private static final List<String> INS_CALLBACK = List.of(
            "지금은 바쁘니까 이따 다시 연락 주세요.",
            "가족이랑 상의해보고 받을게요. 나중에 부탁드려요.",
            "이따 다시 들을게요.",
            "지금 자리가 좀 그래서요. 잠시 후 전화 주세요.",
            "이번 주말에 다시 전화 주실 수 있을까요?"
    );

    private static final List<String> INS_REJECT = List.of(
            "보험은 이미 많아서 됐어요.",
            "관심 없습니다. 죄송해요.",
            "괜찮아요. 안 받을게요.",
            "장기보험은 부담스러워서요.",
            "더 이상 권유 전화 받기 싫어요."
    );

    public String simulate(InsuranceType type, String agentUtterance) {
        int r = ThreadLocalRandom.current().nextInt(100);
        Mood mood = (r < 35) ? Mood.ACCEPT : (r < 70 ? Mood.CALLBACK : Mood.REJECT);
        List<String> pool = pickPool(type, mood);
        String reply = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        log.info("[CustomerSimulator] type={}, mood={}, reply={}", type, mood, reply);
        return reply;
    }

    private List<String> pickPool(InsuranceType type, Mood mood) {
        boolean ins = (type == InsuranceType.INS);
        switch (mood) {
            case ACCEPT:   return ins ? INS_ACCEPT   : CAR_ACCEPT;
            case CALLBACK: return ins ? INS_CALLBACK : CAR_CALLBACK;
            case REJECT:   return ins ? INS_REJECT   : CAR_REJECT;
            default:       return ins ? INS_ACCEPT   : CAR_ACCEPT;
        }
    }

    private enum Mood { ACCEPT, CALLBACK, REJECT }
}
