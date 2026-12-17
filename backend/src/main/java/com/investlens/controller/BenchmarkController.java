package com.investlens.controller;

import com.investlens.dto.BenchmarkRequest;
import com.investlens.dto.BenchmarkResult;
import com.investlens.service.BenchmarkService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portfolio")
public class BenchmarkController {

    private final BenchmarkService benchmarks;

    public BenchmarkController(BenchmarkService benchmarks) {
        this.benchmarks = benchmarks;
    }

    @PostMapping("/compare")
    public BenchmarkResult compare(@Valid @RequestBody BenchmarkRequest request) {
        return benchmarks.compare(request);
    }
}