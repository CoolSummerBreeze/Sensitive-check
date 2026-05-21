package com.github.houbb.sensitive.word.server.engine;

import java.util.ArrayList;
import java.util.List;

public class EngineLoadSnapshot {

    private final List<String> denyWords = new ArrayList<>();
    private final List<String> allowWords = new ArrayList<>();
    private final List<WordMetadata> denyMetadata = new ArrayList<>();
    private String source = "none";

    public List<String> getDenyWords() {
        return denyWords;
    }

    public List<String> getAllowWords() {
        return allowWords;
    }

    public List<WordMetadata> getDenyMetadata() {
        return denyMetadata;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
