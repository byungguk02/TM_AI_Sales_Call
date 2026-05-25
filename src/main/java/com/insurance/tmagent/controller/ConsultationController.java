package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.AnalysisResult;
import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.repository.AnalysisResultRepository;
import com.insurance.tmagent.service.CallService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 상담이력 페이지 - 모든 통화/상담 결과 조회
 */
@Controller
@RequestMapping("/consultations")
@RequiredArgsConstructor
public class ConsultationController {

    private final AnalysisResultRepository analysisResultRepository;
    private final CallService callService;

    @GetMapping
    public String list(Model model) {
        List<AnalysisResult> callbackList = analysisResultRepository.findCallbackRequiredOrderByPriority();
        List<Call> consultationResults = callService.findAll();
        model.addAttribute("callbackList", callbackList);
        model.addAttribute("consultationResults", consultationResults);
        return "consultations/list";
    }
}
