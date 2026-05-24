package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.AnalysisResult;
import com.insurance.tmagent.domain.Call;
import com.insurance.tmagent.repository.AnalysisResultRepository;
import com.insurance.tmagent.service.CallService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final AnalysisResultRepository analysisResultRepository;
    private final CallService callService;

    @GetMapping("/")
    public String home(Model model) {
        List<AnalysisResult> callbackList = analysisResultRepository.findCallbackRequiredOrderByPriority();
        List<Call> consultationResults = callService.findAll();
        model.addAttribute("callbackList", callbackList);
        model.addAttribute("consultationResults", consultationResults);
        return "index";
    }
}
