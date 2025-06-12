package com.justiceassist.dto;

public class ReportSubmissionDTO {

    private String description;
    private String additionalNotes;

    public ReportSubmissionDTO() {
    }

    public ReportSubmissionDTO(String description, String additionalNotes) {
        this.description = description;
        this.additionalNotes = additionalNotes;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public void setAdditionalNotes(String additionalNotes) {
        this.additionalNotes = additionalNotes;
    }
}
