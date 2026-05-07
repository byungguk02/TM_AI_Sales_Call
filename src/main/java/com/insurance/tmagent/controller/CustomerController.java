package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.ConsultationHistory;
import com.insurance.tmagent.domain.Customer;
import com.insurance.tmagent.domain.RecordingFile;
import com.insurance.tmagent.service.ConsultationHistoryService;
import com.insurance.tmagent.service.CustomerService;
import com.insurance.tmagent.service.RecordingFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final RecordingFileService recordingFileService;
    private final ConsultationHistoryService consultationHistoryService;

    @GetMapping
    public String list(Model model) {
        List<Customer> customers = customerService.findAll();
        model.addAttribute("customers", customers);
        return "customer/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable String id, Model model) {
        Customer customer = customerService.findById(id);
        List<RecordingFile> recordingFiles = recordingFileService.findByCustomerId(id);
        List<ConsultationHistory> consultationHistories = consultationHistoryService.findByCustomerId(id);

        model.addAttribute("customer", customer);
        model.addAttribute("recordingFiles", recordingFiles);
        model.addAttribute("consultationHistories", consultationHistories);
        return "customer/detail";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("customer", new Customer());
        return "customer/form";
    }

    @PostMapping
    public String create(@ModelAttribute Customer customer, RedirectAttributes ra) {
        try {
            customerService.save(customer);
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/customers/new";
        }
        return "redirect:/customers";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        Customer customer = customerService.findById(id);
        model.addAttribute("customer", customer);
        return "customer/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable String id, @ModelAttribute Customer customer, RedirectAttributes ra) {
        customer.setId(id);
        try {
            customerService.save(customer);
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/customers/" + id + "/edit";
        }
        return "redirect:/customers/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String id) {
        customerService.delete(id);
        return "redirect:/customers";
    }
}