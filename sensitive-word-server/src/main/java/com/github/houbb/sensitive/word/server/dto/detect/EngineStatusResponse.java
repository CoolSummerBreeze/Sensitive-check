package com.github.houbb.sensitive.word.server.dto.detect;

import java.time.LocalDateTime;

public class EngineStatusResponse {

    private boolean loaded;
    private int denyWordCount;
    private int allowWordCount;
    private LocalDateTime loadedAt;
    private String source;

    public boolean isLoaded() {
        return loaded;
    }

    public void setLoaded(boolean loaded) {
        this.loaded = loaded;
    }

    public int getDenyWordCount() {
        return denyWordCount;
    }

    public void setDenyWordCount(int denyWordCount) {
        this.denyWordCount = denyWordCount;
    }

    public int getAllowWordCount() {
        return allowWordCount;
    }

    public void setAllowWordCount(int allowWordCount) {
        this.allowWordCount = allowWordCount;
    }

    public LocalDateTime getLoadedAt() {
        return loadedAt;
    }

    public void setLoadedAt(LocalDateTime loadedAt) {
        this.loadedAt = loadedAt;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
