package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class OrganizerProfileReplaceRequest {

    @NotBlank(message = "organizationName must not be blank")
    @Size(max = 150, message = "organizationName must not exceed 150 characters")
    private String organizationName;

    @NotBlank(message = "email must not be blank")
    @Email(message = "email must be a valid email address")
    @Size(max = 254, message = "email must not exceed 254 characters")
    private String email;

    @NotBlank(message = "mission must not be blank")
    @Size(max = 2000, message = "mission must not exceed 2000 characters")
    private String mission;

    @NotNull(message = "causes must not be null")
    private List<@NotBlank(message = "cause tags must not be blank") @Size(max = 80, message = "cause tag must not exceed 80 characters") String> causes;

    public OrganizerProfileReplaceRequest() {
    }

    public OrganizerProfileReplaceRequest(String organizationName, String email, String mission, List<String> causes) {
        this.organizationName = organizationName;
        this.email = email;
        this.mission = mission;
        this.causes = causes;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public List<String> getCauses() {
        return causes;
    }

    public void setCauses(List<String> causes) {
        this.causes = causes;
    }
}
