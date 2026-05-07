package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

    private static final String ID_PREFIX = "T";
    private static final int ID_NUMBER_LENGTH = 7;

    private final CustomerRepository customerRepository;

    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    public Customer findById(String id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("고객을 찾을 수 없습니다. ID: " + id));
    }

    public List<Customer> searchByName(String name) {
        return customerRepository.findByNameContaining(name);
    }

    @Transactional
    public Customer save(Customer customer) {
        if (customer.getId() == null || customer.getId().isBlank()) {
            // 신규 등록 - 핸드폰 중복 검사
            if (customer.getPhone() != null && customerRepository.existsByPhone(customer.getPhone())) {
                throw new IllegalStateException("이미 등록된 핸드폰번호입니다: " + customer.getPhone());
            }
            customer.setId(generateNextId());
        } else {
            // 수정 - 다른 고객이 같은 번호 쓰는지 확인
            customerRepository.findByPhone(customer.getPhone()).stream()
                    .filter(c -> !c.getId().equals(customer.getId()))
                    .findAny()
                    .ifPresent(c -> {
                        throw new IllegalStateException("이미 등록된 핸드폰번호입니다: " + customer.getPhone());
                    });
        }
        return customerRepository.save(customer);
    }

    @Transactional
    public void delete(String id) {
        customerRepository.deleteById(id);
    }

    /** T0000001 형식의 다음 ID를 생성 */
    public String generateNextId() {
        String maxId = customerRepository.findMaxId().orElse(null);
        long next = 1L;
        if (maxId != null && maxId.startsWith(ID_PREFIX)) {
            try {
                next = Long.parseLong(maxId.substring(ID_PREFIX.length())) + 1;
            } catch (NumberFormatException ignored) {
                // 비정상 ID는 1부터 다시 시작
            }
        }
        return ID_PREFIX + String.format("%0" + ID_NUMBER_LENGTH + "d", next);
    }
}