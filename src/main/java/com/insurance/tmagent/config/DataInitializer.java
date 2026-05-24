package com.insurance.tmagent.config;

import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.Script;
import com.insurance.tmagent.repository.CustomerRepository;
import com.insurance.tmagent.repository.ScriptRepository;
import com.insurance.tmagent.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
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
        String[][] base = {
                {"김철수", "010-1234-5678"},
                {"이영희", "010-2345-6789"},
                {"박민수", "010-3456-7890"},
                {"정수진", "010-4567-8901"},
                {"최동훈", "010-5678-9012"}
        };

        for (String[] row : base) {
            customerService.save(Customer.builder()
                    .name(row[0])
                    .phone(row[1])
                    .marketingAgreed(true)
                    .expirationDate(randomExpirationDate())
                    .partnerName("티맵")
                    .doNotCall(false)
                    .status(Customer.Status.ACTIVE)
                    .build());
        }
    }

    /** 2026-06-01 ~ 2026-06-30 사이의 LocalDate 를 랜덤 반환 */
    private LocalDate randomExpirationDate() {
        int day = ThreadLocalRandom.current().nextInt(1, 31); // 1~30
        return LocalDate.of(2026, 6, day);
    }

    private void initializeScripts() {
        scriptRepository.save(Script.builder()
                .category("오프닝")
                .title("한화손보 자동차 다이렉트보험 안내")
                .content("안녕하세요 고객님 저는 한화손보 TM 상담사 임병국입니다. 고객님께서 저희 한화손보 자동차 다이렉트보험 상품에 대한 소개를 티맵을 통해 해주셔서 연락 드렸습니다. 상담을 지금 바로 받으실 수 있으시면 키패드1번, 상담신청을 남겨놓고 전화를 기다리실거면 2번, 상담신청 진행을 하지 않으실거면 3번을 눌러주세요. 고객님 좋은하루 되세요 감사합니다.")
                .enabled(true).build());
    }
}