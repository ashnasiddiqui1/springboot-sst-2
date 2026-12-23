package edu.sst.volunteershifthub;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VolunteerShiftHubIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VolunteerShiftRepository volunteerShiftRepository;

    @Autowired
    private OrganizerProfileRepository organizerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        volunteerShiftRepository.deleteAll();
        organizerProfileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughCreateSearchAndRetrieveByOwner() throws Exception {
        Long profileId = createProfile(
                "River Cleanup Collective",
                "river-team@example.test",
                "Organizes riverside cleanups",
                "[\"environment\"]"
        );

        Long shiftId = createShift(
                "Riverside sorting shift",
                "Saturday 09:00 at the east entrance",
                "[\"cleanup\"]",
                profileId
        );

        mockMvc.perform(get("/api/profiles/search").param("tag", "EnViRoNmEnT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(profileId.intValue())))
                .andExpect(jsonPath("$[0].organizationName", is("River Cleanup Collective")))
                .andExpect(jsonPath("$[0].email", is("river-team@example.test")));

        mockMvc.perform(get("/api/listings/search").param("tag", "ClEaNuP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(shiftId.intValue())))
                .andExpect(jsonPath("$[0].title", is("Riverside sorting shift")))
                .andExpect(jsonPath("$[0].organizerId", is(profileId.intValue())));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(shiftId.intValue())))
                .andExpect(jsonPath("$[0].organizerName", is("River Cleanup Collective")));
    }

    @Test
    void profilePutAndPatchPreserveIdAndUnmodifiedFields() throws Exception {
        Long profileId = createProfile(
                "River Cleanup Collective",
                "river-team@example.test",
                "Organizes riverside cleanups",
                "[\"environment\", \"waterways\"]"
        );

        String putBody = """
                {
                  "organizationName": "River Restoration Alliance",
                  "email": "river-team@example.test",
                  "mission": "Restores urban riverbanks",
                  "causes": ["environment", "restoration"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(profileId.intValue())))
                .andExpect(jsonPath("$.organizationName", is("River Restoration Alliance")))
                .andExpect(jsonPath("$.mission", is("Restores urban riverbanks")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("environment", "restoration")));

        String patchBody = """
                {
                  "mission": "Restores urban riverbanks and wetlands"
                }
                """;

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(profileId.intValue())))
                .andExpect(jsonPath("$.organizationName", is("River Restoration Alliance")))
                .andExpect(jsonPath("$.email", is("river-team@example.test")))
                .andExpect(jsonPath("$.mission", is("Restores urban riverbanks and wetlands")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("environment", "restoration")));
    }

    @Test
    void shiftPutAndPatchPreserveIdAndSupportOwnerReassignment() throws Exception {
        Long ownerOneId = createProfile("Owner One", "one@example.test", "Mission One", "[\"youth\"]");
        Long ownerTwoId = createProfile("Owner Two", "two@example.test", "Mission Two", "[\"education\"]");

        Long shiftId = createShift(
                "Morning Tutoring",
                "Meet at Library Room 2B",
                "[\"tutoring\", \"youth\"]",
                ownerOneId
        );

        String patchBody = """
                {
                  "description": "Meet at Library Room 3C at 10:00"
                }
                """;

        mockMvc.perform(patch("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(shiftId.intValue())))
                .andExpect(jsonPath("$.title", is("Morning Tutoring")))
                .andExpect(jsonPath("$.description", is("Meet at Library Room 3C at 10:00")))
                .andExpect(jsonPath("$.organizerId", is(ownerOneId.intValue())));

        String putBody = """
                {
                  "title": "Afternoon STEM Mentoring",
                  "description": "Community Center Hall A",
                  "causeTags": ["education", "stem"],
                  "organizerId": %d
                }
                """.formatted(ownerTwoId);

        mockMvc.perform(put("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(shiftId.intValue())))
                .andExpect(jsonPath("$.title", is("Afternoon STEM Mentoring")))
                .andExpect(jsonPath("$.organizerId", is(ownerTwoId.intValue())))
                .andExpect(jsonPath("$.organizerName", is("Owner Two")));
    }

    @Test
    void explicitNullInPatchReturnsBadRequest() throws Exception {
        Long profileId = createProfile("Food Pantry", "pantry@example.test", "Distributes meals", "[\"hunger\"]");
        Long shiftId = createShift("Packing Shift", "Warehouse Bay 1", "[\"food\"]", profileId);

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mission\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"organizerId\": null}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEmailReturnsConflictCaseInsensitively() throws Exception {
        Long firstId = createProfile("Org A", "team@example.test", "Mission A", "[\"health\"]");
        Long secondId = createProfile("Org B", "other@example.test", "Mission B", "[\"health\"]");

        String duplicateCreate = """
                {
                  "organizationName": "Org C",
                  "email": "TEAM@EXAMPLE.TEST",
                  "mission": "Mission C",
                  "causes": ["health"]
                }
                """;

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateCreate))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"Team@Example.Test\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"TEAM@example.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("team@example.test")));
    }

    @Test
    void lookupsNoMatchesAndErrorStatuses() throws Exception {
        Long emptyOwnerId = createProfile("Quiet Org", "quiet@example.test", "No shifts yet", "[\"arts\"]");

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptyOwnerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/profiles/{id}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profiles/search").param("tag", "art"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        String invalidProfile = """
                {
                  "organizationName": "",
                  "email": "not-an-email",
                  "mission": "Valid mission",
                  "causes": ["environment"]
                }
                """;

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProfile))
                .andExpect(status().isBadRequest());

        String shiftWithUnknownOwner = """
                {
                  "title": "Orphan Shift",
                  "description": "No valid owner",
                  "causeTags": ["cleanup"],
                  "organizerId": 999999
                }
                """;

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shiftWithUnknownOwner))
                .andExpect(status().isNotFound());
    }

    private Long createProfile(String name, String email, String mission, String causesJson) throws Exception {
        String body = """
                {
                  "organizationName": "%s",
                  "email": "%s",
                  "mission": "%s",
                  "causes": %s
                }
                """.formatted(name, email, mission, causesJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private Long createShift(String title, String description, String tagsJson, Long organizerId) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "causeTags": %s,
                  "organizerId": %d
                }
                """.formatted(title, description, tagsJson, organizerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
