package com.github.houbb.sensitive.word.server.service;

import com.github.houbb.sensitive.word.api.IWordResult;
import com.github.houbb.sensitive.word.server.domain.DetectRecord;
import com.github.houbb.sensitive.word.server.dto.detect.BatchDetectRequest;
import com.github.houbb.sensitive.word.server.dto.detect.DetectHitResponse;
import com.github.houbb.sensitive.word.server.dto.detect.DetectRequest;
import com.github.houbb.sensitive.word.server.dto.detect.DetectResponse;
import com.github.houbb.sensitive.word.server.dto.detect.ReplaceMode;
import com.github.houbb.sensitive.word.server.engine.SensitiveWordEngine;
import com.github.houbb.sensitive.word.server.engine.WordMetadata;
import com.github.houbb.sensitive.word.server.repository.DetectRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class DetectionService {

    private static final int MAX_TEXT_LENGTH = 10000;
    private static final int MAX_BATCH_SIZE = 50;
    private static final int MAX_BATCH_TEXT_LENGTH = 50000;

    private final SensitiveWordEngine sensitiveWordEngine;
    private final DetectRecordRepository detectRecordRepository;

    public DetectionService(SensitiveWordEngine sensitiveWordEngine,
                            DetectRecordRepository detectRecordRepository) {
        this.sensitiveWordEngine = sensitiveWordEngine;
        this.detectRecordRepository = detectRecordRepository;
    }

    @Transactional
    public DetectResponse detect(DetectRequest request, Long userId) {
        validateRequest(request);

        String text = request.getText();
        String requestId = UUID.randomUUID().toString();
        ReplaceMode replaceMode = request.getReplaceMode() == null ? ReplaceMode.SUGGESTION : request.getReplaceMode();
        boolean includeDetails = request.getIncludeDetails() == null || request.getIncludeDetails();

        List<IWordResult> rawHits = sensitiveWordEngine.findAllRaw(text);
        List<DetectHitResponse> hits = buildHits(rawHits);

        DetectResponse response = new DetectResponse();
        response.setRequestId(requestId);
        response.setOriginalText(text);
        response.setContains(!rawHits.isEmpty());
        response.setHitCount(rawHits.size());
        response.setModifiedText(buildModifiedText(text, hits, replaceMode));
        response.setHits(includeDetails ? hits : new ArrayList<DetectHitResponse>());

        saveRecord(userId, requestId, text.length(), response.isContains(), response.getHitCount());
        return response;
    }

    @Transactional
    public List<DetectResponse> batchDetect(BatchDetectRequest request, Long userId) {
        if (request == null || request.getTexts() == null || request.getTexts().isEmpty()) {
            throw new IllegalArgumentException("texts is required");
        }
        if (request.getTexts().size() > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException("batch size must be <= " + MAX_BATCH_SIZE);
        }

        int totalLength = 0;
        for (String text : request.getTexts()) {
            if (text != null) {
                totalLength += text.length();
            }
        }
        if (totalLength > MAX_BATCH_TEXT_LENGTH) {
            throw new IllegalArgumentException("batch text length must be <= " + MAX_BATCH_TEXT_LENGTH);
        }

        List<DetectResponse> responses = new ArrayList<>();
        for (String text : request.getTexts()) {
            DetectRequest single = new DetectRequest();
            single.setText(text);
            single.setReplaceMode(request.getReplaceMode());
            single.setIncludeDetails(request.getIncludeDetails());
            responses.add(detect(single, userId));
        }
        return responses;
    }

    private void validateRequest(DetectRequest request) {
        if (request == null || request.getText() == null || request.getText().trim().length() == 0) {
            throw new IllegalArgumentException("text is required");
        }
        if (request.getText().length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("text length must be <= " + MAX_TEXT_LENGTH);
        }
    }

    private List<DetectHitResponse> buildHits(List<IWordResult> rawHits) {
        List<DetectHitResponse> hits = new ArrayList<>();
        for (IWordResult rawHit : rawHits) {
            DetectHitResponse hit = new DetectHitResponse();
            hit.setWord(rawHit.word());
            hit.setStartIndex(rawHit.startIndex());
            hit.setEndIndex(rawHit.endIndex());
            hit.setType(rawHit.type());

            WordMetadata metadata = sensitiveWordEngine.metadata(rawHit.word());
            if (metadata != null) {
                hit.setCategory(metadata.getCategory());
                hit.setTags(metadata.getTags());
                hit.setReplacement(metadata.getReplacement());
                hit.setReason(metadata.getReason());
            }
            hits.add(hit);
        }
        return hits;
    }

    private String buildModifiedText(String text, List<DetectHitResponse> hits, ReplaceMode replaceMode) {
        if (ReplaceMode.NONE.equals(replaceMode) || hits.isEmpty()) {
            return text;
        }

        List<DetectHitResponse> ordered = new ArrayList<>(hits);
        Collections.sort(ordered, new Comparator<DetectHitResponse>() {
            @Override
            public int compare(DetectHitResponse left, DetectHitResponse right) {
                return Integer.compare(right.getStartIndex(), left.getStartIndex());
            }
        });

        StringBuilder builder = new StringBuilder(text);
        for (DetectHitResponse hit : ordered) {
            int start = Math.max(0, Math.min(hit.getStartIndex(), builder.length()));
            int end = Math.max(start, Math.min(hit.getEndIndex(), builder.length()));
            builder.replace(start, end, replacementFor(hit, replaceMode));
        }
        return builder.toString();
    }

    private String replacementFor(DetectHitResponse hit, ReplaceMode replaceMode) {
        if (ReplaceMode.SUGGESTION.equals(replaceMode) && hasText(hit.getReplacement())) {
            return hit.getReplacement();
        }
        int length = Math.max(1, hit.getEndIndex() - hit.getStartIndex());
        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < length; i++) {
            stars.append('*');
        }
        return stars.toString();
    }

    private boolean hasText(String value) {
        return value != null && value.trim().length() > 0;
    }

    private void saveRecord(Long userId, String requestId, int textLength, boolean contains, int hitCount) {
        DetectRecord record = new DetectRecord();
        record.setUserId(userId);
        record.setRequestId(requestId);
        record.setTextLength(textLength);
        record.setContains(contains);
        record.setHitCount(hitCount);
        detectRecordRepository.save(record);
    }
}
