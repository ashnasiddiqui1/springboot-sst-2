package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class VolunteerShiftPatchRequest {

    @Size(max = 150, message = "title must not exceed 150 characters")
    private String title;

    @Size(max = 2000, message = "description must not exceed 2000 characters")
    private String description;

    private List<String> causeTags;

    @Positive(message = "organizerId must be positive")
    private Long organizerId;

    @JsonIgnore
    private boolean titleProvided;

    @JsonIgnore
    private boolean descriptionProvided;

    @JsonIgnore
    private boolean causeTagsProvided;

    @JsonIgnore
    private boolean organizerIdProvided;

    public VolunteerShiftPatchRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titleProvided = true;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public List<String> getCauseTags() {
        return causeTags;
    }

    public void setCauseTags(List<String> causeTags) {
        this.causeTags = causeTags;
        this.causeTagsProvided = true;
    }

    public Long getOrganizerId() {
        return organizerId;
    }

    public void setOrganizerId(Long organizerId) {
        this.organizerId = organizerId;
        this.organizerIdProvided = true;
    }

    public boolean isTitleProvided() {
        return titleProvided;
    }

    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    public boolean isCauseTagsProvided() {
        return causeTagsProvided;
    }

    public boolean isOrganizerIdProvided() {
        return organizerIdProvided;
    }
}
