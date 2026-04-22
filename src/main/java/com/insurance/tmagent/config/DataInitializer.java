package com.insurance.tmagent.config;

import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.Script;
import com.insurance.tmagent.repository.CustomerRepository;
import com.insurance.tmagent.repository.ScriptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final ScriptRepository scriptRepository;

    @Override
    public void run(String... args) throws Exception {
        if (customerRepository.count() == 0) {
            initializeCustomers();
            log.info("테스트 고객 데이터 초기화 완료");
        }
        if (scriptRepository.count() == 0) {
            initializeScripts();
            log.info("샘플 스크립트 데이터 초기화 완료");
        }
    }

    private void initializeCustomers() {
        Customer customer1 = Customer.builder()
                .name("김철수")
                .phone("010-1234-5678")
                .email("kim@example.com")
                .age(35)
                .gender("M")
                .address("서울시 강남구 테헤란로 123")
                .insuranceType("자동차보험")
                .memo("기존 고객, 만기 갱신 대상")
                .build();

        Customer customer2 = Customer.builder()
                .name("이영희")
                .phone("010-2345-6789")
                .email("lee@example.com")
                .age(42)
                .gender("F")
                .address("서울시 서초구 반포대로 456")
                .insuranceType("자동차보험")
                .memo("VIP 고객")
                .build();

        Customer customer3 = Customer.builder()
                .name("박민수")
                .phone("010-3456-7890")
                .email("park@example.com")
                .age(28)
                .gender("M")
                .address("경기도 성남시 분당구 판교로 789")
                .insuranceType("자동차보험")
                .memo("신규 가입 문의")
                .build();

        Customer customer4 = Customer.builder()
                .name("정수진")
                .phone("010-4567-8901")
                .email("jung@example.com")
                .age(55)
                .gender("F")
                .address("인천시 연수구 송도동 101")
                .insuranceType("자동차보험")
                .memo("보험료 문의 이력 있음")
                .build();

        Customer customer5 = Customer.builder()
                .name("최동훈")
                .phone("010-5678-9012")
                .email("choi@example.com")
                .age(31)
                .gender("M")
                .address("부산시 해운대구 마린시티 202")
                .insuranceType("자동차보험")
                .memo("타사 보험 가입 중")
                .build();

        customerRepository.save(customer1);
        customerRepository.save(customer2);
        customerRepository.save(customer3);
        customerRepository.save(customer4);
        customerRepository.save(customer5);
    }

    private void initializeScripts() {
        scriptRepository.save(Script.builder()
                .category("인사말")
                .title("기본 오프닝 인사")
                .content("안녕하세요 {고객명}님, OO손해보험 TM상담사 김영업입니다. 바쁘신 중에 전화 받아주셔서 감사합니다. 통화 괜찮으신가요?")
                .enabled(true).build());

        scriptRepository.save(Script.builder()
                .category("상품안내")
                .title("자동차보험 갱신 안내")
                .content("{고객명}님, 현재 가입하고 계신 자동차보험 만기가 다가오고 있어 연락드렸습니다. 이번 갱신 시 동일 보장으로 보험료를 더 절감하실 수 있는 상품을 안내드리고자 합니다.")
                .enabled(true).build());

        scriptRepository.save(Script.builder()
                .category("혜택설명")
                .title("무사고 할인 혜택")
                .content("{고객명}님께서는 최근 3년간 무사고 운전을 하셨기 때문에 최대 20% 할인 혜택을 적용받으실 수 있습니다. 추가로 자녀 할인과 블랙박스 할인도 중복 적용이 가능합니다.")
                .enabled(true).build());

        scriptRepository.save(Script.builder()
                .category("이의응대")
                .title("보험료 부담 이의 응대")
                .content("네 고객님, 보험료에 부담을 느끼시는 부분 충분히 이해합니다. 보장은 그대로 유지하면서 자기부담금을 조정하거나 특약을 조정하면 월 납입료를 낮출 수 있는 방법이 있습니다. 간단히 비교해서 말씀드려도 될까요?")
                .enabled(true).build());

        scriptRepository.save(Script.builder()
                .category("마무리")
                .title("상담 마무리 및 약속")
                .content("오늘 상담 내용을 문자와 이메일로 정리해서 보내드리겠습니다. 검토하신 후 추가 문의사항 있으시면 언제든 편하게 연락 주세요. {고객명}님, 오늘 소중한 시간 내어주셔서 다시 한번 감사드립니다. 좋은 하루 되십시오.")
                .enabled(true).build());
    }
}
