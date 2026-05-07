package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.AnalysisResult;
import com.insurance.tmagent.domain.RecordingFile;
import com.insurance.tmagent.domain.SttResult;
import com.insurance.tmagent.service.GeminiService;
import com.insurance.tmagent.service.RecordingFileService;
import com.insurance.tmagent.service.SttService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.Optional;

@Controller
@RequestMapping("/recordings")
@RequiredArgsConstructor
@Slf4j
public class RecordingController {

    private final RecordingFileService recordingFileService;
    private final SttService sttService;
    private final GeminiService geminiService;

    @PostMapping("/upload")
    public String upload(@RequestParam String customerId,
                        @RequestParam MultipartFile file,
                        RedirectAttributes redirectAttributes) {
        try {
            if (file.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "파일을 선택해주세요.");
                return "redirect:/customers/" + customerId;
            }

            RecordingFile recordingFile = recordingFileService.uploadFile(customerId, file);
            redirectAttributes.addFlashAttribute("success", "파일이 업로드되었습니다: " + recordingFile.getFileName());

        } catch (IOException e) {
            log.error("파일 업로드 실패", e);
            redirectAttributes.addFlashAttribute("error", "파일 업로드에 실패했습니다: " + e.getMessage());
        }

        return "redirect:/customers/" + customerId;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        RecordingFile recordingFile = recordingFileService.findById(id);
        Optional<SttResult> sttResult = sttService.findByRecordingFileId(id);
        Optional<AnalysisResult> analysisResult = Optional.empty();
        
        if (sttResult.isPresent()) {
            analysisResult = geminiService.findBySttResultId(sttResult.get().getId());
        }

        model.addAttribute("recordingFile", recordingFile);
        model.addAttribute("sttResult", sttResult.orElse(null));
        model.addAttribute("analysisResult", analysisResult.orElse(null));

        return "recording/detail";
    }

    @PostMapping("/{id}/convert")
    public String convert(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            SttResult sttResult = sttService.convertToText(id);
            redirectAttributes.addFlashAttribute("success", "STT 변환이 완료되었습니다.");
        } catch (Exception e) {
            log.error("STT 변환 실패", e);
            redirectAttributes.addFlashAttribute("error", "STT 변환에 실패했습니다: " + e.getMessage());
        }
        return "redirect:/recordings/" + id;
    }

    @PostMapping("/{id}/analyze")
    public String analyze(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            RecordingFile recordingFile = recordingFileService.findById(id);
            
            // STT 결과가 없으면 먼저 변환
            SttResult sttResult = sttService.findByRecordingFileId(id)
                    .orElseGet(() -> sttService.convertToText(id));
            
            // AI 분석 실행
            AnalysisResult analysisResult = geminiService.analyze(sttResult.getId());
            
            if (analysisResult.getErrorMessage() != null) {
                redirectAttributes.addFlashAttribute("error", "AI 분석 중 오류: " + analysisResult.getErrorMessage());
            } else {
                redirectAttributes.addFlashAttribute("success", "AI 분석이 완료되었습니다.");
            }
            
        } catch (Exception e) {
            log.error("AI 분석 실패", e);
            redirectAttributes.addFlashAttribute("error", "AI 분석에 실패했습니다: " + e.getMessage());
        }
        return "redirect:/recordings/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        RecordingFile recordingFile = recordingFileService.findById(id);
        String customerId = recordingFile.getCustomer().getId();
        
        recordingFileService.delete(id);
        redirectAttributes.addFlashAttribute("success", "녹취파일이 삭제되었습니다.");
        
        return "redirect:/customers/" + customerId;
    }
}
