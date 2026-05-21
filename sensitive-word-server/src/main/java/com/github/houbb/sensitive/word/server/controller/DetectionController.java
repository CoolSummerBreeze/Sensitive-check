package com.github.houbb.sensitive.word.server.controller;

import com.github.houbb.sensitive.word.server.auth.AuthSupport;
import com.github.houbb.sensitive.word.server.auth.CurrentUser;
import com.github.houbb.sensitive.word.server.common.ApiResponse;
import com.github.houbb.sensitive.word.server.dto.detect.BatchDetectRequest;
import com.github.houbb.sensitive.word.server.dto.detect.DetectRequest;
import com.github.houbb.sensitive.word.server.dto.detect.DetectResponse;
import com.github.houbb.sensitive.word.server.dto.detect.EngineStatusResponse;
import com.github.houbb.sensitive.word.server.engine.SensitiveWordEngine;
import com.github.houbb.sensitive.word.server.service.DetectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DetectionController {

    private final DetectionService detectionService;
    private final SensitiveWordEngine sensitiveWordEngine;
    private final AuthSupport authSupport;

    public DetectionController(DetectionService detectionService,
                               SensitiveWordEngine sensitiveWordEngine,
                               AuthSupport authSupport) {
        this.detectionService = detectionService;
        this.sensitiveWordEngine = sensitiveWordEngine;
        this.authSupport = authSupport;
    }

    @PostMapping("/api/v1/detect")
    public ResponseEntity<ApiResponse<DetectResponse>> detect(@RequestBody DetectRequest request) {
        try {
            CurrentUser currentUser = authSupport.requireUser();
            return ResponseEntity.ok(ApiResponse.ok(detectionService.detect(request, currentUser.getId())));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/api/v1/detect/batch")
    public ResponseEntity<ApiResponse<List<DetectResponse>>> batchDetect(@RequestBody BatchDetectRequest request) {
        try {
            CurrentUser currentUser = authSupport.requireUser();
            return ResponseEntity.ok(ApiResponse.ok(detectionService.batchDetect(request, currentUser.getId())));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/api/admin/engine/reload")
    public ResponseEntity<ApiResponse<EngineStatusResponse>> reload() {
        authSupport.requireAdmin();
        return ResponseEntity.ok(ApiResponse.ok(sensitiveWordEngine.reload()));
    }

    @GetMapping("/api/admin/engine/status")
    public ResponseEntity<ApiResponse<EngineStatusResponse>> status() {
        authSupport.requireAdmin();
        return ResponseEntity.ok(ApiResponse.ok(sensitiveWordEngine.status()));
    }
}
