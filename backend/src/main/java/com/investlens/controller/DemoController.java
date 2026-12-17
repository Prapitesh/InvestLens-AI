package com.investlens.controller;

import com.investlens.dto.AuthResponse;
import com.investlens.dto.DemoPreset;
import com.investlens.service.DemoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    private final DemoService demo;

    public DemoController(DemoService demo) {
        this.demo = demo;
    }

    @PostMapping("/start")
    public AuthResponse start() {
        return demo.start();
    }

    @GetMapping("/presets")
    public List<DemoPreset> presets() {
        return demo.presets();
    }
}