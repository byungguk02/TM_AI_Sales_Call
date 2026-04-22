package com.insurance.tmagent.controller;

import com.insurance.tmagent.domain.Script;
import com.insurance.tmagent.service.ScriptService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/scripts")
@RequiredArgsConstructor
public class ScriptApiController {

    private final ScriptService scriptService;

    @GetMapping
    public List<Script> list() {
        return scriptService.findEnabled();
    }
}
