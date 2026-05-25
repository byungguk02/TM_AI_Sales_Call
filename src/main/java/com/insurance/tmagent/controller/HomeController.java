package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.Customer.InsuranceType;
import com.insurance.tmagent.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 메인 화면 - 오늘의 통화 대상 고객 리스트 (보험구분별)
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CustomerRepository customerRepository;

    @GetMapping("/")
    public String home(Model model) {
        String today = LocalDate.now().format(YYYYMMDD);
        List<Customer> all = customerRepository.findAll();

        List<Customer> carCustomers = all.stream()
                .filter(c -> c.getInsuranceType() == InsuranceType.CAR)
                .filter(c -> Boolean.FALSE.equals(c.getDoNotCall()))
                .filter(c -> today.equals(c.getScheduledCallDate()))
                .collect(Collectors.toList());

        List<Customer> insCustomers = all.stream()
                .filter(c -> c.getInsuranceType() == InsuranceType.INS)
                .filter(c -> Boolean.FALSE.equals(c.getDoNotCall()))
                .filter(c -> today.equals(c.getScheduledCallDate()))
                .collect(Collectors.toList());

        model.addAttribute("carCustomers", carCustomers);
        model.addAttribute("insCustomers", insCustomers);
        model.addAttribute("totalCount", carCustomers.size() + insCustomers.size());
        model.addAttribute("today", today);
        return "index";
    }
}
