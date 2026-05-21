package com.github.houbb.sensitive.word.server.dto.word;

import com.github.houbb.sensitive.word.server.common.ListType;
import com.github.houbb.sensitive.word.server.domain.WordEntry;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WordEntryResponse {

    private Long id;
    private String tenantId;
    private String word;
    private String normalizedWord;
    private ListType listType;
    private String category;
    private List<String> tags;
    private String replacement;
    private String reason;
    private boolean enabled;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static WordEntryResponse from(WordEntry entry) {
        WordEntryResponse response = new WordEntryResponse();
        response.id = entry.getId();
        response.tenantId = entry.getTenantId();
        response.word = entry.getWord();
        response.normalizedWord = entry.getNormalizedWord();
        response.listType = entry.getListType();
        response.category = entry.getCategory();
        response.tags = splitTags(entry.getTags());
        response.replacement = entry.getReplacement();
        response.reason = entry.getReason();
        response.enabled = entry.isEnabled();
        response.createdBy = entry.getCreatedBy();
        response.updatedBy = entry.getUpdatedBy();
        response.createdAt = entry.getCreatedAt();
        response.updatedAt = entry.getUpdatedAt();
        return response;
    }

    private static List<String> splitTags(String value) {
        if (value == null || value.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.asList(value.split("\\s*,\\s*"));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getWord() {
        return word;
    }

    public void setWord(String word) {
        this.word = word;
    }

    public String getNormalizedWord() {
        return normalizedWord;
    }

    public void setNormalizedWord(String normalizedWord) {
        this.normalizedWord = normalizedWord;
    }

    public ListType getListType() {
        return listType;
    }

    public void setListType(ListType listType) {
        this.listType = listType;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getReplacement() {
        return replacement;
    }

    public void setReplacement(String replacement) {
        this.replacement = replacement;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
