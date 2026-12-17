package com.investlens.controller;

import com.investlens.dto.ShareRequest;
import com.investlens.dto.SharedRiskSummary;
import com.investlens.service.ShareService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/share")
public class ShareController {

    private final ShareService shares;

    public ShareController(ShareService shares) {
        this.shares = shares;
    }

    @PostMapping
    public ResponseEntity<SharedRiskSummary> create(Principal principal, @Valid @RequestBody ShareRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(shares.create(principal.getName(), request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SharedRiskSummary> read(@PathVariable String id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(shares.read(id));
    }

    @PostMapping("/{id}/revoke")
    public ResponseEntity<Void> revoke(Principal principal, @PathVariable String id) {
        shares.revoke(principal.getName(), id);
        return ResponseEntity.noContent().build();
    }
}