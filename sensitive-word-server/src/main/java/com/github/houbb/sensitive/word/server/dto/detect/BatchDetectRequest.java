package com.github.houbb.sensitive.word.server.dto.detect;

import java.util.ArrayList;
import java.util.List;

public class BatchDetectRequest {

    private List<String> texts = new ArrayList<>();
    private ReplaceMode replaceMode = ReplaceMode.SUGGESTION;
    private Boolean includeDetails = Boolean.FALSE;

    public List<String> getTexts() {
        return texts;
    }

    public void setTexts(List<String> texts) {
        this.texts = texts;
    }

    public ReplaceMode getReplaceMode() {
        return replaceMode;
    }

    public void setReplaceMode(ReplaceMode replaceMode) {
        this.replaceMode = replaceMode;
    }

    public Boolean getIncludeDetails() {
        return includeDetails;
    }

    public void setIncludeDetails(Boolean includeDetails) {
        this.includeDetails = includeDetails;
    }
}
