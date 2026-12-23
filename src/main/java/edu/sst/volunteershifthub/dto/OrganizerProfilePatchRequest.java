package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.List;

public class OrganizerProfilePatchRequest {

    @Size(max = 150, message = "organizationName must not exceed 150 characters")
    private String organizationName;

    @Email(message = "email must be a valid email address")
    @Size(max = 254, message = "email must not exceed 254 characters")
    private String email;

    @Size(max = 2000, message = "mission must not exceed 2000 characters")
    private String mission;

    private List<String> causes;

    @JsonIgnore
    private boolean organizationNameProvided;

    @JsonIgnore
    private boolean emailProvided;

    @JsonIgnore
    private boolean missionProvided;

    @JsonIgnore
    private boolean causesProvided;

    public OrganizerProfilePatchRequest() {
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
        this.organizationNameProvided = true;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
        this.missionProvided = true;
    }

    public List<String> getCauses() {
        return causes;
    }

    public void setCauses(List<String> causes) {
        this.causes = causes;
        this.causesProvided = true;
    }

    public boolean isOrganizationNameProvided() {
        return organizationNameProvided;
    }

    public boolean isEmailProvided() {
        return emailProvided;
    }

    public boolean isMissionProvided() {
        return missionProvided;
    }

    public boolean isCausesProvided() {
        return causesProvided;
    }
}
