package com.github.houbb.sensitive.word.server.controller;

import com.github.houbb.sensitive.word.server.auth.AuthSupport;
import com.github.houbb.sensitive.word.server.auth.CurrentUser;
import com.github.houbb.sensitive.word.server.common.ApiResponse;
import com.github.houbb.sensitive.word.server.common.ListType;
import com.github.houbb.sensitive.word.server.common.PageResponse;
import com.github.houbb.sensitive.word.server.dto.word.WordEntryRequest;
import com.github.houbb.sensitive.word.server.dto.word.WordEntryResponse;
import com.github.houbb.sensitive.word.server.service.WordEntryService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminWordController {

    private final WordEntryService wordEntryService;
    private final AuthSupport authSupport;

    public AdminWordController(WordEntryService wordEntryService, AuthSupport authSupport) {
        this.wordEntryService = wordEntryService;
        this.authSupport = authSupport;
    }

    @GetMapping("/words")
    public ApiResponse<PageResponse<WordEntryResponse>> listDenyWords(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        requireAdmin();
        return ApiResponse.ok(wordEntryService.search(tenantId, ListType.DENY, enabled, keyword, page, size));
    }

    @PostMapping("/words")
    public ApiResponse<WordEntryResponse> createDenyWord(
            @RequestBody WordEntryRequest body
    ) {
        return ApiResponse.ok(wordEntryService.create(body, ListType.DENY, currentUserId()));
    }

    @PutMapping("/words/{id}")
    public ApiResponse<WordEntryResponse> updateDenyWord(
            @PathVariable Long id,
            @RequestBody WordEntryRequest body
    ) {
        return ApiResponse.ok(wordEntryService.update(id, body, ListType.DENY, currentUserId()));
    }

    @DeleteMapping("/words/{id}")
    public ApiResponse<Void> deleteDenyWord(@PathVariable Long id) {
        requireAdmin();
        wordEntryService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/words/{id}/enable")
    public ApiResponse<WordEntryResponse> enableDenyWord(@PathVariable Long id) {
        return ApiResponse.ok(wordEntryService.setEnabled(id, true, currentUserId()));
    }

    @PostMapping("/words/{id}/disable")
    public ApiResponse<WordEntryResponse> disableDenyWord(@PathVariable Long id) {
        return ApiResponse.ok(wordEntryService.setEnabled(id, false, currentUserId()));
    }

    @PostMapping("/words/import-system")
    public ApiResponse<Integer> importSystemDenyWords() {
        return ApiResponse.ok(wordEntryService.importSystemDenyWords(currentUserId()));
    }

    @GetMapping("/allow-words")
    public ApiResponse<PageResponse<WordEntryResponse>> listAllowWords(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        requireAdmin();
        return ApiResponse.ok(wordEntryService.search(tenantId, ListType.ALLOW, enabled, keyword, page, size));
    }

    @PostMapping("/allow-words")
    public ApiResponse<WordEntryResponse> createAllowWord(
            @RequestBody WordEntryRequest body
    ) {
        return ApiResponse.ok(wordEntryService.create(body, ListType.ALLOW, currentUserId()));
    }

    @PutMapping("/allow-words/{id}")
    public ApiResponse<WordEntryResponse> updateAllowWord(
            @PathVariable Long id,
            @RequestBody WordEntryRequest body
    ) {
        return ApiResponse.ok(wordEntryService.update(id, body, ListType.ALLOW, currentUserId()));
    }

    @DeleteMapping("/allow-words/{id}")
    public ApiResponse<Void> deleteAllowWord(@PathVariable Long id) {
        requireAdmin();
        wordEntryService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/allow-words/{id}/enable")
    public ApiResponse<WordEntryResponse> enableAllowWord(@PathVariable Long id) {
        return ApiResponse.ok(wordEntryService.setEnabled(id, true, currentUserId()));
    }

    @PostMapping("/allow-words/{id}/disable")
    public ApiResponse<WordEntryResponse> disableAllowWord(@PathVariable Long id) {
        return ApiResponse.ok(wordEntryService.setEnabled(id, false, currentUserId()));
    }

    private Long currentUserId() {
        return requireAdmin().getId();
    }

    private CurrentUser requireAdmin() {
        return authSupport.requireAdmin();
    }
}
