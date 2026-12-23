package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class VolunteerShiftReplaceRequest {

    @NotBlank(message = "title must not be blank")
    @Size(max = 150, message = "title must not exceed 150 characters")
    private String title;

    @NotBlank(message = "description must not be blank")
    @Size(max = 2000, message = "description must not exceed 2000 characters")
    private String description;

    @NotNull(message = "causeTags must not be null")
    private List<@NotBlank(message = "cause tags must not be blank") @Size(max = 80, message = "cause tag must not exceed 80 characters") String> causeTags;

    @NotNull(message = "organizerId must not be null")
    @Positive(message = "organizerId must be positive")
    private Long organizerId;

    public VolunteerShiftReplaceRequest() {
    }

    public VolunteerShiftReplaceRequest(String title, String description, List<String> causeTags, Long organizerId) {
        this.title = title;
        this.description = description;
        this.causeTags = causeTags;
        this.organizerId = organizerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getCauseTags() {
        return causeTags;
    }

    public void setCauseTags(List<String> causeTags) {
        this.causeTags = causeTags;
    }

    public Long getOrganizerId() {
        return organizerId;
    }

    public void setOrganizerId(Long organizerId) {
        this.organizerId = organizerId;
    }
}
