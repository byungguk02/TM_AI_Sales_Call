package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.AnalysisResult;
import com.insurance.tmagent.domain.ConsultationHistory;
import com.insurance.tmagent.service.ConsultationHistoryService;
import com.insurance.tmagent.service.GeminiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final GeminiService geminiService;
    private final ConsultationHistoryService consultationHistoryService;

    @GetMapping("/")
    public String home(Model model) {
        List<AnalysisResult> callbackList = geminiService.findCallbackRequired();
        List<ConsultationHistory> consultationResults = consultationHistoryService.findAll();
        model.addAttribute("callbackList", callbackList);
        model.addAttribute("consultationResults", consultationResults);
        return "index";
    }
}
