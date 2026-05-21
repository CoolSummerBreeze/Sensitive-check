package com.github.houbb.sensitive.word.server.dto.detect;

import java.util.ArrayList;
import java.util.List;

public class DetectResponse {

    private boolean contains;
    private String originalText;
    private String modifiedText;
    private int hitCount;
    private List<DetectHitResponse> hits = new ArrayList<>();
    private String requestId;

    public boolean isContains() {
        return contains;
    }

    public void setContains(boolean contains) {
        this.contains = contains;
    }

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public String getModifiedText() {
        return modifiedText;
    }

    public void setModifiedText(String modifiedText) {
        this.modifiedText = modifiedText;
    }

    public int getHitCount() {
        return hitCount;
    }

    public void setHitCount(int hitCount) {
        this.hitCount = hitCount;
    }

    public List<DetectHitResponse> getHits() {
        return hits;
    }

    public void setHits(List<DetectHitResponse> hits) {
        this.hits = hits;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
}
