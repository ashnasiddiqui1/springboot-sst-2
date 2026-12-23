package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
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
public class VolunteerShiftService {

    private final VolunteerShiftRepository volunteerShiftRepository;
    private final OrganizerProfileRepository organizerProfileRepository;

    public VolunteerShiftService(
            VolunteerShiftRepository volunteerShiftRepository,
            OrganizerProfileRepository organizerProfileRepository
    ) {
        this.volunteerShiftRepository = volunteerShiftRepository;
        this.organizerProfileRepository = organizerProfileRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        String title = requireNonBlank(request.getTitle(), "title");
        String description = requireNonBlank(request.getDescription(), "description");
        Set<String> causeTags = normalizeTags(request.getCauseTags(), "causeTags");
        OrganizerProfile owner = getOwnerOrThrow(request.getOrganizerId());

        VolunteerShift shift = new VolunteerShift(title, description, causeTags, owner);
        VolunteerShift saved = volunteerShiftRepository.save(shift);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findAll() {
        return volunteerShiftRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        VolunteerShift shift = getShiftOrThrow(id);
        return toResponse(shift);
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getShiftOrThrow(id);

        String title = requireNonBlank(request.getTitle(), "title");
        String description = requireNonBlank(request.getDescription(), "description");
        Set<String> causeTags = normalizeTags(request.getCauseTags(), "causeTags");
        OrganizerProfile owner = getOwnerOrThrow(request.getOrganizerId());

        shift.setTitle(title);
        shift.setDescription(description);
        shift.setCauseTags(causeTags);
        shift.setOwner(owner);

        VolunteerShift saved = volunteerShiftRepository.save(shift);
        return toResponse(saved);
    }

    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getShiftOrThrow(id);

        if (request.isTitleProvided()) {
            if (request.getTitle() == null) {
                throw badRequest("Explicit null is not allowed for 'title'");
            }
            shift.setTitle(requireNonBlank(request.getTitle(), "title"));
        }

        if (request.isDescriptionProvided()) {
            if (request.getDescription() == null) {
                throw badRequest("Explicit null is not allowed for 'description'");
            }
            shift.setDescription(requireNonBlank(request.getDescription(), "description"));
        }

        if (request.isCauseTagsProvided()) {
            if (request.getCauseTags() == null) {
                throw badRequest("Explicit null is not allowed for 'causeTags'");
            }
            shift.setCauseTags(normalizeTags(request.getCauseTags(), "causeTags"));
        }

        if (request.isOrganizerIdProvided()) {
            if (request.getOrganizerId() == null) {
                throw badRequest("Explicit null is not allowed for 'organizerId'");
            }
            shift.setOwner(getOwnerOrThrow(request.getOrganizerId()));
        }

        VolunteerShift saved = volunteerShiftRepository.save(shift);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw badRequest("Query parameter 'tag' must not be blank");
        }
        return volunteerShiftRepository.findDistinctByTag(tag.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        if (ownerId == null || !organizerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Organizer profile not found with id: " + ownerId
            );
        }
        return volunteerShiftRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private VolunteerShift getShiftOrThrow(Long id) {
        return volunteerShiftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Volunteer shift not found with id: " + id
                ));
    }

    private OrganizerProfile getOwnerOrThrow(Long organizerId) {
        if (organizerId == null) {
            throw badRequest("Field 'organizerId' must not be null");
        }
        return organizerProfileRepository.findById(organizerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organizer profile not found with id: " + organizerId
                ));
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

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                new ArrayList<>(shift.getCauseTags()),
                shift.getOwner().getId(),
                shift.getOwner().getOrganizationName()
        );
    }
}
