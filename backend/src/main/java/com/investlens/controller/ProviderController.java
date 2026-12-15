package com.investlens.controller;

import com.investlens.dto.ProviderInfo;
import com.investlens.service.ProviderDirectory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/providers")
public class ProviderController {

    private final ProviderDirectory directory;

    public ProviderController(ProviderDirectory directory) {
        this.directory = directory;
    }

    @GetMapping
    public List<ProviderInfo> list(@RequestParam(required = false) String productId) {
        return directory.list(productId);
    }
}