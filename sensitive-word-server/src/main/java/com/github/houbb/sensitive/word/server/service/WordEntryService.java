package com.github.houbb.sensitive.word.server.service;

import com.github.houbb.sensitive.word.server.common.ListType;
import com.github.houbb.sensitive.word.server.common.PageResponse;
import com.github.houbb.sensitive.word.server.domain.WordEntry;
import com.github.houbb.sensitive.word.server.dto.word.WordEntryRequest;
import com.github.houbb.sensitive.word.server.dto.word.WordEntryResponse;
import com.github.houbb.sensitive.word.server.engine.SensitiveWordEngine;
import com.github.houbb.sensitive.word.server.repository.WordEntryRepository;
import com.github.houbb.sensitive.word.support.deny.WordDenys;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class WordEntryService {

    private final WordEntryRepository wordEntryRepository;
    private final SensitiveWordEngine sensitiveWordEngine;

    public WordEntryService(WordEntryRepository wordEntryRepository, SensitiveWordEngine sensitiveWordEngine) {
        this.wordEntryRepository = wordEntryRepository;
        this.sensitiveWordEngine = sensitiveWordEngine;
    }

    @Transactional(readOnly = true)
    public PageResponse<WordEntryResponse> search(String tenantId, ListType listType, Boolean enabled, String keyword, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(1, Math.min(size, 100));
        Page<WordEntryResponse> pageData = wordEntryRepository.search(
                        resolveTenantId(tenantId),
                        listType,
                        enabled,
                        emptyToNull(keyword),
                        PageRequest.of(safePage - 1, safeSize)
                )
                .map(WordEntryResponse::from);
        return PageResponse.from(pageData);
    }

    @Transactional
    public WordEntryResponse create(WordEntryRequest request, ListType forcedType, Long actorId) {
        validateRequest(request);
        ListType listType = forcedType != null ? forcedType : request.getListType();
        if (listType == null) {
            throw new ResponseStatusException(BAD_REQUEST, "listType is required");
        }

        String tenantId = resolveTenantId(request.getTenantId());
        String normalizedWord = WordEntry.normalizeWord(request.getWord());
        wordEntryRepository.findByTenantIdAndListTypeAndNormalizedWord(tenantId, listType, normalizedWord)
                .ifPresent(existing -> {
                    throw new ResponseStatusException(CONFLICT, "word already exists in " + listType + " list");
                });

        WordEntry entry = new WordEntry();
        entry.setTenantId(tenantId);
        entry.setListType(listType);
        entry.setCreatedBy(actorId);
        entry.setUpdatedBy(actorId);
        applyRequest(entry, request, listType);
        WordEntryResponse response = WordEntryResponse.from(wordEntryRepository.save(entry));
        reloadEngineAfterCommit();
        return response;
    }

    @Transactional
    public int importSystemDenyWords(Long actorId) {
        String tenantId = WordEntry.DEFAULT_TENANT_ID;
        Set<String> imported = new HashSet<>();
        int inserted = 0;
        for (String word : WordDenys.defaults().deny()) {
            if (!StringUtils.hasText(word)) {
                continue;
            }
            String trimmed = word.trim();
            String normalized = WordEntry.normalizeWord(trimmed);
            if (imported.contains(normalized)) {
                continue;
            }
            imported.add(normalized);
            inserted += wordEntryRepository.insertIgnoreSystemDenyWord(
                    tenantId,
                    trimmed,
                    normalized,
                    "系统词库",
                    "来自 sensitive-word-data 内置词库",
                    actorId
            );
        }

        if (inserted > 0) {
            reloadEngineAfterCommit();
        }
        return inserted;
    }

    @Transactional
    public WordEntryResponse update(Long id, WordEntryRequest request, ListType forcedType, Long actorId) {
        validateRequest(request);
        WordEntry entry = getRequired(id);
        ListType listType = forcedType != null ? forcedType : request.getListType();
        if (listType == null) {
            listType = entry.getListType();
        }

        final ListType actualListType = listType;
        String tenantId = resolveTenantId(request.getTenantId() != null ? request.getTenantId() : entry.getTenantId());
        String normalizedWord = WordEntry.normalizeWord(request.getWord());
        wordEntryRepository.findByTenantIdAndListTypeAndNormalizedWord(tenantId, actualListType, normalizedWord)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(CONFLICT, "word already exists in " + actualListType + " list");
                });

        entry.setTenantId(tenantId);
        entry.setUpdatedBy(actorId);
        applyRequest(entry, request, actualListType);
        WordEntryResponse response = WordEntryResponse.from(wordEntryRepository.save(entry));
        reloadEngineAfterCommit();
        return response;
    }

    @Transactional
    public void delete(Long id) {
        WordEntry entry = getRequired(id);
        wordEntryRepository.delete(entry);
        reloadEngineAfterCommit();
    }

    @Transactional
    public WordEntryResponse setEnabled(Long id, boolean enabled, Long actorId) {
        WordEntry entry = getRequired(id);
        entry.setEnabled(enabled);
        entry.setUpdatedBy(actorId);
        WordEntryResponse response = WordEntryResponse.from(wordEntryRepository.save(entry));
        reloadEngineAfterCommit();
        return response;
    }

    @Transactional(readOnly = true)
    public List<WordEntry> findEnabledDenyEntries() {
        return findEnabledEntries(ListType.DENY);
    }

    @Transactional(readOnly = true)
    public List<WordEntry> findEnabledAllowEntries() {
        return findEnabledEntries(ListType.ALLOW);
    }

    @Transactional(readOnly = true)
    public List<WordEntry> findEnabledEntries(ListType listType) {
        return new ArrayList<>(wordEntryRepository.findByTenantIdAndListTypeAndEnabledOrderByUpdatedAtDesc(
                WordEntry.DEFAULT_TENANT_ID,
                listType,
                true
        ));
    }

    @Transactional(readOnly = true)
    public List<String> findEnabledDenyWords() {
        return wordsOf(findEnabledDenyEntries());
    }

    @Transactional(readOnly = true)
    public List<String> findEnabledAllowWords() {
        return wordsOf(findEnabledAllowEntries());
    }

    private List<String> wordsOf(List<WordEntry> entries) {
        return entries.stream()
                .map(WordEntry::getWord)
                .collect(Collectors.toList());
    }

    private WordEntry getRequired(Long id) {
        return wordEntryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "word entry not found"));
    }

    private void applyRequest(WordEntry entry, WordEntryRequest request, ListType listType) {
        entry.setWord(request.getWord().trim());
        entry.setListType(listType);
        entry.setCategory(trimToNull(request.getCategory()));
        entry.setTags(joinTags(request.getTags()));
        entry.setReplacement(trimToNull(request.getReplacement()));
        entry.setReason(trimToNull(request.getReason()));
        if (request.getEnabled() != null) {
            entry.setEnabled(request.getEnabled());
        }
        entry.applyDefaults();
    }

    private void validateRequest(WordEntryRequest request) {
        if (request == null) {
            throw new ResponseStatusException(BAD_REQUEST, "request body is required");
        }
        if (!StringUtils.hasText(request.getWord())) {
            throw new ResponseStatusException(BAD_REQUEST, "word is required");
        }
    }

    private String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        String joined = tags.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .collect(Collectors.joining(","));
        return joined.isEmpty() ? null : joined;
    }

    private String resolveTenantId(String tenantId) {
        return StringUtils.hasText(tenantId) ? tenantId.trim() : WordEntry.DEFAULT_TENANT_ID;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String emptyToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void reloadEngineAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            sensitiveWordEngine.reload();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sensitiveWordEngine.reload();
            }
        });
    }
}
