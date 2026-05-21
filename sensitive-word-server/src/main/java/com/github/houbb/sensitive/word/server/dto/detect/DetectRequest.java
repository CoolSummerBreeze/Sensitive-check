package com.github.houbb.sensitive.word.server.dto.detect;

public class DetectRequest {

    private String text;
    private ReplaceMode replaceMode = ReplaceMode.SUGGESTION;
    private Boolean includeDetails = Boolean.TRUE;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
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
