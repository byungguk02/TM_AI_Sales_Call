package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Script;
import com.insurance.tmagent.service.ScriptService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/scripts")
@RequiredArgsConstructor
public class ScriptController {

    private final ScriptService scriptService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("scripts", scriptService.findAll());
        return "script/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("script", new Script());
        return "script/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("script", scriptService.findById(id));
        return "script/form";
    }

    @PostMapping
    public String create(@ModelAttribute Script script, RedirectAttributes ra) {
        scriptService.save(script);
        ra.addFlashAttribute("success", "스크립트가 저장되었습니다.");
        return "redirect:/scripts";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @ModelAttribute Script script, RedirectAttributes ra) {
        script.setId(id);
        scriptService.save(script);
        ra.addFlashAttribute("success", "스크립트가 수정되었습니다.");
        return "redirect:/scripts";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        scriptService.delete(id);
        ra.addFlashAttribute("success", "스크립트가 삭제되었습니다.");
        return "redirect:/scripts";
    }
}
