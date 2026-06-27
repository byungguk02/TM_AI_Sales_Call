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
import java.time.format.DateTimeFormatter;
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
        // name, phone, partnerName, insuranceType
        Object[][] base = {
                {"김철수", "010-1234-5678", "티맵",   Customer.InsuranceType.CAR},
                {"이영희", "010-2345-6789", "티맵",   Customer.InsuranceType.INS},
                {"박민수", "010-3456-7890", "카카오",  Customer.InsuranceType.CAR},
                {"정수진", "010-4567-8901", "네이버",  Customer.InsuranceType.INS},
                {"최동훈", "010-5678-9012", "카카오",  Customer.InsuranceType.CAR},
        };

        // 앱 시작 시점의 오늘 날짜를 YYYYMMDD 로 사용
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        log.info("초기 고객 데이터 통화예정일자: {}", today);

        for (Object[] row : base) {
            customerService.save(Customer.builder()
                    .name((String) row[0])
                    .phone((String) row[1])
                    .marketingAgreed(true)
                    .expirationDate(randomExpirationDate())
                    .partnerName((String) row[2])
                    .insuranceType((Customer.InsuranceType) row[3])
                    .scheduledCallDate(today)
                    .doNotCall(false)
                    .status(Customer.Status.ACTIVE)
                    .build());
        }
    }

    /** 2026-07-21 ~ 2026-08-20 사이의 LocalDate 를 랜덤 반환 (종기일은 7/20 이후) */
    private LocalDate randomExpirationDate() {
        // 2026-07-21 기준 0~30일 후 → 7/21 ~ 8/20
        return LocalDate.of(2026, 7, 21).plusDays(ThreadLocalRandom.current().nextInt(0, 31));
    }

    private void initializeScripts() {
        scriptRepository.save(Script.builder()
                .category("오프닝")
                .insuranceType(Customer.InsuranceType.CAR)
                .title("자동차보험 오프닝 스크립트")
                .content("안녕하세요, 한화손보 TM센터입니다. {name} 고객님 맞으시죠? {partnerName}{을/를} 이용하시는 고객님들께 혜택사항을 안내드리고자 연락드렸습니다. 지금 바로 상담이 가능하시면 숫자 1번을, 나중에 다시 전화를 받기 원하시면 2번을, 상담을 원치 않으시면 3번을 눌러주세요. 5번을 누르시면 AI 상담사와 상담을 진행합니다.")
                .enabled(true).build());

        scriptRepository.save(Script.builder()
                .category("오프닝")
                .insuranceType(Customer.InsuranceType.INS)
                .title("장기보험 오프닝 스크립트")
                .content("안녕하세요 고객님. 저는 한화손해보험 장기TM 다이렉트 상담사 김한화입니다. 최근 {partnerName}{을/를} 통해 저희 장기보험 상담을 신청해 주셔서 연락드렸습니다. {name} 고객님 맞으시죠? 지금 바로 상담이 가능하시면 숫자 1번을, 나중에 다시 전화를 받기 원하시면 2번을, 상담을 원치 않으시면 3번을 눌러주세요. 5번을 누르시면 AI 상담사와 상담을 진행합니다.")
                .enabled(true).build());
    }
}