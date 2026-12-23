package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OrganizerProfileService {

    private final OrganizerProfileRepository organizerProfileRepository;

    public OrganizerProfileService(OrganizerProfileRepository organizerProfileRepository) {
        this.organizerProfileRepository = organizerProfileRepository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String organizationName = requireNonBlank(request.getOrganizationName(), "organizationName");
        String email = normalizeEmail(request.getEmail());
        String mission = requireNonBlank(request.getMission(), "mission");
        Set<String> causes = normalizeTags(request.getCauses(), "causes");

        ensureEmailAvailable(email, null);

        OrganizerProfile profile = new OrganizerProfile(organizationName, email, mission, causes);
        OrganizerProfile saved = organizerProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return organizerProfileRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        OrganizerProfile profile = getProfileOrThrow(id);
        return toResponse(profile);
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getProfileOrThrow(id);

        String organizationName = requireNonBlank(request.getOrganizationName(), "organizationName");
        String email = normalizeEmail(request.getEmail());
        String mission = requireNonBlank(request.getMission(), "mission");
        Set<String> causes = normalizeTags(request.getCauses(), "causes");

        ensureEmailAvailable(email, id);

        profile.setOrganizationName(organizationName);
        profile.setEmail(email);
        profile.setMission(mission);
        profile.setCauses(causes);

        OrganizerProfile saved = organizerProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getProfileOrThrow(id);

        if (request.isOrganizationNameProvided()) {
            if (request.getOrganizationName() == null) {
                throw badRequest("Explicit null is not allowed for 'organizationName'");
            }
            profile.setOrganizationName(requireNonBlank(request.getOrganizationName(), "organizationName"));
        }

        if (request.isEmailProvided()) {
            if (request.getEmail() == null) {
                throw badRequest("Explicit null is not allowed for 'email'");
            }
            String email = normalizeEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }

        if (request.isMissionProvided()) {
            if (request.getMission() == null) {
                throw badRequest("Explicit null is not allowed for 'mission'");
            }
            profile.setMission(requireNonBlank(request.getMission(), "mission"));
        }

        if (request.isCausesProvided()) {
            if (request.getCauses() == null) {
                throw badRequest("Explicit null is not allowed for 'causes'");
            }
            profile.setCauses(normalizeTags(request.getCauses(), "causes"));
        }

        OrganizerProfile saved = organizerProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw badRequest("Query parameter 'tag' must not be blank");
        }
        return organizerProfileRepository.findDistinctByTag(tag.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getProfileOrThrow(Long id) {
        return organizerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organizer profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        organizerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An organizer profile with email '" + email + "' already exists"
                );
            }
        });
    }

    private String normalizeEmail(String email) {
        String trimmed = requireNonBlank(email, "email");
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw badRequest("Field '" + fieldName + "' must not be blank");
        }
        return value.trim();
    }

    private Set<String> normalizeTags(List<String> rawTags, String fieldName) {
        if (rawTags == null) {
            throw badRequest("Field '" + fieldName + "' must not be null");
        }
        Map<String, String> deduplicated = new LinkedHashMap<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw badRequest("Field '" + fieldName + "' must not contain null or blank tags");
            }
            String trimmed = tag.trim();
            if (trimmed.length() > 80) {
                throw badRequest("Each tag in '" + fieldName + "' must not exceed 80 characters");
            }
            deduplicated.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new LinkedHashSet<>(deduplicated.values());
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getEmail(),
                profile.getMission(),
                new ArrayList<>(profile.getCauses())
        );
    }
}
